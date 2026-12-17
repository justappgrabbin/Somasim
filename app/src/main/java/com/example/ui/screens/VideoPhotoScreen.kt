package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.ProceduralPhotoRenderer
import com.example.model.MotionStyle
import com.example.model.PhotoFilterStyle
import com.example.model.ProceduralPhotoRecord
import com.example.model.RpgActionType
import com.example.model.RpgCameraPreset
import com.example.model.SimulationMode
import com.example.model.VideoLightingMood
import com.example.ui.components.MonoTagBadge
import com.example.ui.components.SectionHeading
import com.example.ui.theme.LocalSimsColors
import com.example.viewmodel.SimsUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VideoPhotoScreen(
    uiState: SimsUiState,
    onSelectMode: (SimulationMode) -> Unit,
    onSelectStyle: (MotionStyle) -> Unit,
    onSelectActionType: (RpgActionType) -> Unit,
    onSelectLighting: (VideoLightingMood) -> Unit,
    onSelectCamera: (RpgCameraPreset) -> Unit,
    onSelectFilter: (PhotoFilterStyle) -> Unit,
    onTogglePlay: () -> Unit,
    onReset: () -> Unit,
    onProgressChange: (Float) -> Unit,
    onPickBackdropUri: (Uri) -> Unit,
    onClearBackdrop: () -> Unit,
    onCapturePhoto: () -> Unit,
    onPreviewPhoto: (ProceduralPhotoRecord?) -> Unit,
    onToggleBibleLock: (String) -> Unit,
    onVerifyShotContinuity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val simsColors = LocalSimsColors.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickBackdropUri(uri)
    }

    LaunchedEffect(uiState.isVideoPlaying, uiState.simulationStyle, uiState.simulationMode) {
        if (!uiState.isVideoPlaying) return@LaunchedEffect
        var lastTime = withFrameMillis { it }
        while (uiState.isVideoPlaying) {
            val now = withFrameMillis { it }
            val dt = ((now - lastTime).coerceIn(0L, 64L)) / 1000f
            lastTime = now
            val speed = 0.14f * when (uiState.simulationMode) {
                SimulationMode.SIMS_STYLIZED -> uiState.simulationStyle.cadenceMultiplier
                SimulationMode.PRIOR_PHYSICS -> 0.85f
                SimulationMode.KINEMATIC -> 1.0f
            }
            val next = (uiState.videoProgress + dt * speed).let { if (it > 1f) 0f else it }
            onProgressChange(next)
        }
    }

    val effectiveProgress = if (uiState.simulationMode == SimulationMode.PRIOR_PHYSICS) {
        uiState.videoProgress.coerceAtMost(0.48f)
    } else {
        uiState.videoProgress
    }
    val isClipping = uiState.simulationMode == SimulationMode.KINEMATIC && effectiveProgress in 0.28f..0.48f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // B. Visual Synthesizer: Interactive Procedural Video (SIMS Articulated Mesh)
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
                                text = "AUTOVISUAL SYNTHESIZER · SIMS MESH VIDEO",
                                style = MaterialTheme.typography.labelSmall,
                                color = simsColors.physicsCyan
                            )
                            Text(
                                text = "${uiState.plannedShot.shotId} · ${uiState.activeActionType.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        MonoTagBadge(uiState.activeFsmState.code, simsColors.validEmerald)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        val backdrop = uiState.customBackdropBitmap
                        if (backdrop != null) {
                            Image(
                                bitmap = backdrop.asImageBitmap(),
                                contentDescription = "Custom RPG stage backdrop",
                                contentScale = ContentScale.Crop,
                                alpha = 0.35f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        val gridColor = when (uiState.lightingMood) {
                            VideoLightingMood.CANDLELIT_MANOR -> simsColors.styleAmber.copy(alpha = 0.35f)
                            VideoLightingMood.MOONLIT_NIGHT -> simsColors.ragViolet.copy(alpha = 0.35f)
                            VideoLightingMood.CYAN_LAB -> simsColors.physicsCyan.copy(alpha = 0.42f)
                            VideoLightingMood.AMBER_PLOTTER -> simsColors.validEmerald.copy(alpha = 0.42f)
                        }
                        val accentColor = when (uiState.lightingMood) {
                            VideoLightingMood.CANDLELIT_MANOR -> simsColors.styleAmber
                            VideoLightingMood.MOONLIT_NIGHT -> simsColors.ragViolet
                            VideoLightingMood.CYAN_LAB -> simsColors.physicsCyan
                            VideoLightingMood.AMBER_PLOTTER -> simsColors.validEmerald
                        }
                        val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
                        val bodyColor = MaterialTheme.colorScheme.onSurface

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val zoom = uiState.cameraPreset.zoom
                            val panX = uiState.cameraPreset.panX * size.width
                            scale(zoom, zoom, pivot = Offset(size.width / 2f, size.height * 0.58f)) {
                                translate(left = panX) {
                                    drawManorStage(
                                        gridColor = gridColor,
                                        furnitureFill = surfaceColor,
                                        furnitureStroke = accentColor.copy(alpha = 0.65f),
                                        isClipping = isClipping,
                                        coral = simsColors.kinematicCoral,
                                        progress = effectiveProgress,
                                        lightingMood = uiState.lightingMood,
                                        accentColor = accentColor
                                    )
                                    drawRpgTrajectory(
                                        mode = uiState.simulationMode,
                                        actionType = uiState.activeActionType,
                                        accent = accentColor,
                                        coral = simsColors.kinematicCoral
                                    )
                                    drawMeshCharacter(
                                        pos = Offset(size.width * 0.64f, size.height * 0.64f),
                                        walkPhase = effectiveProgress * 4f,
                                        leanRad = 0.04f,
                                        armAmp = 0.3f,
                                        bounceAmp = 1.5f,
                                        sitBlend = 0f,
                                        floatOffset = 0f,
                                        auraColor = simsColors.ragViolet,
                                        bodyColor = bodyColor,
                                        ringColor = simsColors.validEmerald,
                                        isKinematic = false
                                    )
                                    drawHeroRpgMesh(
                                        progress = effectiveProgress,
                                        mode = uiState.simulationMode,
                                        style = uiState.simulationStyle,
                                        actionType = uiState.activeActionType,
                                        isClipping = isClipping,
                                        cyan = accentColor,
                                        coral = simsColors.kinematicCoral,
                                        emerald = simsColors.validEmerald,
                                        amber = simsColors.styleAmber,
                                        bodyColor = bodyColor
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "${uiState.simulationMode.label} · ${uiState.simulationStyle.label} · ${uiState.plannedShot.continuityLocks.size} Bible Locks",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isClipping) simsColors.kinematicCoral else simsColors.validEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier.testTag("video_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isVideoPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (uiState.isVideoPlaying) "Pause procedural video" else "Play procedural video"
                            )
                        }
                        Slider(
                            value = uiState.videoProgress,
                            onValueChange = onProgressChange,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("video_progress_slider")
                        )
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.testTag("video_reset_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset procedural video")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RpgActionType.entries.forEach { action ->
                            FilterChip(
                                selected = uiState.activeActionType == action,
                                onClick = { onSelectActionType(action) },
                                label = { Text(action.label, style = MaterialTheme.typography.labelLarge) },
                                modifier = Modifier.testTag("video_action_${action.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // A. Procedural Visual Planner (Structured Shot Spec + Continuity Constraints)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, simsColors.ragViolet.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        eyebrow = "A. Procedural Visual Planner",
                        title = "Structured Shot Spec (${uiState.plannedShot.shotId})",
                        accentColor = simsColors.ragViolet
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = uiState.plannedShot.compiledPromptSpec,
                            style = MaterialTheme.typography.labelSmall,
                            color = simsColors.physicsCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onVerifyShotContinuity,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_shot_continuity_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify Grammar-to-Shot Continuity")
                    }

                    val report = uiState.continuityReport
                    if (report != null) {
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
                                MonoTagBadge("CONTINUITY VERIFIED · ${report.lockCount} LOCKS", simsColors.validEmerald)
                                Text(report.simsFsmSummary, style = MaterialTheme.typography.titleSmall)
                                Text(report.storyAlignment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Persistent Visual Bible (Character Identity & World Continuity)
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeading(
                        eyebrow = "Cross-Media Continuity",
                        title = "Persistent Visual Bible",
                        accentColor = simsColors.kinematicCoral
                    )
                    uiState.visualBible.forEach { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (entry.continuityLocked) simsColors.validEmerald.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleBibleLock(entry.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(entry.entityName, style = MaterialTheme.typography.titleSmall)
                                        MonoTagBadge(entry.roleTag, simsColors.physicsCyan)
                                    }
                                    Text(
                                        text = "Traits: ${entry.persistentTraits}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Outfit/Look: ${entry.outfitRule}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleBibleLock(entry.id) }) {
                                    Icon(
                                        imageVector = if (entry.continuityLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                        contentDescription = if (entry.continuityLocked) "Unlock trait" else "Lock trait",
                                        tint = if (entry.continuityLocked) simsColors.validEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Camera, Lighting, Mesh Mode & Style Controls
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        eyebrow = "SIMS Mesh & Stage Direction",
                        title = "Physics Mode, Style & Camera",
                        accentColor = simsColors.styleAmber
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SimulationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.simulationMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MotionStyle.entries.forEach { style ->
                            FilterChip(
                                selected = uiState.simulationStyle == style,
                                onClick = { onSelectStyle(style) },
                                label = { Text(style.label, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RpgCameraPreset.entries.forEach { cam ->
                            FilterChip(
                                selected = uiState.cameraPreset == cam,
                                onClick = { onSelectCamera(cam) },
                                label = { Text(cam.label, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                        VideoLightingMood.entries.forEach { mood ->
                            FilterChip(
                                selected = uiState.lightingMood == mood,
                                onClick = { onSelectLighting(mood) },
                                label = { Text(mood.label, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                    }
                }
            }
        }

        // B. Visual Synthesizer: Procedural Photo Generator & Photo Picker Backdrop
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, simsColors.validEmerald.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeading(
                        eyebrow = "B. Visual Synthesizer · Still Frames",
                        title = "Capture & Blend Scene Photos",
                        accentColor = simsColors.validEmerald
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoFilterStyle.entries.forEach { filter ->
                            FilterChip(
                                selected = uiState.photoFilter == filter,
                                onClick = { onSelectFilter(filter) },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
                                modifier = Modifier.testTag("photo_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCapturePhoto,
                            enabled = !uiState.isRenderingPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("capture_procedural_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isRenderingPhoto) "Rendering..." else "Capture Photo")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_backdrop_photo_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Backdrop")
                        }
                    }

                    if (uiState.hasCustomBackdrop) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoTagBadge("Custom Backdrop Active", simsColors.ragViolet)
                            IconButton(onClick = onClearBackdrop) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear custom backdrop")
                            }
                        }
                    }
                }
            }
        }

        // Captured Procedural Photo Reel & Cloud Shot Log
        item {
            SectionHeading(
                eyebrow = "Generated RPG Frames · ${uiState.cloudShots.size} Synced Specs",
                title = "Photo Reel (${uiState.capturedPhotos.size})",
                accentColor = simsColors.physicsCyan
            )
        }

        if (uiState.capturedPhotos.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Tap 'Capture Photo' to procedurally render a framed 960x640 RPG scene snapshot grounded in the Visual Bible and SIMS character pose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.capturedPhotos, key = { it.id }) { photo ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onPreviewPhoto(photo) }
                        ) {
                            Column {
                                Image(
                                    bitmap = photo.bitmap.asImageBitmap(),
                                    contentDescription = photo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                )
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(photo.title, style = MaterialTheme.typography.titleSmall)
                                    Text(photo.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    val preview = uiState.previewPhoto
    if (preview != null) {
        Dialog(onDismissRequest = { onPreviewPhoto(null) }) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        Text(preview.title, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onPreviewPhoto(null) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close photo preview")
                        }
                    }
                    Image(
                        bitmap = preview.bitmap.asImageBitmap(),
                        contentDescription = preview.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Text(preview.tripleTag, style = MaterialTheme.typography.labelSmall, color = simsColors.physicsCyan)
                    Button(
                        onClick = { ProceduralPhotoRenderer.sharePhoto(context, preview.bitmap, preview.title) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Procedural Photo")
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawManorStage(
    gridColor: Color,
    furnitureFill: Color,
    furnitureStroke: Color,
    isClipping: Boolean,
    coral: Color,
    progress: Float,
    lightingMood: VideoLightingMood,
    accentColor: Color
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.34f
    drawLine(gridColor, Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 1.5f)
    for (i in 1..6) {
        val t = i / 6f
        val y = horizonY + (h - horizonY) * (t * t * 0.35f + t * 0.65f)
        drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
    }
    for (i in 0..8) {
        val topX = w * (0.1f + 0.8f * (i / 8f))
        val bottomX = w * (-0.15f + 1.3f * (i / 8f))
        drawLine(gridColor.copy(alpha = 0.45f), Offset(topX, horizonY), Offset(bottomX, h), strokeWidth = 1f)
    }

    for (i in 0..11) {
        val px = w * (((i * 0.13f + progress * 0.25f) % 1f))
        val py = h * (0.15f + ((i * 0.19f + sin(progress * 6f + i) * 0.04f) % 0.65f))
        drawCircle(
            color = accentColor.copy(alpha = if (lightingMood == VideoLightingMood.CANDLELIT_MANOR) 0.45f else 0.28f),
            radius = if (i % 3 == 0) 3.5f else 2f,
            center = Offset(px, py)
        )
    }

    val tableRect = Offset(w * 0.37f, h * 0.57f)
    val tableSize = Size(w * 0.17f, h * 0.14f)
    drawRoundRect(
        color = if (isClipping) coral.copy(alpha = 0.25f) else furnitureFill,
        topLeft = tableRect,
        size = tableSize,
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = if (isClipping) coral else furnitureStroke,
        topLeft = tableRect,
        size = tableSize,
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = if (isClipping) 3.5f else 2f)
    )

    val sofaX = w * 0.72f
    val sofaY = h * 0.48f
    val sofaW = w * 0.20f
    val sofaH = h * 0.24f
    drawRoundRect(furnitureFill, Offset(sofaX, sofaY + sofaH * 0.42f), Size(sofaW, sofaH * 0.42f), CornerRadius(10f, 10f))
    drawRoundRect(furnitureStroke, Offset(sofaX, sofaY + sofaH * 0.42f), Size(sofaW, sofaH * 0.42f), CornerRadius(10f, 10f), style = Stroke(2f))
    drawRoundRect(furnitureFill, Offset(sofaX + sofaW * 0.1f, sofaY), Size(sofaW * 0.85f, sofaH * 0.48f), CornerRadius(12f, 12f))
    drawRoundRect(furnitureStroke, Offset(sofaX + sofaW * 0.1f, sofaY), Size(sofaW * 0.85f, sofaH * 0.48f), CornerRadius(12f, 12f), style = Stroke(2f))
}

private fun DrawScope.drawRpgTrajectory(
    mode: SimulationMode,
    actionType: RpgActionType,
    accent: Color,
    coral: Color
) {
    val w = size.width
    val h = size.height
    val start = Offset(w * 0.14f, h * 0.78f)
    val end = when (actionType) {
        RpgActionType.INSPECT_RELIC -> Offset(w * 0.46f, h * 0.54f)
        RpgActionType.CONVERSE_NPC -> Offset(w * 0.58f, h * 0.66f)
        RpgActionType.SIT_REFLECT -> Offset(w * 0.78f, h * 0.69f)
        RpgActionType.PATROL_ROOM -> Offset(w * 0.72f, h * 0.78f)
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
    val path = Path().apply {
        moveTo(start.x, start.y)
        if (mode == SimulationMode.KINEMATIC) {
            lineTo(end.x, end.y)
        } else {
            cubicTo(w * 0.25f, h * 0.46f, w * 0.52f, h * 0.44f, end.x, end.y)
        }
    }
    drawPath(
        path = path,
        color = if (mode == SimulationMode.KINEMATIC) coral.copy(alpha = 0.7f) else accent.copy(alpha = 0.75f),
        style = Stroke(width = 3f, pathEffect = dash, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawHeroRpgMesh(
    progress: Float,
    mode: SimulationMode,
    style: MotionStyle,
    actionType: RpgActionType,
    isClipping: Boolean,
    cyan: Color,
    coral: Color,
    emerald: Color,
    amber: Color,
    bodyColor: Color
) {
    val w = size.width
    val h = size.height
    val walkT = (progress / 0.75f).coerceIn(0f, 1f)
    val sitBlend = if (actionType == RpgActionType.SIT_REFLECT) ((progress - 0.75f) / 0.15f).coerceIn(0f, 1f) else 0f

    val start = Offset(w * 0.14f, h * 0.78f)
    val end = when (actionType) {
        RpgActionType.INSPECT_RELIC -> Offset(w * 0.46f, h * 0.54f)
        RpgActionType.CONVERSE_NPC -> Offset(w * 0.58f, h * 0.66f)
        RpgActionType.SIT_REFLECT -> Offset(w * 0.78f, h * 0.69f)
        RpgActionType.PATROL_ROOM -> Offset(w * 0.72f, h * 0.78f)
    }

    val pos = if (mode == SimulationMode.KINEMATIC) {
        Offset(start.x + (end.x - start.x) * walkT, start.y + (end.y - start.y) * walkT)
    } else {
        val u = 1f - walkT
        val p1 = Offset(w * 0.25f, h * 0.46f)
        val p2 = Offset(w * 0.52f, h * 0.44f)
        Offset(
            x = u * u * u * start.x + 3 * u * u * walkT * p1.x + 3 * u * walkT * walkT * p2.x + walkT * walkT * walkT * end.x,
            y = u * u * u * start.y + 3 * u * u * walkT * p1.y + 3 * u * walkT * walkT * p2.y + walkT * walkT * walkT * end.y
        )
    }

    val cadence = if (mode == SimulationMode.PRIOR_PHYSICS) 1.0f else style.cadenceMultiplier
    val leanRad = if (mode == SimulationMode.PRIOR_PHYSICS) 0.04f else (style.torsoLeanDeg * PI.toFloat() / 180f)
    val armAmp = if (mode == SimulationMode.PRIOR_PHYSICS) 0.6f else style.armSwingAmp
    val bounceAmp = if (mode == SimulationMode.PRIOR_PHYSICS) 2f else 5f * style.verticalBounce
    val isWalking = walkT < 1f && !(mode == SimulationMode.PRIOR_PHYSICS && progress >= 0.47f)
    val phase = if (isWalking) progress * 18f * cadence else 0f
    val floatOffset = if (mode == SimulationMode.KINEMATIC) -14f else 0f

    val aura = when {
        isClipping || mode == SimulationMode.KINEMATIC -> coral
        mode == SimulationMode.PRIOR_PHYSICS -> amber
        else -> cyan
    }

    drawMeshCharacter(
        pos = pos,
        walkPhase = phase,
        leanRad = leanRad,
        armAmp = armAmp,
        bounceAmp = bounceAmp,
        sitBlend = sitBlend,
        floatOffset = floatOffset,
        auraColor = aura,
        bodyColor = bodyColor,
        ringColor = if (mode == SimulationMode.PRIOR_PHYSICS) amber else emerald,
        isKinematic = mode == SimulationMode.KINEMATIC
    )
}

private fun DrawScope.drawMeshCharacter(
    pos: Offset,
    walkPhase: Float,
    leanRad: Float,
    armAmp: Float,
    bounceAmp: Float,
    sitBlend: Float,
    floatOffset: Float,
    auraColor: Color,
    bodyColor: Color,
    ringColor: Color,
    isKinematic: Boolean
) {
    val strideSin = sin(walkPhase)
    val bob = abs(sin(walkPhase)) * bounceAmp
    val groundY = pos.y
    val footY = groundY + floatOffset - (sitBlend * 12f)

    if (isKinematic) {
        drawLine(auraColor.copy(alpha = 0.6f), Offset(pos.x - 24f, groundY), Offset(pos.x + 6f, groundY), 4f, StrokeCap.Round)
        drawOval(auraColor.copy(alpha = 0.8f), Offset(pos.x - 18f, groundY - 5f), Size(36f, 10f), style = Stroke(2f))
    } else {
        drawOval(ringColor.copy(alpha = 0.85f), Offset(pos.x - 20f, groundY - 6f), Size(40f, 12f), style = Stroke(2.5f))
    }

    val pelvisY = footY - (54f - sitBlend * 22f) - bob
    val pelvis = Offset(pos.x, pelvisY)
    val shoulder = Offset(pelvis.x + sin(leanRad) * 42f * (1f - sitBlend * 0.4f), pelvis.y - cos(leanRad) * 42f)
    val head = Offset(shoulder.x + sin(leanRad) * 14f, shoulder.y - 19f)

    val footL = Offset(pos.x - 9f + strideSin * 16f * (1f - sitBlend), footY)
    val footR = Offset(pos.x + 9f - strideSin * 16f * (1f - sitBlend), footY)
    val kneeL = Offset((pelvis.x + footL.x) / 2f + 9f * sitBlend + strideSin * 5f, (pelvis.y + footL.y) / 2f - 4f)
    val kneeR = Offset((pelvis.x + footR.x) / 2f + 9f * sitBlend - strideSin * 5f, (pelvis.y + footR.y) / 2f - 4f)

    drawLine(auraColor.copy(alpha = 0.9f), pelvis, kneeL, 6.5f, StrokeCap.Round)
    drawLine(auraColor.copy(alpha = 0.9f), kneeL, footL, 6.5f, StrokeCap.Round)
    drawLine(bodyColor.copy(alpha = 0.85f), pelvis, kneeR, 6.5f, StrokeCap.Round)
    drawLine(bodyColor.copy(alpha = 0.85f), kneeR, footR, 6.5f, StrokeCap.Round)
    drawLine(auraColor, pelvis, shoulder, 9.5f, StrokeCap.Round)

    val handL = Offset(shoulder.x - 8f - strideSin * 14f * armAmp + sitBlend * 10f, shoulder.y + 28f - sitBlend * 5f)
    val handR = Offset(shoulder.x + 8f + strideSin * 14f * armAmp + sitBlend * 10f, shoulder.y + 28f - sitBlend * 5f)
    drawLine(bodyColor.copy(alpha = 0.9f), shoulder, handL, 5.5f, StrokeCap.Round)
    drawLine(auraColor.copy(alpha = 0.9f), shoulder, handR, 5.5f, StrokeCap.Round)

    drawCircle(auraColor, 11.5f, head)
    drawCircle(bodyColor, 11.5f, head, style = Stroke(2.2f))
}
