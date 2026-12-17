package com.example.data

import androidx.annotation.Keep
import com.example.engine.KleinTr183Engine
import com.example.model.MotionStyle
import com.example.model.PhotoFilterStyle
import com.example.model.RpgActionType
import com.example.model.RpgStats
import com.example.model.SemanticTriple
import com.example.model.SimulationMode
import com.example.model.StochasticRule
import com.example.model.StoryLogEntry
import com.example.model.VisualBibleEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class RpgCampaignDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "The Clockwork Manor Mystery",
    val activeLocation: String = "Clockwork Study",
    val tick: Long = 1L,
    val resolve: Long = 85L,
    val suspicion: Long = 20L,
    val cluesFound: Long = 1L,
    val selectedNodeId: String = "hero",
    val learnedMetaRules: List<String> = listOf("RULE_VERIFY_ALIBI"),
    val triples: List<Map<String, Any>> = emptyList(),
    val rules: List<Map<String, Any>> = emptyList(),
    val storyLog: List<Map<String, Any>> = emptyList(),
    val visualBible: List<Map<String, Any>> = emptyList(),
    val simulationMode: String = SimulationMode.SIMS_STYLIZED.name,
    val simulationStyle: String = MotionStyle.CAUTIOUS.name,
    val activeActionType: String = RpgActionType.INSPECT_RELIC.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProceduralShotDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shotId: String = "",
    val title: String = "",
    val caption: String = "",
    val tick: Long = 1L,
    val filterStyle: String = PhotoFilterStyle.PLOTTER_1973.name,
    val tripleTag: String = "",
    val compiledPromptSpec: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object RpgFirestoreMapper {

    fun triplesToMaps(triples: List<SemanticTriple>): List<Map<String, Any>> =
        triples.takeLast(60).map { t ->
            mapOf(
                "id" to t.id,
                "subjectId" to t.subjectId,
                "relation" to t.relation,
                "objectId" to t.objectId,
                "timestamp" to t.timestamp.toLong(),
                "metaRule" to t.isMetaRule
            )
        }

    fun mapsToTriples(maps: List<Map<String, Any>>): List<SemanticTriple> {
        if (maps.isEmpty()) return KleinTr183Engine.initialTriples
        return maps.mapIndexedNotNull { idx, raw ->
            val subjectId = raw["subjectId"] as? String ?: return@mapIndexedNotNull null
            val relation = raw["relation"] as? String ?: return@mapIndexedNotNull null
            val objectId = raw["objectId"] as? String ?: return@mapIndexedNotNull null
            SemanticTriple(
                id = (raw["id"] as? String)?.takeIf { it.isNotBlank() } ?: "t_cloud_$idx",
                subjectId = subjectId,
                relation = relation,
                objectId = objectId,
                timestamp = (raw["timestamp"] as? Number)?.toInt() ?: idx,
                isMetaRule = raw["metaRule"] as? Boolean ?: false
            )
        }.ifEmpty { KleinTr183Engine.initialTriples }
    }

    fun rulesToMaps(rules: List<StochasticRule>): List<Map<String, Any>> =
        rules.take(25).map { r ->
            mapOf(
                "id" to r.id,
                "name" to r.name,
                "conditionSummary" to r.conditionSummary,
                "probability" to r.probability.toDouble(),
                "newSubjectId" to r.newSubjectId,
                "newRelation" to r.newRelation,
                "newObjectId" to r.newObjectId,
                "metaPass" to r.isMetaPass,
                "simsStyle" to r.simsStyle.name,
                "simsActionLabel" to r.simsActionLabel,
                "enabled" to r.enabled
            )
        }

    fun mapsToRules(maps: List<Map<String, Any>>): List<StochasticRule> {
        if (maps.isEmpty()) return KleinTr183Engine.initialRules
        return maps.mapIndexedNotNull { idx, raw ->
            val name = raw["name"] as? String ?: return@mapIndexedNotNull null
            val newSubjectId = raw["newSubjectId"] as? String ?: "hero"
            val newRelation = raw["newRelation"] as? String ?: "OBSERVES"
            val newObjectId = raw["newObjectId"] as? String ?: "study"
            val styleName = raw["simsStyle"] as? String ?: MotionStyle.CAUTIOUS.name
            val style = MotionStyle.entries.firstOrNull { it.name == styleName } ?: MotionStyle.CAUTIOUS
            StochasticRule(
                id = (raw["id"] as? String)?.takeIf { it.isNotBlank() } ?: "rule_$idx",
                name = name,
                conditionSummary = raw["conditionSummary"] as? String ?: "IF Active",
                probability = ((raw["probability"] as? Number)?.toFloat() ?: 0.7f).coerceIn(0.1f, 1.0f),
                newSubjectId = newSubjectId,
                newRelation = newRelation,
                newObjectId = newObjectId,
                isMetaPass = raw["metaPass"] as? Boolean ?: false,
                simsStyle = style,
                simsActionLabel = raw["simsActionLabel"] as? String ?: "Execute Rule",
                enabled = raw["enabled"] as? Boolean ?: true
            )
        }.ifEmpty { KleinTr183Engine.initialRules }
    }

    fun storyLogToMaps(entries: List<StoryLogEntry>): List<Map<String, Any>> =
        entries.take(40).map { entry ->
            mapOf(
                "tick" to entry.tick.toLong(),
                "tenseTag" to entry.tenseTag,
                "prose" to entry.prose,
                "tripleSummary" to entry.tripleSummary,
                "metaRuleNote" to entry.metaRuleNote
            ).filterValues { it != null } as Map<String, Any>
        }

    fun mapsToStoryLog(maps: List<Map<String, Any>>): List<StoryLogEntry> {
        if (maps.isEmpty()) return KleinTr183Engine.initialStoryLog
        return maps.mapNotNull { raw ->
            val prose = raw["prose"] as? String ?: return@mapNotNull null
            StoryLogEntry(
                tick = (raw["tick"] as? Number)?.toInt() ?: 1,
                tenseTag = raw["tenseTag"] as? String ?: "NOW",
                prose = prose,
                tripleSummary = raw["tripleSummary"] as? String ?: "",
                metaRuleNote = raw["metaRuleNote"] as? String
            )
        }.ifEmpty { KleinTr183Engine.initialStoryLog }
    }

    fun visualBibleToMaps(entries: List<VisualBibleEntry>): List<Map<String, Any>> =
        entries.take(16).map { vb ->
            mapOf(
                "id" to vb.id,
                "entityName" to vb.entityName,
                "roleTag" to vb.roleTag,
                "persistentTraits" to vb.persistentTraits,
                "outfitRule" to vb.outfitRule,
                "continuityLocked" to vb.continuityLocked
            )
        }

    fun mapsToVisualBible(maps: List<Map<String, Any>>): List<VisualBibleEntry> {
        if (maps.isEmpty()) return VisualBiblePlanner.defaultBible
        return maps.mapIndexedNotNull { idx, raw ->
            val entityName = raw["entityName"] as? String ?: return@mapIndexedNotNull null
            VisualBibleEntry(
                id = (raw["id"] as? String)?.takeIf { it.isNotBlank() } ?: "vb_$idx",
                entityName = entityName,
                roleTag = raw["roleTag"] as? String ?: "Anchor",
                persistentTraits = raw["persistentTraits"] as? String ?: "",
                outfitRule = raw["outfitRule"] as? String ?: "",
                continuityLocked = raw["continuityLocked"] as? Boolean ?: true
            )
        }.ifEmpty { VisualBiblePlanner.defaultBible }
    }

    fun buildCampaignWriteMap(
        userId: String,
        title: String,
        stats: RpgStats,
        selectedNodeId: String,
        triples: List<SemanticTriple>,
        rules: List<StochasticRule>,
        storyLog: List<StoryLogEntry>,
        visualBible: List<VisualBibleEntry>,
        simulationMode: SimulationMode,
        simulationStyle: MotionStyle,
        activeActionType: RpgActionType,
        includeCreateFields: Boolean
    ): Map<String, Any> {
        val base = linkedMapOf<String, Any>(
            "title" to title.trim().take(80).ifEmpty { "The Clockwork Manor Mystery" },
            "activeLocation" to stats.activeLocation.trim().take(60).ifEmpty { "Clockwork Study" },
            "tick" to stats.tick.coerceIn(0, 100000).toLong(),
            "resolve" to stats.resolve.coerceIn(0, 100).toLong(),
            "suspicion" to stats.suspicion.coerceIn(0, 100).toLong(),
            "cluesFound" to stats.cluesFound.coerceIn(0, 10000).toLong(),
            "selectedNodeId" to selectedNodeId.trim().take(64).ifEmpty { "hero" },
            "learnedMetaRules" to stats.learnedMetaRules.take(25),
            "triples" to triplesToMaps(triples),
            "rules" to rulesToMaps(rules),
            "storyLog" to storyLogToMaps(storyLog),
            "visualBible" to visualBibleToMaps(visualBible),
            "simulationMode" to simulationMode.name,
            "simulationStyle" to simulationStyle.name,
            "activeActionType" to activeActionType.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreateFields) {
            base["userId"] = userId
            base["createdAt"] = FieldValue.serverTimestamp()
        }
        return base
    }
}
