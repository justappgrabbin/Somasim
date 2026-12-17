package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.KleinTr183Engine
import com.example.model.NodeKind
import com.example.model.RpgChoice
import com.example.model.SemanticNode
import com.example.model.SemanticTriple
import com.example.model.StoryLogEntry
import com.example.ui.components.MonoTagBadge
import com.example.ui.components.SectionHeading
import com.example.ui.theme.LocalSimsColors
import com.example.viewmodel.SimsUiState
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorylinesScreen(
    uiState: SimsUiState,
    onSelectNode: (String) -> Unit,
    onChooseAction: (RpgChoice) -> Unit,
    onGenerateGrammarBeat: () -> Unit,
    onStageInVideo: () -> Unit,
    onResetCampaign: () -> Unit,
    onSyncNow: () -> Unit,
    onCreateCampaign: (String) -> Unit,
    onSelectCampaign: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val simsColors = LocalSimsColors.current
    val stats = uiState.rpgStats
    val selectedNode = uiState.nodes.firstOrNull { it.id == uiState.selectedNodeId }
    val connectedTriples = uiState.triples.filter {
        it.subjectId == uiState.selectedNodeId || it.objectId == uiState.selectedNodeId
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // RPG Status HUD + Cloud Campaign Switcher
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WAY 2 · TR183 GENERATIVE GRAMMAR RPG",
                                style = MaterialTheme.typography.labelSmall,
                                color = simsColors.physicsCyan
                            )
                            Text(
                                text = uiState.activeCampaignTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onSyncNow,
                            modifier = Modifier.testTag("sync_campaign_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = "Save campaign to cloud",
                                tint = simsColors.validEmerald
                            )
                        }
                        IconButton(
                            onClick = onResetCampaign,
                            modifier = Modifier.testTag("reset_story_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reset RPG campaign"
                            )
                        }
                    }

                    if (uiState.syncErrorMessage != null) {
                        Surface(
                            color = simsColors.kinematicCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, simsColors.kinematicCoral.copy(alpha = 0.45f)),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = uiState.syncErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = simsColors.kinematicCoral,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.savedCampaigns.forEach { summary ->
                            val isSelected = summary.id == uiState.activeCampaignId
                            androidx.compose.material3.FilterChip(
                                selected = isSelected,
                                onClick = { onSelectCampaign(summary.id) },
                                label = { Text("${summary.title} (t=${summary.tick})") }
                            )
                        }
                        androidx.compose.material3.AssistChip(
                            onClick = { onCreateCampaign("Manor Run #${uiState.savedCampaigns.size + 1}") },
                            label = { Text("+ New Cloud Run") },
                            modifier = Modifier.testTag("new_campaign_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HudStatPill("NOW Clock", "t=${stats.tick}", simsColors.physicsCyan, Modifier.weight(1f))
                        HudStatPill("Resolve", "${stats.resolve}%", simsColors.validEmerald, Modifier.weight(1f))
                        HudStatPill("Suspicion", "${stats.suspicion}%", simsColors.kinematicCoral, Modifier.weight(1f))
                        HudStatPill("Clues", "${stats.cluesFound}", simsColors.styleAmber, Modifier.weight(1f))
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonoTagBadge(
                            text = "Code v${uiState.compiledProgram.version} (${uiState.compiledProgram.instructions.size} ops)",
                            accentColor = simsColors.physicsCyan
                        )
                        stats.learnedMetaRules.forEach { ruleName ->
                            MonoTagBadge(
                                text = ruleName,
                                accentColor = simsColors.ragViolet,
                                icon = Icons.Filled.AutoAwesome
                            )
                        }
                    }

                    if (uiState.lastExecutedTrace != null) {
                        Surface(
                            color = simsColors.validEmerald.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, simsColors.validEmerald.copy(alpha = 0.35f)),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "VM Trace: ${uiState.lastExecutedTrace}",
                                style = MaterialTheme.typography.labelSmall,
                                color = simsColors.validEmerald,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            )
                        }
                    }

                    androidx.compose.material3.FilledTonalButton(
                        onClick = onGenerateGrammarBeat,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_grammar_beat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Compiled RPG Code (v${uiState.compiledProgram.version})")
                    }
                }
            }
        }

        // Interactive Directed Semantic Network Canvas
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeading(
                            eyebrow = "UW-CS TR183 Deep Structure",
                            title = "Live Semantic Network",
                            accentColor = simsColors.ragViolet
                        )
                        MonoTagBadge("${uiState.triples.size} Triples", simsColors.physicsCyan)
                    }

                    SemanticGraphCanvas(
                        nodes = uiState.nodes,
                        triples = uiState.triples,
                        selectedNodeId = uiState.selectedNodeId,
                        onSelectNode = onSelectNode
                    )

                    if (selectedNode != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Selected Node: ${selectedNode.label} (${selectedNode.kind.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                connectedTriples.takeLast(3).forEach { triple ->
                                    Text(
                                        text = "(${triple.subjectId}) —[${triple.relation} @ t=${triple.timestamp}]→ (${triple.objectId})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (triple.isMetaRule) simsColors.ragViolet else simsColors.physicsCyan
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onStageInVideo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stage_story_in_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Stage Active Beat in SIMS Mesh Video")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Procedural RPG Choices synthesized from active & inferred grammar rules
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(
                    eyebrow = "Procedural Game Turns From Active Grammar",
                    title = "Next Turn Decisions (${uiState.proceduralChoices.size})",
                    accentColor = simsColors.styleAmber
                )
                uiState.proceduralChoices.forEach { choice ->
                    RpgChoiceCard(
                        choice = choice,
                        onChoose = { onChooseAction(choice) }
                    )
                }
            }
        }

        // Compiled Transformational Prose Chronicle
        item {
            SectionHeading(
                eyebrow = "TR183 Tense-Aware Discourse",
                title = "Novel Chronicle",
                accentColor = simsColors.validEmerald
            )
        }

        items(uiState.storyLog, key = { "${it.tick}_${it.tripleSummary}_${it.tenseTag}" }) { entry ->
            StoryChronicleCard(entry = entry)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HudStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun SemanticGraphCanvas(
    nodes: List<SemanticNode>,
    triples: List<SemanticTriple>,
    selectedNodeId: String,
    onSelectNode: (String) -> Unit
) {
    val simsColors = LocalSimsColors.current
    val bg = MaterialTheme.colorScheme.background
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .background(bg, MaterialTheme.shapes.medium)
            .pointerInput(nodes) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val nearest = nodes.minByOrNull { node ->
                        hypot(tapOffset.x - node.xFraction * w, tapOffset.y - node.yFraction * h)
                    }
                    if (nearest != null) {
                        val dist = hypot(tapOffset.x - nearest.xFraction * w, tapOffset.y - nearest.yFraction * h)
                        if (dist <= 95f) onSelectNode(nearest.id)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val nodePos = nodes.associate { it.id to Offset(it.xFraction * w, it.yFraction * h) }

            // Draw directed edges from triples
            triples.forEachIndexed { index, triple ->
                val p1 = nodePos[triple.subjectId] ?: return@forEachIndexed
                val p2 = nodePos[triple.objectId] ?: return@forEachIndexed
                val isLatest = index == triples.lastIndex
                val isSelectedEdge = triple.subjectId == selectedNodeId || triple.objectId == selectedNodeId
                val edgeColor = when {
                    triple.isMetaRule -> simsColors.ragViolet
                    isLatest -> simsColors.styleAmber
                    isSelectedEdge -> simsColors.physicsCyan
                    else -> simsColors.gridLine.copy(alpha = 0.5f)
                }
                drawLine(
                    color = edgeColor,
                    start = p1,
                    end = p2,
                    strokeWidth = if (isLatest || isSelectedEdge) 4f else 2f,
                    cap = StrokeCap.Round
                )
            }

            // Draw nodes
            nodes.forEach { node ->
                val center = Offset(node.xFraction * w, node.yFraction * h)
                val color = when (node.kind) {
                    NodeKind.HERO -> simsColors.physicsCyan
                    NodeKind.NPC -> simsColors.kinematicCoral
                    NodeKind.LOCATION -> simsColors.validEmerald
                    NodeKind.RELIC -> simsColors.styleAmber
                    NodeKind.META_RULE -> simsColors.ragViolet
                }
                val isSelected = node.id == selectedNodeId
                if (isSelected) {
                    drawCircle(
                        color = color.copy(alpha = 0.28f),
                        radius = 30f,
                        center = center
                    )
                }
                drawCircle(color = color, radius = 16f, center = center)
                drawCircle(
                    color = onSurface,
                    radius = 16f,
                    center = center,
                    style = Stroke(width = if (isSelected) 3.5f else 1.5f)
                )
            }
        }

        // Overlay crisp node labels
        nodes.forEach { node ->
            val alignBiasX = (node.xFraction - 0.5f) * 2f
            val alignBiasY = (node.yFraction - 0.5f) * 2f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = node.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (node.id == selectedNodeId) simsColors.physicsCyan else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(
                        androidx.compose.ui.BiasAlignment(
                            horizontalBias = alignBiasX.coerceIn(-0.92f, 0.92f),
                            verticalBias = (alignBiasY + 0.14f).coerceIn(-0.92f, 0.96f)
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun RpgChoiceCard(
    choice: RpgChoice,
    onChoose: () -> Unit
) {
    val simsColors = LocalSimsColors.current
    OutlinedButton(
        onClick = onChoose,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rpg_choice_${choice.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = choice.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                MonoTagBadge(choice.style.label, simsColors.styleAmber)
            }
            Text(
                text = choice.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StoryChronicleCard(entry: StoryLogEntry) {
    val simsColors = LocalSimsColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoTagBadge(entry.tenseTag, simsColors.validEmerald)
                if (entry.metaRuleNote != null) {
                    MonoTagBadge(entry.metaRuleNote, simsColors.ragViolet)
                }
            }
            Text(
                text = entry.prose,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = entry.tripleSummary,
                style = MaterialTheme.typography.labelSmall,
                color = simsColors.physicsCyan
            )
        }
    }
}
