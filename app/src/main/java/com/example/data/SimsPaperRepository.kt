package com.example.data

import com.example.model.CapabilityAxis
import com.example.model.HsiParadigm
import com.example.model.PaperSectionInfo
import com.example.model.RelatedWorkMethod

object SimsPaperRepository {

    const val ARXIV_ID = "arXiv:2411.19921v2"
    const val SECTION_TARGET = "2411.19921v2#S2"
    const val TR183_TITLE = "Automatic Novel Writing: A Status Report (UW-CS TR183, 1973)"
    const val TR183_AUTHOR = "Sheldon Klein et al., University of Wisconsin–Madison"
    const val PAPER_TITLE = "SIMS: Simulating Stylized Human-Scene Interactions with Retrieval-Augmented Script Generation"
    const val AUTHORS = "Wenjia Wang, Liang Pan, Zhiyang Dou, Jidong Mei, Zhouyingcheng Liao, Yuke Lou, Yifan Wu, Lei Yang, Jingbo Wang, Taku Komura"

    val combinedBibtex = """
        @techreport{klein1973automatic,
          title={Automatic Novel Writing: A Status Report},
          author={Klein, Sheldon and Aeschlimann, John F. and Balsiger, David F. and Converse, Steven L. and Court, Claudine and Foster, Mark and Lao, Robin and Oakley, John D. and Smith, Joel},
          institution={University of Wisconsin-Madison, Computer Sciences Department},
          number={TR-183 / TR-186},
          year={1973}
        }

        @inproceedings{klein1973autoinference,
          title={Automatic Inference of Semantic Deep Structure Rules in Generative Semantic Grammars},
          author={Klein, Sheldon},
          booktitle={International Conference on Computational Linguistics (COLING)},
          address={Pisa, Italy},
          year={1973}
        }

        @article{wang2024sims,
          title={SIMS: Simulating Stylized Human-Scene Interactions with Retrieval-Augmented Script Generation},
          author={Wang, Wenjia and Pan, Liang and Dou, Zhiyang and Mei, Jidong and Liao, Zhouyingcheng and Lou, Yuke and Wu, Yifan and Yang, Lei and Wang, Jingbo and Komura, Taku},
          journal={arXiv preprint arXiv:2411.19921},
          year={2024}
        }
    """.trimIndent()

    val relatedWorks: List<RelatedWorkMethod> = listOf(
        RelatedWorkMethod(
            id = "humanise",
            name = "HUMANISE & Language-Conditioned HSI",
            citationTag = "Wang et al. · Kinematic",
            paradigm = HsiParadigm.KINEMATIC,
            subsectionLabel = "§2.1 Kinematic-based HSI",
            summary = "Aligns captured human motions with 3D indoor scans and conditions generative diffusion/CVAE models on language descriptions.",
            mechanism = "Predicts joint rotations and root trajectories directly in kinematic coordinate space conditioned on scene point clouds and action labels.",
            strengths = listOf("Rich semantic action vocabulary", "Fast parallel synthesis"),
            limitations = listOf("Foot sliding during turns", "Floating gaps above seats", "Scene geometry interpenetration"),
            simsResolution = "SIMS replaces open-loop kinematic rollouts with a physics-simulated RL policy that enforces rigid-body contact and torque balance.",
            physicalPlausibility = 0.34f,
            longHorizonScore = 0.45f,
            styleExpressiveness = 0.58f
        ),
        RelatedWorkMethod(
            id = "scenediffuser",
            name = "SceneDiffuser & TRUMANS",
            citationTag = "Huang et al. / Jiang et al. · Kinematic",
            paradigm = HsiParadigm.KINEMATIC,
            subsectionLabel = "§2.1 Kinematic-based HSI",
            summary = "Diffusion-based planners and large-scale motion-captured indoor datasets synthesizing multi-stage scene trajectories.",
            mechanism = "Denoises long-term joint trajectories using 3D scene context and iterative optimization heuristics.",
            strengths = listOf("Multi-action scene coverage", "Strong visual pose priors"),
            limitations = listOf("Requires expensive post-processing", "No reactive physics recovery", "Cannot generalize to novel forces"),
            simsResolution = "SIMS eliminates post-hoc IK cleanup by driving character joints inside Isaac Gym with real-time contact dynamics.",
            physicalPlausibility = 0.42f,
            longHorizonScore = 0.62f,
            styleExpressiveness = 0.55f
        ),
        RelatedWorkMethod(
            id = "interphys",
            name = "AMP & InterPhys",
            citationTag = "Peng et al. / Hassan et al. · Physics",
            paradigm = HsiParadigm.PHYSICS,
            subsectionLabel = "§2.2 Physics-based HSI",
            summary = "Extends Adversarial Motion Priors (AMP) with scene-conditioned discriminators so simulated characters respect gravity and collisions.",
            mechanism = "Trains an RL policy via PPO against style reward from reference clips plus task rewards for approaching and sitting/lying.",
            strengths = listOf("Zero foot-sliding artifacts", "Authentic gravity & contact forces"),
            limitations = listOf("Short-horizon single tasks only", "Neutral, repetitive motion style", "Struggles with chained narratives"),
            simsResolution = "SIMS augments physics RL with script planning and an FSM to sustain coherent multi-step RPG narratives.",
            physicalPlausibility = 0.91f,
            longHorizonScore = 0.32f,
            styleExpressiveness = 0.30f
        ),
        RelatedWorkMethod(
            id = "interscene",
            name = "InterScene & UniHSI / TokenHSI",
            citationTag = "Pan et al. / Xiao et al. · Physics",
            paradigm = HsiParadigm.PHYSICS,
            subsectionLabel = "§2.2 Physics-based HSI",
            summary = "Decomposes long-term interactions into reusable navigation and interaction sub-controllers, or leverages language task plans.",
            mechanism = "Uses hierarchical skill switching or unified token/chain-of-contact planners over physical actuators.",
            strengths = listOf("Skill reuse across objects", "Handles multi-step room navigation"),
            limitations = listOf("Direct planning drifts spatially", "Lacks fine-grained emotional style", "Limited daily narrative diversity"),
            simsResolution = "Our RPG pairs Klein's 1973 semantic-network rules with SIMS's multi-condition mesh controller for grounded stylized action.",
            physicalPlausibility = 0.89f,
            longHorizonScore = 0.68f,
            styleExpressiveness = 0.44f
        ),
        RelatedWorkMethod(
            id = "sims_ours",
            name = "SIMS Mesh + TR183 Narrative Fusion",
            citationTag = "Wang et al. (2024) × Klein (1973)",
            paradigm = HsiParadigm.SIMS,
            subsectionLabel = "§3 + TR183 RPG Bridge",
            summary = "Pairs Klein's 1973 semantic triples, auto-inferred rules & meta-compiling with SIMS's multi-condition physics mesh controller.",
            mechanism = "TR183 rules mutate story triples & auto-infer new deep-structure rules; SIMS FSM turns them into collision-free stylized 3D character poses.",
            strengths = listOf("Code + Story + Video/Photo triad", "Expressive RPG styles", "Physically plausible contacts"),
            limitations = listOf("Pre-defined action repertoire", "Scene geometry bounds"),
            simsResolution = "Directly bridges 1973 procedural storytelling & grammar inference with 2024 physically grounded character-scene simulation.",
            physicalPlausibility = 0.95f,
            longHorizonScore = 0.93f,
            styleExpressiveness = 0.92f
        )
    )

