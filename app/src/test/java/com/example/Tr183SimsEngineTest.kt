package com.example

import com.example.data.VisualBiblePlanner
import com.example.engine.KleinTr183Engine
import com.example.model.CodeTargetFormat
import com.example.model.MotionStyle
import com.example.model.RpgActionType
import com.example.model.RpgCameraPreset
import com.example.model.VideoLightingMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Tr183SimsEngineTest {

    @Test
    fun inferRuleFromTriples_producesValidRuleAndCompilesToKotlin() {
        val inferred = KleinTr183Engine.inferRuleFromTriples(
            triples = KleinTr183Engine.initialTriples,
            existingRules = KleinTr183Engine.initialRules
        )
        assertTrue(inferred.name.startsWith("R_INFERRED_"))
        val program = KleinTr183Engine.compileGrammarProgram(
            version = 2,
            format = CodeTargetFormat.KOTLIN_SIMS_FSM,
            rules = listOf(inferred) + KleinTr183Engine.initialRules,
            triples = KleinTr183Engine.initialTriples,
            currentTick = 2
        )
        assertTrue(program.sourceCode.contains(inferred.newRelation))
        assertTrue(program.sourceCode.contains("executeCompiledRpgTurn"))
        assertTrue(program.instructions.any { it.ruleId == inferred.id })

        val exec = KleinTr183Engine.executeCompiledRpgProgram(
            program = program,
            triples = KleinTr183Engine.initialTriples,
            nodes = KleinTr183Engine.initialNodes,
            nextTick = 3,
            seed = 1973,
            preferredRuleId = inferred.id
        )
        assertEquals(inferred.id, exec.executedInstruction.ruleId)
        assertEquals(3, exec.emittedTriple.timestamp)
        assertTrue(exec.traceLine.contains("v2 PC#"))

        val dynamicChoices = KleinTr183Engine.buildProceduralChoices(
            rules = listOf(inferred) + KleinTr183Engine.initialRules,
            triples = KleinTr183Engine.initialTriples,
            nodes = KleinTr183Engine.initialNodes
        )
        assertTrue(dynamicChoices.any { it.id == "g_${inferred.id.lowercase()}" })
    }

    @Test
    fun generateGrammarStoryChapter_writesProseAndEmitsTriple() {
        val (triple, entry) = KleinTr183Engine.generateGrammarStoryChapter(
            rules = KleinTr183Engine.initialRules,
            triples = KleinTr183Engine.initialTriples,
            nodes = KleinTr183Engine.initialNodes,
            nextTick = 2,
            seed = 1973
        )
        assertEquals(2, triple.timestamp)
        assertTrue(entry.prose.contains("Chapter Beat t=2"))
        assertTrue(entry.tripleSummary.contains("t=2"))
    }

    @Test
    fun visualBiblePlanner_preservesLockedContinuityTraits() {
        val shot = VisualBiblePlanner.buildShotSpec(
            tick = 4,
            latestTriple = KleinTr183Engine.initialTriples.lastOrNull(),
            actionType = RpgActionType.CONVERSE_NPC,
            style = MotionStyle.HEROIC,
            camera = RpgCameraPreset.HERO_TRACK,
            lighting = VideoLightingMood.CANDLELIT_MANOR,
            bible = VisualBiblePlanner.defaultBible
        )
        assertEquals("SHOT_T04", shot.shotId)
        assertTrue(shot.continuityLocks.any { it.contains("Crescent scar on left cheek") })

        val report = VisualBiblePlanner.verifyShotContinuity(
            shot = shot,
            latestStory = KleinTr183Engine.initialStoryLog.firstOrNull(),
            fsmCode = "FSM::EXEC_STYLE"
        )
        assertEquals("SHOT_T04", report.shotId)
        assertEquals(4, report.lockCount)
        assertTrue(report.simsFsmSummary.contains("FSM::EXEC_STYLE"))
    }
}
