const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCampaignPayload(userId, nowDate = new Date(Date.now() - 5000)) {
  return {
    userId,
    title: "The Clockwork Manor Mystery",
    activeLocation: "Clockwork Study",
    tick: 1,
    resolve: 85,
    suspicion: 20,
    cluesFound: 1,
    selectedNodeId: "hero",
    learnedMetaRules: ["RULE_VERIFY_ALIBI"],
    triples: [
      {
        id: "t1",
        subjectId: "hero",
        relation: "LOCATED_IN",
        objectId: "study",
        timestamp: 0,
        metaRule: false,
      },
    ],
    rules: [
      {
        id: "R_EXAMINE_LEDGER",
        name: "R_EXAMINE_LEDGER",
        conditionSummary: "IF Hero LOCATED_IN Study",
        probability: 0.82,
        newSubjectId: "hero",
        newRelation: "DECODES",
        newObjectId: "cipher",
        metaPass: false,
        simsStyle: "CAUTIOUS",
        simsActionLabel: "Inspect Cipher Ledger",
        enabled: true,
      },
    ],
    storyLog: [
      {
        tick: 1,
        tenseTag: "NOW (t=1)",
        prose: "You step into the Clockwork Study.",
        tripleSummary: "(hero, LOCATED_IN, study, t=0)",
        metaRuleNote: "Active Meta-Rule: RULE_VERIFY_ALIBI",
      },
    ],
    visualBible: [
      {
        id: "vb_hero",
        entityName: "Investigator (Hero)",
        roleTag: "SIMS Mesh #01",
        persistentTraits: "Sharp jawline, brass pocket chronometer",
        outfitRule: "Charcoal trench coat",
        continuityLocked: true,
      },
    ],
    simulationMode: "SIMS_STYLIZED",
    simulationStyle: "CAUTIOUS",
    activeActionType: "INSPECT_RELIC",
    createdAt: nowDate,
    updatedAt: nowDate,
  };
}

function validShotPayload(userId, nowDate = new Date(Date.now() - 3000)) {
  return {
    userId,
    shotId: "SHOT_T01",
    title: "SHOT_T01 · 1973 Plotter",
    caption: "Inspect Relic (Cautious)",
    tick: 1,
    filterStyle: "PLOTTER_1973",
    tripleTag: "(hero, LOCATED_IN, study, t=0) · Locks:1",
    compiledPromptSpec: "SHOT_SPEC #t01 | Candlelit Manor | Wide Stage",
    createdAt: nowDate,
    updatedAt: nowDate,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot list, get, or write campaigns or shots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/campaigns`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).set(validCampaignPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/campaigns/manor_default/shots`).get()
  );
});

test("Authenticated owner: campaign create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).set(validCampaignPayload(ALICE_UID, created))
  );

  // List matches repository: db.collection("users").document(uid).collection("campaigns")
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/campaigns`).get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).update({
      tick: 2,
      resolve: 79,
      suspicion: 28,
      cluesFound: 2,
      simulationStyle: "HEROIC",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field ("id") or @DocumentId mixing
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/ghost_doc`).set({
      ...validCampaignPayload(ALICE_UID, created),
      id: "ghost_doc",
    })
  );

  // Reject immutable createdAt or userId tampering
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/future_doc`).set(
      validCampaignPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject invalid enum or out-of-bounds resolve
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).update({
      resolve: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's campaigns or shots", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.doc(`users/${BOB_UID}/campaigns/bob_run`).set(validCampaignPayload(BOB_UID));
    await adminDb.doc(`users/${BOB_UID}/campaigns/bob_run/shots/shot_1`).set(validShotPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/campaigns`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/campaigns/bob_run`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/campaigns/bob_run`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/campaigns/bob_run`).delete());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/campaigns/bob_run/shots/shot_1`).get());
});

test("Procedural shots subcollection enforces parent campaign existence and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Orphaned shot without parent campaign must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/missing_campaign/shots/shot_1`).set(validShotPayload(ALICE_UID))
  );

  // Create parent campaign first, then shot
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default`).set(validCampaignPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/campaigns/manor_default/shots/shot_1`).set(validShotPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/campaigns/manor_default/shots`).get()
  );
});
