package com.example.engine

import com.example.model.CodeTargetFormat
import com.example.model.MotionStyle
import com.example.model.NodeKind
import com.example.model.RpgActionType
import com.example.model.RpgChoice
import com.example.model.SemanticNode
import com.example.model.SemanticTriple
import com.example.model.StochasticRule
import com.example.model.StoryLogEntry
import kotlin.random.Random

object KleinTr183Engine {

    val initialNodes: List<SemanticNode> = listOf(
        SemanticNode("hero", "Investigator", NodeKind.HERO, 0.22f, 0.50f),
        SemanticNode("evelina", "Lady Evelina", NodeKind.NPC, 0.52f, 0.20f),
        SemanticNode("vance", "Lord Vance", NodeKind.NPC, 0.78f, 0.34f),
        SemanticNode("mercer", "Dr. Mercer", NodeKind.NPC, 0.76f, 0.76f),
        SemanticNode("study", "Clockwork Study", NodeKind.LOCATION, 0.22f, 0.84f),
        SemanticNode("cipher", "Cipher Ledger", NodeKind.RELIC, 0.48f, 0.58f),
        SemanticNode("brass_key", "Brass Key", NodeKind.RELIC, 0.52f, 0.86f),
        SemanticNode("meta_alibi", "Meta: AlibiRule", NodeKind.META_RULE, 0.16f, 0.18f)
    )

    val initialTriples: List<SemanticTriple> = listOf(
        SemanticTriple("t1", "hero", "LOCATED_IN", "study", timestamp = 0),
        SemanticTriple("t2", "vance", "DISTRUSTS", "mercer", timestamp = 0),
        SemanticTriple("t3", "evelina", "GUARDS", "cipher", timestamp = 1),
        SemanticTriple("t4", "mercer", "SEEKS", "brass_key", timestamp = 1),
        SemanticTriple("t5", "hero", "CARRIES", "meta_alibi", timestamp = 1, isMetaRule = true)
    )

    val initialRules: List<StochasticRule> = listOf(
        StochasticRule(
            id = "R_EXAMINE_LEDGER",
            name = "R_EXAMINE_LEDGER",
            conditionSummary = "IF Hero LOCATED_IN Study AND Evelina GUARDS Cipher",
            probability = 0.82f,
            newSubjectId = "hero",
            newRelation = "DECODES",
            newObjectId = "cipher",
            isMetaPass = false,
            simsStyle = MotionStyle.CAUTIOUS,
            simsActionLabel = "Inspect Cipher Ledger on Manor Table"
        ),
        StochasticRule(
            id = "R_PASS_ALIBI_META",
            name = "R_PASS_ALIBI_META",
            conditionSummary = "IF Evelina SPEAKS_TO Hero -> Meta-Compile Rule Transfer",
            probability = 0.74f,
            newSubjectId = "evelina",
            newRelation = "PASSES_RULE",
            newObjectId = "hero",
            isMetaPass = true,
            simsStyle = MotionStyle.HEROIC,
            simsActionLabel = "Converse with Evelina & Exchange Rule"
        ),
        StochasticRule(
            id = "R_MERCER_SLIP",
            name = "R_MERCER_SLIP",
            conditionSummary = "IF Mercer SEEKS BrassKey AND Tick > 1",
            probability = 0.65f,
            newSubjectId = "mercer",
            newRelation = "HIDES_NEAR",
            newObjectId = "brass_key",
            isMetaPass = false,
            simsStyle = MotionStyle.STEALTH,
            simsActionLabel = "Shadow Mercer near Key Pedestal"
        ),
        StochasticRule(
            id = "R_VANCE_CONFRONT",
            name = "R_VANCE_CONFRONT",
            conditionSummary = "IF Vance DISTRUSTS Mercer -> Escalate Tension",
            probability = 0.58f,
            newSubjectId = "vance",
            newRelation = "ACCUSES",
            newObjectId = "mercer",
            isMetaPass = false,
            simsStyle = MotionStyle.HURRIED,
            simsActionLabel = "Intervene Between Vance & Mercer"
        )
    )

