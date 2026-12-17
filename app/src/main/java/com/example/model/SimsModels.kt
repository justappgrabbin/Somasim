package com.example.model

import android.graphics.Bitmap

enum class AppTab(val label: String) {
    STORYLINES("AutoNovel"),
    CODE_COMPILER("AutoCode"),
    VIDEO_PHOTOS("AutoVisual"),
    MESH_PAPERS("Mesh & §2")
}

enum class HsiParadigm(val title: String, val badge: String) {
    ALL("All §2", "§2.1–2.2"),
    KINEMATIC("Kinematic HSI", "§2.1"),
    PHYSICS("Physics HSI", "§2.2"),
    SIMS("SIMS Bridge", "Ours")
}

data class RelatedWorkMethod(
    val id: String,
    val name: String,
    val citationTag: String,
    val paradigm: HsiParadigm,
    val subsectionLabel: String,
    val summary: String,
    val mechanism: String,
    val strengths: List<String>,
    val limitations: List<String>,
    val simsResolution: String,
    val physicalPlausibility: Float,
    val longHorizonScore: Float,
    val styleExpressiveness: Float
)

data class CapabilityAxis(
    val label: String,
    val kinematicScore: Float,
    val priorPhysicsScore: Float,
    val simsScore: Float,
    val detail: String
)

enum class SimulationMode(val label: String, val subtitle: String) {
    KINEMATIC("Kinematic", "§2.1 Data-driven: sliding & clipping"),
    PRIOR_PHYSICS("Prior Physics", "§2.2 Grounded, short & neutral"),
    SIMS_STYLIZED("SIMS Mesh", "Grounded physics + stylized RPG motion")
}

enum class MotionStyle(
    val label: String,
    val cueWord: String,
    val cadenceMultiplier: Float,
    val torsoLeanDeg: Float,
    val armSwingAmp: Float,
    val verticalBounce: Float
) {
    HEROIC("Heroic", "confidently with upright stride", 1.24f, 6f, 1.30f, 1.15f),
    CAUTIOUS("Cautious", "carefully scanning shadows", 0.85f, 5f, 0.65f, 0.70f),
    HURRIED("Hurried", "urgently leaning forward", 1.48f, 14f, 1.45f, 1.05f),
    EXHAUSTED("Exhausted", "heavily with slumped shoulders", 0.72f, 15f, 0.45f, 0.50f),
    STEALTH("Stealth", "silently with low center of gravity", 0.78f, 18f, 0.40f, 0.35f)
}

enum class FsmState(val code: String, val description: String) {
    IDLE("FSM::IDLE", "Evaluate TR183 semantic triple & scene voxel map"),
    NAVIGATE("FSM::NAV_GOAL", "Dual-aware locomotion toward manor anchor"),
    AVOID_OBSTACLE("FSM::AVOID_BOX", "Trajectory detour around manor table geometry"),
    APPROACH_SEAT("FSM::ALIGN_TARGET", "Foot placement alignment before interaction"),
    INTERACT_PROP("FSM::CONTACT_EXEC", "Physically grounded contact with relic/NPC/chair"),
    REST_STYLIZED("FSM::EXEC_STYLE", "Sustain stylized RPG stance & rule state")
}

// --- Klein 1973 (UW-CS TR183) Semantic Network & RPG Models ---

enum class NodeKind(val label: String) {
    HERO("Hero"),
    NPC("NPC"),
    LOCATION("Location"),
    RELIC("Relic"),
    META_RULE("Meta-Rule")
}

data class SemanticNode(
    val id: String,
    val label: String,
    val kind: NodeKind,
    val xFraction: Float,
    val yFraction: Float
)

data class SemanticTriple(
    val id: String,
    val subjectId: String,
    val relation: String,
    val objectId: String,
    val timestamp: Int,
    val isMetaRule: Boolean = false
)

data class StochasticRule(
    val id: String,
    val name: String,
    val conditionSummary: String,
    val probability: Float,
    val newSubjectId: String,
    val newRelation: String,
    val newObjectId: String,
    val isMetaPass: Boolean,
    val simsStyle: MotionStyle,
    val simsActionLabel: String,
    val enabled: Boolean = true
)

enum class CodeTargetFormat(val label: String) {
    KOTLIN_SIMS_FSM("Kotlin + SIMS FSM"),
    TR183_RULES("TR183 Rules"),
    SCENE_JSON("Scene Graph JSON")
}

