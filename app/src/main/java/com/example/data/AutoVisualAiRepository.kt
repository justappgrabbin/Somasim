package com.example.data

import com.example.model.ContinuityVerificationReport
import com.example.model.MotionStyle
import com.example.model.PlannedVisualShot
import com.example.model.RpgActionType
import com.example.model.RpgCameraPreset
import com.example.model.SemanticTriple
import com.example.model.StoryLogEntry
import com.example.model.VideoLightingMood
import com.example.model.VisualBibleEntry

object VisualBiblePlanner {

    val defaultBible: List<VisualBibleEntry> = listOf(
        VisualBibleEntry(
            id = "vb_hero",
            entityName = "Investigator (Hero)",
            roleTag = "SIMS Mesh #01",
            persistentTraits = "Sharp jawline, brass pocket chronometer, soot mark on right cuff",
            outfitRule = "Charcoal trench coat, indigo waistcoat, leather boots",
            continuityLocked = true
        ),
        VisualBibleEntry(
            id = "vb_evelina",
            entityName = "Lady Evelina",
            roleTag = "NPC #02 · Key Witness",
            persistentTraits = "Crescent scar on left cheek, silver hairpin, calm posture",
            outfitRule = "Deep emerald velvet gown with gold filigree brooch",
            continuityLocked = true
        ),
        VisualBibleEntry(
            id = "vb_mercer",
            entityName = "Dr. Mercer",
            roleTag = "NPC #03 · Suspect",
            persistentTraits = "Cracked brass monocle, ink-stained fingers, slight stoop",
            outfitRule = "Burgundy frock coat, spectacles chain",
            continuityLocked = true
        ),
        VisualBibleEntry(
            id = "vb_study",
            entityName = "Clockwork Study",
            roleTag = "Location Anchor",
            persistentTraits = "Octagonal oak table, cipher ledger, twin brass candelabras, parlor armchair",
            outfitRule = "Warm candlelit shadows balanced with cool cyan wireframe telemetry",
            continuityLocked = true
        )
    )

    fun buildShotSpec(
        tick: Int,
        latestTriple: SemanticTriple?,
        actionType: RpgActionType,
        style: MotionStyle,
        camera: RpgCameraPreset,
        lighting: VideoLightingMood,
        bible: List<VisualBibleEntry>
    ): PlannedVisualShot {
        val locks = bible.filter { it.continuityLocked }.map { "${it.entityName}: ${it.persistentTraits}" }
        val tripleDesc = latestTriple?.let { "(${it.subjectId}, ${it.relation}, ${it.objectId}, t=${it.timestamp})" }
            ?: "(hero, LOCATED_IN, study, t=1)"
        val promptSpec = buildString {
            appendLine("SHOT_SPEC #t${tick.toString().padStart(2, '0')} | ${lighting.label} | ${camera.label}")
            appendLine("World Fact: $tripleDesc")
            appendLine("Action Beat: ${actionType.label} -> ${actionType.fsmLabel} [${style.label}: \"${style.cueWord}\"]")
            appendLine("Continuity Locks (${locks.size}): ${locks.joinToString(" | ")}")
        }.trim()

        return PlannedVisualShot(
            shotId = "SHOT_T${tick.toString().padStart(2, '0')}",
            location = "Clockwork Study",
            mood = lighting.label,
            cameraFraming = "${camera.label} (${camera.zoom}x)",
            actors = listOf("Investigator (Hero)", "Lady Evelina"),
            props = listOf("Oak Table", "Cipher Ledger", "Parlor Armchair", "Brass Key"),
            animationBeat = "${actionType.fsmLabel} · ${style.label} (${style.cadenceMultiplier}x cadence)",
            continuityLocks = locks,
            compiledPromptSpec = promptSpec
        )
    }

    fun verifyShotContinuity(
        shot: PlannedVisualShot,
        latestStory: StoryLogEntry?,
        fsmCode: String
    ): ContinuityVerificationReport {
        val storyLine = latestStory?.let {
            "Tick t=${it.tick}: ${it.tripleSummary} — ${it.prose.take(120)}${if (it.prose.length > 120) "…" else ""}"
        } ?: "Initial manor scene anchored at t=1."
        return ContinuityVerificationReport(
            shotId = shot.shotId,
            storyAlignment = storyLine,
            lockCount = shot.continuityLocks.size,
            verifiedLocks = shot.continuityLocks,
            simsFsmSummary = "${shot.animationBeat} ($fsmCode) · ${shot.cameraFraming} · ${shot.mood}"
        )
    }
}