    val initialStoryLog: List<StoryLogEntry> = listOf(
        StoryLogEntry(
            tick = 1,
            tenseTag = "NOW (t=1)",
            prose = "You step into the Clockwork Study while Lord Vance watches Dr. Mercer with cold suspicion. Lady Evelina rests one hand over the Cipher Ledger.",
            tripleSummary = "(hero, LOCATED_IN, study, t=0) · (evelina, GUARDS, cipher, t=1)",
            metaRuleNote = "Active Meta-Rule: RULE_VERIFY_ALIBI"
        )
    )

    val availableChoices: List<RpgChoice> = listOf(
        RpgChoice(
            id = "c_inspect",
            title = "Decode the Cipher Ledger",
            subtitle = "Cautiously cross around the manor table & inspect the relic",
            style = MotionStyle.CAUTIOUS,
            actionType = RpgActionType.INSPECT_RELIC,
            subjectId = "hero",
            relation = "DECODES",
            objectId = "cipher",
            resolveDelta = -4,
            suspicionDelta = +8,
            clueGain = 1,
            metaRulePassed = null,
            proseEvent = "Moving cautiously around the oak table without disturbing the candles, you decode two inked ledger entries."
        ),
        RpgChoice(
            id = "c_converse",
            title = "Press Lady Evelina for Her Rule",
            subtitle = "Trigger TR183 Meta-Compiling: NPC transfers a behavioral rule",
            style = MotionStyle.HEROIC,
            actionType = RpgActionType.CONVERSE_NPC,
            subjectId = "evelina",
            relation = "PASSES_RULE",
            objectId = "meta_alibi",
            resolveDelta = +6,
            suspicionDelta = -5,
            clueGain = 1,
            metaRulePassed = "RULE_FOLLOW_CIPHER_TRAIL",
            proseEvent = "Lady Evelina leans in and passes a production rule into your notebook: whenever Dr. Mercer approaches the hearth, inspect the Brass Key."
        ),
        RpgChoice(
            id = "c_sit",
            title = "Rest in the Parlor Armchair",
            subtitle = "Ground SIMS mesh in seated pose & cross-check prior timestamps",
            style = MotionStyle.EXHAUSTED,
            actionType = RpgActionType.SIT_REFLECT,
            subjectId = "hero",
            relation = "DEDUCE_AT",
            objectId = "study",
            resolveDelta = +12,
            suspicionDelta = -4,
            clueGain = 0,
            metaRulePassed = null,
            proseEvent = "Sinking heavily into the armchair, you reconcile past-tense triples (t=0) against current alibis and recover your composure."
        ),
        RpgChoice(
            id = "c_shadow",
            title = "Intercept Dr. Mercer in Stealth",
            subtitle = "Low-center-of-gravity SIMS stealth gait toward Brass Key",
            style = MotionStyle.STEALTH,
            actionType = RpgActionType.PATROL_ROOM,
            subjectId = "hero",
            relation = "INTERCEPTS",
            objectId = "brass_key",
            resolveDelta = -6,
            suspicionDelta = +14,
            clueGain = 1,
            metaRulePassed = "RULE_CONFRONT_SUSPECT",
            proseEvent = "Gliding low past the doorway, you catch Dr. Mercer's sleeve brushing the Brass Key—forcing a new hostile edge in the network."
        )
    )