data class CompiledRpgInstruction(
    val pc: Int,
    val ruleId: String,
    val opcode: String,
    val guardSummary: String,
    val probability: Float,
    val subjectId: String,
    val relation: String,
    val objectId: String,
    val resolveDelta: Int,
    val suspicionDelta: Int,
    val clueGain: Int,
    val metaPass: Boolean,
    val simsStyle: MotionStyle,
    val actionType: RpgActionType,
    val simsActionLabel: String
)

data class CompiledRpgProgram(
    val version: Int,
    val instructions: List<CompiledRpgInstruction>,
    val sourceCode: String
)

data class CompiledRpgExecution(
    val executedInstruction: CompiledRpgInstruction,
    val emittedTriple: SemanticTriple,
    val storyEntry: StoryLogEntry,
    val traceLine: String
)

enum class RpgActionType(val label: String, val fsmLabel: String) {
    INSPECT_RELIC("Inspect Relic", "FSM::CONTACT_EXEC(Relic)"),
    CONVERSE_NPC("Converse & Pass Rule", "FSM::EXEC_STYLE(Dialogue)"),
    SIT_REFLECT("Sit & Deduce", "FSM::CONTACT_EXEC(Armchair)"),
    PATROL_ROOM("Patrol Manor", "FSM::NAV_GOAL(Loop)")
}

data class RpgChoice(
    val id: String,
    val title: String,
    val subtitle: String,
    val style: MotionStyle,
    val actionType: RpgActionType,
    val subjectId: String,
    val relation: String,
    val objectId: String,
    val resolveDelta: Int,
    val suspicionDelta: Int,
    val clueGain: Int,
    val metaRulePassed: String?,
    val proseEvent: String
)

data class StoryLogEntry(
    val tick: Int,
    val tenseTag: String,
    val prose: String,
    val tripleSummary: String,
    val metaRuleNote: String? = null
)

data class RpgStats(
    val tick: Int = 1,
    val resolve: Int = 85,
    val suspicion: Int = 20,
    val cluesFound: Int = 1,
    val activeLocation: String = "Clockwork Study",
    val learnedMetaRules: List<String> = listOf("RULE_VERIFY_ALIBI")
)

// --- AutoVisual: Persistent Visual Bible + Procedural Visual Planner + Synthesizer ---

data class VisualBibleEntry(
    val id: String,
    val entityName: String,
    val roleTag: String,
    val persistentTraits: String,
    val outfitRule: String,
    val continuityLocked: Boolean = true
)

data class PlannedVisualShot(
    val shotId: String,
    val location: String,
    val mood: String,
    val cameraFraming: String,
    val actors: List<String>,
    val props: List<String>,
    val animationBeat: String,
    val continuityLocks: List<String>,
    val compiledPromptSpec: String
)

data class ContinuityVerificationReport(
    val shotId: String,
    val storyAlignment: String,
    val lockCount: Int,
    val verifiedLocks: List<String>,
    val simsFsmSummary: String
)

enum class CloudSyncStatus(val label: String) {
    LOADING("Connecting"),
    LOCAL_DRAFT("Local Draft"),
    SYNCING("Syncing"),
    SYNCED("Synced"),
    ERROR("Sync Error")
}

data class CampaignSummary(
    val id: String,
    val title: String,
    val tick: Int,
    val cluesFound: Int
)

enum class VideoLightingMood(val label: String) {
    CANDLELIT_MANOR("Candlelit Manor"),
    MOONLIT_NIGHT("Moonlit"),
    CYAN_LAB("SIMS Blueprint"),
    AMBER_PLOTTER("1973 Phosphor")
}

enum class PhotoFilterStyle(val label: String, val badge: String) {
    PLOTTER_1973("1973 Plotter", "CRT"),
    NOIR_MANOR("Noir Manor", "NOIR"),
    SIMS_WIREFRAME("SIMS Mesh", "MESH"),
    WARM_RPG("Warm RPG", "GOLD")
}

enum class RpgCameraPreset(val label: String, val zoom: Float, val panX: Float) {
    WIDE_ROOM("Wide Stage", 1.0f, 0f),
    HERO_TRACK("Hero Follow", 1.24f, -0.06f),
    RELIC_ANGLE("Relic Angle", 1.18f, 0.12f)
}

data class ProceduralPhotoRecord(
    val id: String,
    val title: String,
    val caption: String,
    val tick: Int,
    val filterStyle: PhotoFilterStyle,
    val tripleTag: String,
    val bitmap: Bitmap
)

data class PaperSectionInfo(
    val id: String,
    val number: String,
    val title: String,
    val isSpotlight: Boolean,
    val takeaway: String,
    val keyConcepts: List<String>
)