    val capabilityAxes: List<CapabilityAxis> = listOf(
        CapabilityAxis(
            label = "Physics Plausibility",
            kinematicScore = 0.35f,
            priorPhysicsScore = 0.90f,
            simsScore = 0.95f,
            detail = "No foot sliding, floating, or furniture interpenetration (§2.1 vs §2.2)."
        ),
        CapabilityAxis(
            label = "Long-Horizon Flow",
            kinematicScore = 0.58f,
            priorPhysicsScore = 0.45f,
            simsScore = 0.93f,
            detail = "TR183 semantic network sustains multi-tick RPG storylines."
        ),
        CapabilityAxis(
            label = "Style Expressiveness",
            kinematicScore = 0.60f,
            priorPhysicsScore = 0.32f,
            simsScore = 0.92f,
            detail = "Captures Heroic, Cautious, Hurried, Exhausted & Stealth poses."
        ),
        CapabilityAxis(
            label = "Obstacle Avoidance",
            kinematicScore = 0.48f,
            priorPhysicsScore = 0.78f,
            simsScore = 0.91f,
            detail = "Scene geometry perception prevents table/chair clipping during paths."
        ),
        CapabilityAxis(
            label = "Auto-Rule Inference",
            kinematicScore = 0.25f,
            priorPhysicsScore = 0.40f,
            simsScore = 0.94f,
            detail = "Klein 1973 meta-compiling & COLING auto-inference induce new RPG rules."
        )
    )

    val paperSections: List<PaperSectionInfo> = listOf(
        PaperSectionInfo(
            id = "tr183_graph",
            number = "TR183-1",
            title = "Semantic Network & Temporal Triples (1973)",
            isSpotlight = true,
            takeaway = "Models the RPG universe as a directed graph of objects, NPCs, locations, and relations tagged with creation timestamps (NOW clock) for automatic tense transformation.",
            keyConcepts = listOf("Directed graph", "Semantic triples", "NOW clock tense")
        ),
        PaperSectionInfo(
            id = "tr183_meta",
            number = "TR183-2",
            title = "Stochastic Simulation & Meta-Compiler (1973)",
            isSpotlight = true,
            takeaway = "Stochastic compiler-driven rules mutate the graph each tick, and meta-compiling lets characters pass behavioral production rules through dialogue.",
            keyConcepts = listOf("Stochastic probabilities", "Compiler productions", "Rule-passing NPCs")
        ),
        PaperSectionInfo(
            id = "klein_autoinfer",
            number = "COLING '73",
            title = "Auto-Inference of Semantic Deep Structure Rules",
            isSpotlight = true,
            takeaway = "Extends AUTOLING-style field-linguist learning to generative semantic grammars: induces new deep-structure production rules automatically from observed interaction triples.",
            keyConcepts = listOf("Auto-Inference", "Generative semantics", "Second-order meta-rules")
        ),
        PaperSectionInfo(
            id = "sims_s2",
            number = "SIMS §2",
            title = "Kinematic vs. Physics-Based HSI (2411.19921v2#S2)",
            isSpotlight = true,
            takeaway = "Contrasts §2.1 Kinematic HSI (foot sliding, floating, clipping) against §2.2 Physics HSI (InterPhys, InterScene—grounded yet short-horizon and stylistically flat).",
            keyConcepts = listOf("Kinematic artifacts", "InterPhys & InterScene", "Physics grounding")
        ),
        PaperSectionInfo(
            id = "sims_mesh",
            number = "SIMS §3",
            title = "FSM & Multi-Condition Mesh Controller",
            isSpotlight = false,
            takeaway = "Translates narrative beats into FSM states (NAV, AVOID, ALIGN, CONTACT) driving a physically plausible, style-conditioned character mesh.",
            keyConcepts = listOf("Finite State Machine", "Style embeddings", "Contact forces")
        )
    )
}