    fun compileProse(
        triple: SemanticTriple,
        previousTriple: SemanticTriple?,
        nodes: List<SemanticNode>,
        baseEvent: String,
        currentTick: Int
    ): StoryLogEntry {
        fun nameOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: id
        val pastClause = if (previousTriple != null && previousTriple.timestamp < currentTick) {
            " Earlier at t=${previousTriple.timestamp}, ${nameOf(previousTriple.subjectId)} ${
                previousTriple.relation.lowercase().replace('_', ' ')
            } ${nameOf(previousTriple.objectId)}."
        } else {
            ""
        }
        return StoryLogEntry(
            tick = currentTick,
            tenseTag = "NOW (t=$currentTick)",
            prose = "$baseEvent$pastClause",
            tripleSummary = "(${triple.subjectId}, ${triple.relation}, ${triple.objectId}, t=$currentTick)",
            metaRuleNote = if (triple.isMetaRule) "TR183 Meta-Rule Triggered" else null
        )
    }

    fun evaluateStochasticTick(
        rules: List<StochasticRule>,
        triples: List<SemanticTriple>,
        nodes: List<SemanticNode>,
        nextTick: Int,
        seed: Int
    ): Pair<SemanticTriple?, StoryLogEntry> {
        val enabled = rules.filter { it.enabled }
        if (enabled.isEmpty()) {
            val fallback = SemanticTriple(
                id = "t_$nextTick",
                subjectId = "hero",
                relation = "OBSERVES",
                objectId = "study",
                timestamp = nextTick
            )
            return fallback to compileProse(
                triple = fallback,
                previousTriple = triples.lastOrNull(),
                nodes = nodes,
                baseEvent = "No stochastic rules enabled; the Investigator holds position in the Clockwork Study.",
                currentTick = nextTick
            )
        }

        val rng = Random(seed + nextTick * 37)
        val triggered = enabled.firstOrNull { rng.nextFloat() <= it.probability } ?: enabled.maxBy { it.probability }
        val newTriple = SemanticTriple(
            id = "t_$nextTick",
            subjectId = triggered.newSubjectId,
            relation = triggered.newRelation,
            objectId = triggered.newObjectId,
            timestamp = nextTick,
            isMetaRule = triggered.isMetaPass
        )
        fun nameOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: id
        val verbPhrase = triggered.newRelation.lowercase().replace('_', ' ')
        val baseSentence = "Rule ${triggered.name} fired (p=${(triggered.probability * 100).toInt()}%): ${nameOf(triggered.newSubjectId)} $verbPhrase ${nameOf(triggered.newObjectId)}."
        return newTriple to compileProse(
            triple = newTriple,
            previousTriple = triples.lastOrNull(),
            nodes = nodes,
            baseEvent = baseSentence,
            currentTick = nextTick
        )
    }

    /**
     * Implements Klein (Pisa 1973): Automatic Inference of Semantic Deep Structure Rules
     * by inducing a new production rule directly from observed semantic triple sequences.
     */
    fun inferRuleFromTriples(
        triples: List<SemanticTriple>,
        existingRules: List<StochasticRule>
    ): StochasticRule {
        val recent = triples.takeLast(2)
        val first = recent.firstOrNull()
        val last = recent.lastOrNull()
        val index = existingRules.size + 1

        val subject = last?.subjectId ?: "hero"
        val obj = last?.objectId ?: "cipher"
        val inferredRelation = when {
            last?.relation == "DECODES" -> "UNCOVERS_MOTIVE"
            last?.relation == "PASSES_RULE" -> "COORDINATES_WITH"
            last?.relation == "INTERCEPTS" -> "EXPOSES"
            last?.relation == "GUARDS" -> "CONCEALS_CLUE_IN"
            else -> "INFERRED_LINK"
        }
        val cond = if (first != null && last != null && first.id != last.id) {
            "INFERRED: IF (${first.subjectId} ${first.relation} ${first.objectId}) THEN (${last.subjectId} $inferredRelation $obj)"
        } else {
            "INFERRED: FROM (${subject} ${last?.relation ?: "OBSERVES"} $obj)"
        }
        val style = when (inferredRelation) {
            "EXPOSES" -> MotionStyle.HURRIED
            "COORDINATES_WITH" -> MotionStyle.HEROIC
            else -> MotionStyle.CAUTIOUS
        }

        return StochasticRule(
            id = "R_INFERRED_$index",
            name = "R_INFERRED_$index",
            conditionSummary = cond,
            probability = 0.72f,
            newSubjectId = subject,
            newRelation = inferredRelation,
            newObjectId = obj,
            isMetaPass = inferredRelation == "COORDINATES_WITH",
            simsStyle = style,
            simsActionLabel = "Execute Inferred Beat ($inferredRelation)"
        )
    }

    /**
     * Synthesizes playable RPG turns directly from active & COLING '73 auto-inferred
     * generative grammar rules so story rules drive procedural gameplay.
     */
    fun buildProceduralChoices(
        rules: List<StochasticRule>,
        triples: List<SemanticTriple>,
        nodes: List<SemanticNode>
    ): List<RpgChoice> {
        fun labelOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: id
        val inferredOrCustom = rules.filter { it.enabled && (it.id.startsWith("R_INFERRED_") || it.isMetaPass) }
            .take(2)
            .map { rule ->
                val verb = rule.newRelation.lowercase().replace('_', ' ')
                val action = when (rule.simsStyle) {
                    MotionStyle.HEROIC -> RpgActionType.CONVERSE_NPC
                    MotionStyle.EXHAUSTED -> RpgActionType.SIT_REFLECT
                    MotionStyle.STEALTH, MotionStyle.HURRIED -> RpgActionType.PATROL_ROOM
                    MotionStyle.CAUTIOUS -> RpgActionType.INSPECT_RELIC
                }
                RpgChoice(
                    id = "g_${rule.id.lowercase()}",
                    title = "Grammar Rule: ${labelOf(rule.newSubjectId)} $verb ${labelOf(rule.newObjectId)}",
                    subtitle = "[${rule.name} · p=${(rule.probability * 100).toInt()}%] ${rule.conditionSummary}",
                    style = rule.simsStyle,
                    actionType = action,
                    subjectId = rule.newSubjectId,
                    relation = rule.newRelation,
                    objectId = rule.newObjectId,
                    resolveDelta = if (rule.isMetaPass) +5 else -3,
                    suspicionDelta = if (rule.simsStyle == MotionStyle.HURRIED) +9 else +3,
                    clueGain = 1,
                    metaRulePassed = if (rule.isMetaPass) rule.name else null,
                    proseEvent = "Compiled from ${rule.name}: moving ${rule.simsStyle.cueWord}, ${labelOf(rule.newSubjectId)} $verb ${labelOf(rule.newObjectId)}."
                )
            }

        val lastTriple = triples.lastOrNull()
        val dynamicReaction = if (lastTriple != null && lastTriple.timestamp > 1) {
            listOf(
                RpgChoice(
                    id = "g_follow_${lastTriple.id}",
                    title = "Follow Thread: ${labelOf(lastTriple.objectId)}",
                    subtitle = "Procedural reaction to (${lastTriple.subjectId}, ${lastTriple.relation}, ${lastTriple.objectId})",
                    style = MotionStyle.CAUTIOUS,
                    actionType = RpgActionType.INSPECT_RELIC,
                    subjectId = "hero",
                    relation = "INVESTIGATES",
                    objectId = lastTriple.objectId,
                    resolveDelta = +2,
                    suspicionDelta = +4,
                    clueGain = 1,
                    metaRulePassed = null,
                    proseEvent = "Tracing the fresh edge to ${labelOf(lastTriple.objectId)}, you cross-check witness positions across the Clockwork Study."
                )
            )
        } else {
            emptyList()
        }

        return (inferredOrCustom + dynamicReaction + availableChoices).distinctBy { it.id }.take(6)
    }

    /**
     * Uses the TR183 semantic grammar + active rules to author the next multi-clause
     * story chapter beat and emit the resulting world triple and SIMS action parameters.
     */
    fun generateGrammarStoryChapter(
        rules: List<StochasticRule>,
        triples: List<SemanticTriple>,
        nodes: List<SemanticNode>,
        nextTick: Int,
        seed: Int
    ): Pair<SemanticTriple, StoryLogEntry> {
        fun labelOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: id
        val enabled = rules.filter { it.enabled }.ifEmpty { initialRules }
        val rng = Random(seed + nextTick * 53)
        val primary = enabled.firstOrNull { rng.nextFloat() <= it.probability } ?: enabled[nextTick % enabled.size]
        val secondary = triples.lastOrNull()

        val newTriple = SemanticTriple(
            id = "t_gram_$nextTick",
            subjectId = primary.newSubjectId,
            relation = primary.newRelation,
            objectId = primary.newObjectId,
            timestamp = nextTick,
            isMetaRule = primary.isMetaPass
        )

        val primaryVerb = primary.newRelation.lowercase().replace('_', ' ')
        val openingClause = "Chapter Beat t=$nextTick [${primary.name}]: Moving ${primary.simsStyle.cueWord}, ${labelOf(primary.newSubjectId)} $primaryVerb ${labelOf(primary.newObjectId)}."
        val deepClause = if (secondary != null) {
            " Because ${labelOf(secondary.subjectId)} previously ${secondary.relation.lowercase().replace('_', ' ')} ${labelOf(secondary.objectId)} at t=${secondary.timestamp}, the manor's causal graph shifts toward ${primary.simsActionLabel.lowercase()}."
        } else {
            " The SIMS planner stages ${primary.simsActionLabel.lowercase()} inside the Clockwork Study."
        }

        val entry = StoryLogEntry(
            tick = nextTick,
            tenseTag = "GRAMMAR (t=$nextTick)",
            prose = openingClause + deepClause,
            tripleSummary = "(${newTriple.subjectId}, ${newTriple.relation}, ${newTriple.objectId}, t=$nextTick)",
            metaRuleNote = if (primary.isMetaPass) "Grammar Meta-Compile: ${primary.name}" else "Grammar Rule: ${primary.name}"
        )
        return newTriple to entry
    }

    /**
     * Compiles active TR183 + COLING '73 grammar rules into executable RPG instructions
     * and generates target source code from those exact compiled opcodes.
     */
    fun compileGrammarProgram(
        version: Int,
        format: CodeTargetFormat,
        rules: List<StochasticRule>,
        triples: List<SemanticTriple>,
        currentTick: Int
    ): com.example.model.CompiledRpgProgram {
        val enabled = rules.filter { it.enabled }
        val instructions = enabled.mapIndexed { idx, rule ->
            val actionType = when (rule.simsStyle) {
                MotionStyle.HEROIC -> RpgActionType.CONVERSE_NPC
                MotionStyle.EXHAUSTED -> RpgActionType.SIT_REFLECT
                MotionStyle.STEALTH, MotionStyle.HURRIED -> RpgActionType.PATROL_ROOM
                MotionStyle.CAUTIOUS -> RpgActionType.INSPECT_RELIC
            }
            val opcode = if (rule.isMetaPass) "META_PASS_RULE" else "EMIT_AND_STAGE"
            val resolveDelta = if (rule.isMetaPass) +5 else if (rule.simsStyle == MotionStyle.EXHAUSTED) +8 else -2
            val suspicionDelta = if (rule.simsStyle == MotionStyle.HURRIED || rule.simsStyle == MotionStyle.STEALTH) +7 else +3
            com.example.model.CompiledRpgInstruction(
                pc = idx,
                ruleId = rule.id,
                opcode = opcode,
                guardSummary = rule.conditionSummary,
                probability = rule.probability,
                subjectId = rule.newSubjectId,
                relation = rule.newRelation,
                objectId = rule.newObjectId,
                resolveDelta = resolveDelta,
                suspicionDelta = suspicionDelta,
                clueGain = 1,
                metaPass = rule.isMetaPass,
                simsStyle = rule.simsStyle,
                actionType = actionType,
                simsActionLabel = rule.simsActionLabel
            )
        }
        val code = compileInstructionsToCode(
            version = version,
            format = format,
            instructions = instructions,
            triples = triples,
            currentTick = currentTick
        )
        return com.example.model.CompiledRpgProgram(
            version = version,
            instructions = instructions,
            sourceCode = code
        )
    }

    /**
     * Executes the grammar-compiled RPG program instructions against the current semantic graph
     * to advance the RPG turn, mutate world triples, write the narrative beat, and drive SIMS FSM.
     */
    fun executeCompiledRpgProgram(
        program: com.example.model.CompiledRpgProgram,
        triples: List<SemanticTriple>,
        nodes: List<SemanticNode>,
        nextTick: Int,
        seed: Int,
        preferredRuleId: String? = null
    ): com.example.model.CompiledRpgExecution {
        fun labelOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: id
        val pool = program.instructions.ifEmpty {
            compileGrammarProgram(
                version = program.version,
                format = CodeTargetFormat.KOTLIN_SIMS_FSM,
                rules = initialRules,
                triples = triples,
                currentTick = nextTick
            ).instructions
        }
        val rng = Random(seed + nextTick * 53)
        val chosen = if (preferredRuleId != null) {
            pool.firstOrNull { it.ruleId == preferredRuleId }
        } else {
            null
        } ?: pool.firstOrNull { rng.nextFloat() <= it.probability } ?: pool[nextTick % pool.size]

        val emittedTriple = SemanticTriple(
            id = "t_vm_${program.version}_$nextTick",
            subjectId = chosen.subjectId,
            relation = chosen.relation,
            objectId = chosen.objectId,
            timestamp = nextTick,
            isMetaRule = chosen.metaPass
        )
        val verbPhrase = chosen.relation.lowercase().replace('_', ' ')
        val prev = triples.lastOrNull()
        val causalTail = if (prev != null) {
            " Prior state at t=${prev.timestamp} (${labelOf(prev.subjectId)} ${prev.relation.lowercase().replace('_', ' ')} ${labelOf(prev.objectId)}) satisfied guard -> staging SIMS ${chosen.actionType.fsmLabel}."
        } else {
            " Staging SIMS ${chosen.actionType.fsmLabel}."
        }
        val prose = "Executed ${chosen.ruleId} [v${program.version} PC#${chosen.pc} ${chosen.opcode}]: moving ${chosen.simsStyle.cueWord}, ${labelOf(chosen.subjectId)} $verbPhrase ${labelOf(chosen.objectId)}.$causalTail"
        val entry = StoryLogEntry(
            tick = nextTick,
            tenseTag = "CODE v${program.version} (t=$nextTick)",
            prose = prose,
            tripleSummary = "(${emittedTriple.subjectId}, ${emittedTriple.relation}, ${emittedTriple.objectId}, t=$nextTick)",
            metaRuleNote = if (chosen.metaPass) "PC#${chosen.pc} META_PASS -> ${chosen.ruleId}" else "PC#${chosen.pc} -> ${chosen.ruleId}"
        )
        val trace = "v${program.version} PC#${chosen.pc} [${chosen.opcode}] ${chosen.ruleId} -> (${chosen.subjectId}, ${chosen.relation}, ${chosen.objectId}) -> SIMS(${chosen.simsStyle.name}, ${chosen.actionType.name})"
        return com.example.model.CompiledRpgExecution(
            executedInstruction = chosen,
            emittedTriple = emittedTriple,
            storyEntry = entry,
            traceLine = trace
        )
    }

    fun compileRulesToCode(
        format: CodeTargetFormat,
        rules: List<StochasticRule>,
        triples: List<SemanticTriple>,
        currentTick: Int
    ): String {
        val program = compileGrammarProgram(
            version = 1,
            format = format,
            rules = rules,
            triples = triples,
            currentTick = currentTick
        )
        return program.sourceCode
    }

    private fun compileInstructionsToCode(
        version: Int,
        format: CodeTargetFormat,
        instructions: List<com.example.model.CompiledRpgInstruction>,
        triples: List<SemanticTriple>,
        currentTick: Int
    ): String = when (format) {
        CodeTargetFormat.KOTLIN_SIMS_FSM -> buildString {
            appendLine("// Grammar-Compiled RPG Program v$version (${instructions.size} executable ops)")
            appendLine("// Active Tick: t = $currentTick | Triples: ${triples.size}")
            appendLine()
            appendLine("fun executeCompiledRpgTurn(triples: MutableList<SemanticTriple>, rng: Float): RpgStep {")
            instructions.forEach { op ->
                appendLine("  // PC#${op.pc}: ${op.guardSummary}")
                appendLine("  if (rng <= ${"%.2f".format(op.probability)}f) { // ${op.opcode}")
                appendLine("    triples += SemanticTriple(\"${op.subjectId}\", \"${op.relation}\", \"${op.objectId}\", $currentTick)")
                appendLine("    return RpgStep(rule=\"${op.ruleId}\", style=MotionStyle.${op.simsStyle.name}, fsm=\"${op.actionType.fsmLabel}\", clues=+${op.clueGain})")
                appendLine("  }")
            }
            appendLine("  return RpgStep(rule=\"FALLBACK\", style=MotionStyle.CAUTIOUS, fsm=\"FSM::IDLE\", clues=0)")
            appendLine("}")
        }

        CodeTargetFormat.TR183_RULES -> buildString {
            appendLine("/* Grammar-Compiled TR183 Program v$version (${instructions.size} opcodes) */")
            appendLine("CLOCK NOW = $currentTick;")
            appendLine()
            triples.takeLast(5).forEach { t ->
                appendLine("TRIPLE(${t.subjectId}, ${t.relation}, ${t.objectId}) @ t=${t.timestamp};")
            }
            appendLine()
            instructions.forEach { op ->
                val metaFlag = if (op.metaPass) " [META_PASS_RULE]" else ""
                appendLine("PC#${op.pc} ${op.ruleId}$metaFlag P=${"%.2f".format(op.probability)}:")
                appendLine("  WHEN ${op.guardSummary}")
                appendLine("  EMIT (${op.subjectId}, ${op.relation}, ${op.objectId}, NOW)")
                appendLine("  EXEC SIMS(${op.simsStyle.name}, ${op.actionType.name});")
            }
        }

        CodeTargetFormat.SCENE_JSON -> buildString {
            appendLine("{")
            appendLine("  \"program_version\": $version,")
            appendLine("  \"engine\": \"TR183_GRAMMAR_TO_CODE_RPG\",")
            appendLine("  \"clock_now\": $currentTick,")
            appendLine("  \"triples\": [")
            triples.takeLast(4).forEachIndexed { idx, t ->
                val comma = if (idx < triples.takeLast(4).lastIndex) "," else ""
                appendLine("    {\"s\": \"${t.subjectId}\", \"r\": \"${t.relation}\", \"o\": \"${t.objectId}\", \"t\": ${t.timestamp}}$comma")
            }
            appendLine("  ],")
            appendLine("  \"compiled_opcodes\": [")
            instructions.forEachIndexed { idx, op ->
                val comma = if (idx < instructions.lastIndex) "," else ""
                appendLine("    {\"pc\": ${op.pc}, \"op\": \"${op.opcode}\", \"rule\": \"${op.ruleId}\", \"p\": ${"%.2f".format(op.probability)}, \"sims\": \"${op.simsStyle.name}\"}$comma")
            }
            appendLine("  ]")
            appendLine("}")
        }
    }
}
