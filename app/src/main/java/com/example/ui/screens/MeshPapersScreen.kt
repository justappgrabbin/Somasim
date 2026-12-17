package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SimsPaperRepository
import com.example.model.CapabilityAxis
import com.example.model.HsiParadigm
import com.example.model.PaperSectionInfo
import com.example.model.RelatedWorkMethod
import com.example.ui.components.MonoTagBadge
import com.example.ui.components.SectionHeading
import com.example.ui.theme.LocalSimsColors
import com.example.viewmodel.SimsUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MeshPapersScreen(
    uiState: SimsUiState,
    onSelectParadigm: (HsiParadigm) -> Unit,
    onToggleMethod: (String) -> Unit,
    onSelectAxis: (Int) -> Unit,
    onSelectPaperSection: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val simsColors = LocalSimsColors.current
    val filteredMethods = SimsPaperRepository.relatedWorks.filter {
        uiState.selectedParadigm == HsiParadigm.ALL || it.paradigm == uiState.selectedParadigm
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 5-Pipeline Architecture Card (AutoNovel + AutoCode + AutoGame + AutoVisual Planner + Synthesizer)
        item {
            FivePipelineArchitectureCard(
                onCopyBibtex = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("TR183 + SIMS BibTeX", SimsPaperRepository.combinedBibtex)
                    )
                    onShowMessage("Combined TR183 + SIMS BibTeX copied")
                }
            )
        }

        // Visual §2 Dichotomy Comparison
        item {
            MeshVisualComparisonCard()
        }

        // 5-Axis Radar Comparison
        item {
            MeshGapRadarCard(
                axes = SimsPaperRepository.capabilityAxes,
                selectedAxisIndex = uiState.selectedAxisIndex,
                onSelectAxis = onSelectAxis
            )
        }

        // TR183 + SIMS Section Map
        item {
            SectionHeading(
                eyebrow = "Research Foundations",
                title = "TR183 (1973) × SIMS (§2) Architecture",
                accentColor = simsColors.ragViolet
            )
        }

        items(SimsPaperRepository.paperSections, key = { it.id }) { section ->
            UnifiedPaperSectionCard(
                section = section,
                expanded = uiState.expandedPaperSectionId == section.id,
                onClick = { onSelectPaperSection(section.id) }
            )
        }

        // Section 2 Literature Taxonomy
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading(
                    eyebrow = "arXiv:2411.19921v2#S2",
                    title = "HSI Literature Taxonomy",
                    accentColor = simsColors.physicsCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HsiParadigm.entries.forEach { paradigm ->
                        FilterChip(
                            selected = uiState.selectedParadigm == paradigm,
                            onClick = { onSelectParadigm(paradigm) },
                            label = {
                                Text(
                                    text = "${paradigm.title} (${paradigm.badge})",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("paradigm_chip_${paradigm.name.lowercase()}")
                        )
                    }
                }
            }
        }

        items(filteredMethods, key = { it.id }) { method ->
            RelatedWorkMethodCard(
                method = method,
                expanded = uiState.expandedMethodId == method.id,
                onToggle = { onToggleMethod(method.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FivePipelineArchitectureCard(onCopyBibtex: () -> Unit) {
    val simsColors = LocalSimsColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "SIMS stylized human-scene interaction mesh hero banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonoTagBadge("TR183 (1973)", simsColors.styleAmber, icon = Icons.Filled.Hub)
                    MonoTagBadge(SimsPaperRepository.SECTION_TARGET, simsColors.physicsCyan, icon = Icons.Filled.Science)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Unified 5-Pipeline RPG Architecture",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PipelineRow("1. AutoNovel", "TR183 semantic triples & prose compiler write world events.", simsColors.validEmerald)
                PipelineRow("2. AutoCode", "Stochastic production rules compile into Kotlin & SIMS FSM code.", simsColors.physicsCyan)
                PipelineRow("3. AutoGame", "Playable choices, stats, and meta-rule dialogue mutate world state.", simsColors.styleAmber)
                PipelineRow("4. AutoVisual Planner", "Visual Bible locks traits (scars, outfits) into structured shot specs.", simsColors.ragViolet)
                PipelineRow("5. AutoVisual Synthesizer", "SIMS articulated mesh video + procedural photo synthesis render shots.", simsColors.kinematicCoral)

                Button(
                    onClick = onCopyBibtex,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("copy_combined_bibtex_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy TR183 + SIMS BibTeX")
                }
            }
        }
    }
}

@Composable
private fun PipelineRow(title: String, detail: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MonoTagBadge(title, color)
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MeshVisualComparisonCard() {
    val simsColors = LocalSimsColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeading(
                eyebrow = "SIMS §2 Mesh Foundation",
                title = "Kinematic Artifacts vs. Physics Grounding",
                accentColor = simsColors.kinematicCoral
            )
            Image(
                painter = painterResource(id = R.drawable.img_kinematic_vs_physics),
                contentDescription = "Side-by-side comparison of floating kinematic wireframe vs grounded physics mesh",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
        }
    }
}

@Composable
private fun MeshGapRadarCard(
    axes: List<CapabilityAxis>,
    selectedAxisIndex: Int,
    onSelectAxis: (Int) -> Unit
) {
    val simsColors = LocalSimsColors.current
    val safeIndex = selectedAxisIndex.coerceIn(0, axes.lastIndex)
    val selectedAxis = axes[safeIndex]

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeading(
                eyebrow = "Interactive §2 Gap Matrix",
                title = "5-Axis Capability Comparison",
                accentColor = simsColors.validEmerald
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                MonoTagBadge("Kinematic (§2.1)", simsColors.kinematicCoral)
                MonoTagBadge("Prior Physics (§2.2)", simsColors.styleAmber)
                MonoTagBadge("SIMS + TR183", simsColors.physicsCyan)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                val cyan = simsColors.physicsCyan
                val coral = simsColors.kinematicCoral
                val amber = simsColors.styleAmber

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.40f
                    val count = axes.size

                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ring ->
                        val ringPath = Path()
                        for (i in 0 until count) {
                            val angle = -PI / 2.0 + (2.0 * PI * i / count)
                            val pt = Offset(
                                center.x + (radius * ring * cos(angle)).toFloat(),
                                center.y + (radius * ring * sin(angle)).toFloat()
                            )
                            if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                        }
                        ringPath.close()
                        drawPath(ringPath, color = outlineColor, style = Stroke(width = 1.2f))
                    }

                    for (i in 0 until count) {
                        val angle = -PI / 2.0 + (2.0 * PI * i / count)
                        val end = Offset(
                            center.x + (radius * cos(angle)).toFloat(),
                            center.y + (radius * sin(angle)).toFloat()
                        )
                        drawLine(
                            color = if (i == safeIndex) cyan else outlineColor,
                            start = center,
                            end = end,
                            strokeWidth = if (i == safeIndex) 3f else 1.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    fun drawPoly(scores: List<Float>, color: Color, fillAlpha: Float) {
                        val poly = Path()
                        scores.forEachIndexed { i, score ->
                            val angle = -PI / 2.0 + (2.0 * PI * i / count)
                            val r = radius * score
                            val pt = Offset(
                                center.x + (r * cos(angle)).toFloat(),
                                center.y + (r * sin(angle)).toFloat()
                            )
                            if (i == 0) poly.moveTo(pt.x, pt.y) else poly.lineTo(pt.x, pt.y)
                        }
                        poly.close()
                        drawPath(poly, color = color.copy(alpha = fillAlpha))
                        drawPath(poly, color = color, style = Stroke(width = 3f))
                    }

                    drawPoly(axes.map { it.kinematicScore }, coral, 0.12f)
                    drawPoly(axes.map { it.priorPhysicsScore }, amber, 0.12f)
                    drawPoly(axes.map { it.simsScore }, cyan, 0.20f)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                axes.forEachIndexed { index, axis ->
                    FilterChip(
                        selected = index == safeIndex,
                        onClick = { onSelectAxis(index) },
                        label = { Text(axis.label, style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(selectedAxis.label, style = MaterialTheme.typography.titleSmall)
                    Text(selectedAxis.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedPaperSectionCard(
    section: PaperSectionInfo,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val simsColors = LocalSimsColors.current
    val accent = if (section.isSpotlight) simsColors.physicsCyan else simsColors.ragViolet

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoTagBadge(section.number, accent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(section.title, style = MaterialTheme.typography.titleSmall)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(section.takeaway, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        section.keyConcepts.forEach { concept ->
                            MonoTagBadge(concept, accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedWorkMethodCard(
    method: RelatedWorkMethod,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val simsColors = LocalSimsColors.current
    val accentColor = when (method.paradigm) {
        HsiParadigm.KINEMATIC -> simsColors.kinematicCoral
        HsiParadigm.PHYSICS -> simsColors.styleAmber
        HsiParadigm.SIMS, HsiParadigm.ALL -> simsColors.physicsCyan
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (expanded) 1.5.dp else 1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MonoTagBadge(method.subsectionLabel, accentColor)
                    Text(method.name, style = MaterialTheme.typography.titleMedium)
                    Text(method.citationTag, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }
            Text(method.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ScoreBarRow("Physical Plausibility", method.physicalPlausibility, simsColors.validEmerald)
                    ScoreBarRow("Long-Horizon Flow", method.longHorizonScore, simsColors.physicsCyan)
                    ScoreBarRow("Style Expressiveness", method.styleExpressiveness, simsColors.styleAmber)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, null, tint = simsColors.validEmerald, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Strengths", style = MaterialTheme.typography.labelLarge, color = simsColors.validEmerald)
                            }
                            method.strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WarningAmber, null, tint = simsColors.kinematicCoral, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("§2 Gaps", style = MaterialTheme.typography.labelLarge, color = simsColors.kinematicCoral)
                            }
                            method.limitations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }

                    Surface(
                        color = simsColors.physicsCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, simsColors.physicsCyan.copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = simsColors.physicsCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(method.simsResolution, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBarRow(label: String, value: Float, color: Color) {
    val animatedValue by animateFloatAsState(value, spring(stiffness = 300f), label = "score")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(animatedValue * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedValue)
                    .height(7.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(color)
            )
        }
    }
}
