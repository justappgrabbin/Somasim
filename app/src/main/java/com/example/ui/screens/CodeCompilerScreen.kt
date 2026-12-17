package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CodeTargetFormat
import com.example.model.StochasticRule
import com.example.ui.components.MonoTagBadge
import com.example.ui.components.SectionHeading
import com.example.ui.theme.LocalSimsColors
import com.example.viewmodel.SimsUiState

@Composable
fun CodeCompilerScreen(
    uiState: SimsUiState,
    onSelectFormat: (CodeTargetFormat) -> Unit,
    onToggleRule: (String) -> Unit,
    onProbabilityChange: (String, Float) -> Unit,
    onAutoInferRule: () -> Unit,
    onRunStochasticTick: () -> Unit,
    onCustomRelationChange: (String) -> Unit,
    onCycleCustomSubject: () -> Unit,
    onCycleCustomObject: () -> Unit,
    onInjectCustomTriple: () -> Unit,
    onPlayInRpg: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val simsColors = LocalSimsColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(
                    eyebrow = "Grammar → Code → Executable RPG",
                    title = "Grammar-Compiled RPG Program",
                    accentColor = simsColors.physicsCyan
                )
                Text(
                    text = "TR183 + COLING '73 rules compile into executable RPG opcodes (v${uiState.compiledProgram.version}, ${uiState.compiledProgram.instructions.size} ops) that directly run turns, write story beats, and drive the SIMS mesh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoTagBadge("Program v${uiState.compiledProgram.version}", simsColors.validEmerald)
                    MonoTagBadge("${uiState.compiledProgram.instructions.size} Executable Ops", simsColors.ragViolet)
                }
            }
        }

        // Format switcher + compiled code block
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, simsColors.physicsCyan.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CodeTargetFormat.entries.forEach { format ->
                            FilterChip(
                                selected = uiState.codeFormat == format,
                                onClick = { onSelectFormat(format) },
                                label = { Text(format.label, style = MaterialTheme.typography.labelLarge) },
                                modifier = Modifier.testTag("code_format_${format.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = uiState.compiledCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = simsColors.validEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }

                    if (uiState.lastExecutedTrace != null) {
                        Surface(
                            color = simsColors.validEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, simsColors.validEmerald.copy(alpha = 0.45f)),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Last VM Execution: ${uiState.lastExecutedTrace}",
                                style = MaterialTheme.typography.labelSmall,
                                color = simsColors.validEmerald,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onRunStochasticTick()
                                onShowMessage("Executed compiled RPG program v${uiState.compiledProgram.version}")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("run_stochastic_tick_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run Compiled RPG")
                        }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("TR183 Compiled Code", uiState.compiledCode)
                                )
                                onShowMessage("Compiled code copied to clipboard")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_compiled_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Code")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onAutoInferRule()
                                onShowMessage("Auto-inferred rule & recompiled RPG program")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_infer_rule_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Infer Rule")
                        }
                        OutlinedButton(
                            onClick = onPlayInRpg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_rpg_from_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View in RPG")
                        }
                    }
                }
            }
        }

        // Quick Semantic Triple Builder
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        eyebrow = "Semantic Triple Injector",
                        title = "Add Triple to Story Graph",
                        accentColor = simsColors.styleAmber
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCycleCustomSubject,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cycle_subject_button")
                        ) {
                            Text("S: ${uiState.customSubjectId}", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCycleCustomObject,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cycle_object_button")
                        ) {
                            Text("O: ${uiState.customObjectId}", maxLines = 1)
                        }
                    }
                    OutlinedTextField(
                        value = uiState.customRelation,
                        onValueChange = onCustomRelationChange,
                        label = { Text("Relation Edge (e.g., TRUSTS, STEALS, WARNS)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_relation_input")
                    )
                    Button(
                        onClick = onInjectCustomTriple,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inject_triple_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compile Triple at t=${uiState.rpgStats.tick + 1}")
                    }
                }
            }
        }

        // Stochastic Production Rules List
        item {
            SectionHeading(
                eyebrow = "Simulation Model Productions",
                title = "Stochastic Rule Weights",
                accentColor = simsColors.ragViolet
            )
        }

        items(uiState.rules, key = { it.id }) { rule ->
            StochasticRuleCard(
                rule = rule,
                onToggle = { onToggleRule(rule.id) },
                onProbabilityChange = { p -> onProbabilityChange(rule.id, p) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun StochasticRuleCard(
    rule: StochasticRule,
    onToggle: () -> Unit,
    onProbabilityChange: (Float) -> Unit
) {
    val simsColors = LocalSimsColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (rule.enabled) simsColors.ragViolet.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoTagBadge(rule.name, simsColors.physicsCyan, icon = Icons.Filled.Code)
                        if (rule.isMetaPass) {
                            MonoTagBadge("META-PASS", simsColors.ragViolet)
                        }
                    }
                    Text(
                        text = rule.conditionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("rule_switch_${rule.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "p=${(rule.probability * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = simsColors.styleAmber
                )
                Slider(
                    value = rule.probability,
                    onValueChange = onProbabilityChange,
                    valueRange = 0.1f..1.0f,
                    enabled = rule.enabled,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                MonoTagBadge(rule.simsStyle.label, simsColors.validEmerald)
            }
        }
    }
}
