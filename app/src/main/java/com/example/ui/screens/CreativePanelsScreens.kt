package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AudioMixConfig
import com.example.domain.model.ColorGradeConfig
import com.example.domain.model.ColorLutPreset
import com.example.domain.model.GraphicTemplateType
import com.example.domain.model.MotionGraphicOverlay
import com.example.domain.model.SfxType
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleFontChoice
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.VideoProject
import com.example.engine.audio.StudioAudioAsset
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioTopBar
import com.example.ui.components.formatTimecode
import com.example.ui.theme.DirectorAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphicViolet
import com.example.ui.theme.KeepEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.UUID

// Screen 12: Subtitle Editor Screen
@Composable
fun SubtitleEditorScreen(
    project: VideoProject?,
    onUpdateCue: (SubtitleCue) -> Unit,
    onUpdateStyle: (SubtitleStyleConfig) -> Unit,
    onBack: () -> Unit
) {
    val style = project?.subtitleStyle ?: SubtitleStyleConfig()
    val cues = project?.subtitles.orEmpty()

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Voice & Subtitle Studio",
                subtitle = "Hindi, English & Hinglish Karaoke",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StudioCard(accentColor = ElectricCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Typography & Styling", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleFontChoice.entries.size) { idx ->
                                val f = SubtitleFontChoice.entries[idx]
                                val sel = f == style.fontChoice
                                Surface(
                                    onClick = { onUpdateStyle(style.copy(fontChoice = f)) },
                                    color = if (sel) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioBorder),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(f.label, style = MaterialTheme.typography.labelLarge, color = if (sel) ElectricCyan else TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubtitleAnimation.entries.size) { idx ->
                                val anim = SubtitleAnimation.entries[idx]
                                val sel = anim == style.animation
                                Surface(
                                    onClick = { onUpdateStyle(style.copy(animation = anim)) },
                                    color = if (sel) KeepEmerald.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) KeepEmerald else StudioBorder),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(anim.label, style = MaterialTheme.typography.labelSmall, color = if (sel) KeepEmerald else TextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                                }
                            }
                        }

                        StudioSliderRow("Size (${style.fontSizeSp.toInt()}sp)", style.fontSizeSp, 14f..36f) {
                            onUpdateStyle(style.copy(fontSizeSp = it))
                        }
                        StudioSliderRow("Vertical Position", style.verticalPositionFraction, 0.12f..0.88f) {
                            onUpdateStyle(style.copy(verticalPositionFraction = it))
                        }
                        StudioSliderRow("Timing Offset (${style.timingOffsetMs}ms)", style.timingOffsetMs.toFloat(), -1000f..1000f) {
                            onUpdateStyle(style.copy(timingOffsetMs = it.toLong()))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Gradient Word Highlight", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = style.useGradientText, onCheckedChange = { onUpdateStyle(style.copy(useGradientText = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Speaker Labels (when detected)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = style.showSpeakerLabels, onCheckedChange = { onUpdateStyle(style.copy(showSpeakerLabels = it)) })
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Subtitle Cues (${cues.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedButton(
                        onClick = {
                            val start = cues.lastOrNull()?.endMs ?: 0L
                            onUpdateCue(
                                SubtitleCue(
                                    id = UUID.randomUUID().toString(),
                                    startMs = start,
                                    endMs = start + 2200L,
                                    text = "नया कैप्शन / New Caption"
                                )
                            )
                        },
                        modifier = Modifier.testTag("subtitle_add_cue")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Cue")
                    }
                }
            }

            items(cues.size) { idx ->
                val cue = cues[idx]
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${formatTimecode(cue.startMs)} → ${formatTimecode(cue.endMs)}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Switch(checked = cue.isEnabled, onCheckedChange = { onUpdateCue(cue.copy(isEnabled = it)) })
                        }
                        OutlinedTextField(
                            value = cue.text,
                            onValueChange = { onUpdateCue(cue.copy(text = it)) },
                            label = { Text("Caption Text (Hindi / English)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// Screen 13: Motion Graphics Editor Screen
@Composable
fun MotionGraphicsEditorScreen(
    project: VideoProject?,
    onAddOrUpdateGraphic: (MotionGraphicOverlay) -> Unit,
    onAddFromTemplate: (GraphicTemplateType, Long) -> Unit,
    onBack: () -> Unit
) {
    val graphics = project?.graphics.orEmpty()

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Motion Graphics Studio",
                subtitle = "Contextual Overlays & Templates",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Add Studio Template", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(GraphicTemplateType.entries.size) { idx ->
                        val tpl = GraphicTemplateType.entries[idx]
                        StudioCard(
                            accentColor = GraphicViolet.copy(alpha = 0.45f),
                            onClick = { onAddFromTemplate(tpl, 1000L) },
                            modifier = Modifier
                                .width(156.dp)
                                .testTag("graphic_tpl_${tpl.name}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(tpl.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = GraphicViolet)
                                Spacer(Modifier.height(4.dp))
                                Text(tpl.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text("+ Add to Timeline", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                        }
                    }
                }
            }

            item {
                Text("Active Project Graphics (${graphics.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }

            items(graphics.size) { idx ->
                val g = graphics[idx]
                StudioCard(accentColor = Color(g.accentColorHex).copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(g.template.label, style = MaterialTheme.typography.labelLarge, color = Color(g.accentColorHex))
                                Text("${formatTimecode(g.startMs)} → ${formatTimecode(g.endMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Switch(checked = g.isEnabled, onCheckedChange = { onAddOrUpdateGraphic(g.copy(isEnabled = it)) })
                        }
                        OutlinedTextField(
                            value = g.titleText,
                            onValueChange = { onAddOrUpdateGraphic(g.copy(titleText = it)) },
                            label = { Text("Headline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        StudioSliderRow("Scale (${"%.2f".format(g.scale)}x)", g.scale, 0.5f..1.6f) {
                            onAddOrUpdateGraphic(g.copy(scale = it))
                        }
                        StudioSliderRow("Opacity (${(g.opacity * 100).toInt()}%)", g.opacity, 0.2f..1.0f) {
                            onAddOrUpdateGraphic(g.copy(opacity = it))
                        }
                        StudioSliderRow("Anim Speed (${"%.1f".format(g.animationSpeed)}x)", g.animationSpeed, 0.5f..2.0f) {
                            onAddOrUpdateGraphic(g.copy(animationSpeed = it))
                        }
                    }
                }
            }
        }
    }
}

// Screen 14: Audio & Music Editor Screen
@Composable
fun AudioMusicEditorScreen(
    project: VideoProject?,
    audioAssets: List<StudioAudioAsset>,
    playingAssetId: String?,
    onTogglePreview: (StudioAudioAsset) -> Unit,
    onUpdateMix: (AudioMixConfig) -> Unit,
    onAddSfx: (SfxType, Long) -> Unit,
    onBack: () -> Unit
) {
    val mix = project?.audioMix ?: AudioMixConfig()
    val musicTracks = audioAssets.filter { it.category == "Music" }
    val sfxAssets = audioAssets.filter { it.category == "SFX" }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Audio & Sound Design",
                subtitle = "Voice-Priority Mixer & Ducking",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StudioCard(accentColor = ElectricCyan.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Original Voice Mastering", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Preserve Original Voice", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = mix.preserveOriginalVoice, onCheckedChange = { onUpdateMix(mix.copy(preserveOriginalVoice = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Anti-Clipping Limiter & Normalize", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = mix.antiClippingLimiter, onCheckedChange = { onUpdateMix(mix.copy(antiClippingLimiter = it)) })
                        }
                        StudioSliderRow("Voice Gain (+${"%.1f".format(mix.voiceGainDb)} dB)", mix.voiceGainDb, -6f..8f) {
                            onUpdateMix(mix.copy(voiceGainDb = it))
                        }
                        StudioSliderRow("Noise Reduction (${(mix.noiseReductionStrength * 100).toInt()}%)", mix.noiseReductionStrength, 0f..1f) {
                            onUpdateMix(mix.copy(noiseReductionStrength = it))
                        }
                        StudioSliderRow("Music Bed Volume (${(mix.musicVolume * 100).toInt()}%)", mix.musicVolume, 0f..0.6f) {
                            onUpdateMix(mix.copy(musicVolume = it))
                        }
                        StudioSliderRow("Voice Auto-Ducking (${(mix.autoDuckingStrength * 100).toInt()}%)", mix.autoDuckingStrength, 0f..0.95f) {
                            onUpdateMix(mix.copy(autoDuckingStrength = it))
                        }
                    }
                }
            }

            item {
                Text("Royalty-Free Music Bed", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(musicTracks.size) { idx ->
                val track = musicTracks[idx]
                val selected = mix.selectedMusicTrackId == track.id
                val playing = playingAssetId == track.id
                StudioCard(
                    accentColor = if (selected) DirectorAmber else StudioBorder,
                    onClick = { onUpdateMix(mix.copy(selectedMusicTrackId = track.id, selectedMusicName = track.title, selectedMusicPath = track.filePath)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onTogglePreview(track) }, modifier = Modifier.size(48.dp)) {
                            Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Audition track", tint = DirectorAmber)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, color = if (selected) DirectorAmber else TextPrimary)
                            Text(track.mood, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        if (selected) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = KeepEmerald)
                    }
                }
            }

            item {
                Text("Selective Sound Effects (${mix.sfxMarkers.size} placed)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SfxType.entries.size) { idx ->
                        val sfx = SfxType.entries[idx]
                        OutlinedButton(
                            onClick = {
                                onAddSfx(sfx, 1500L)
                                sfxAssets.firstOrNull { it.filePath.endsWith(sfx.fileName) }?.let(onTogglePreview)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("+ ${sfx.label}", color = ElectricCyan)
                        }
                    }
                }
            }
        }
    }
}

// Screen 15: Colour Grading Panel Screen
@Composable
fun ColorGradingScreen(
    project: VideoProject?,
    onUpdateGrade: (ColorGradeConfig) -> Unit,
    onBack: () -> Unit
) {
    val grade = project?.colorGrade ?: ColorGradeConfig()

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Colour & Enhancement",
                subtitle = "Media3 GL Shader Pipeline",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Visual tone swatch preview
                val previewTint = when {
                    grade.warmth > 0.1f -> Color(0xFFFFB74D).copy(alpha = 0.25f)
                    grade.warmth < -0.1f -> Color(0xFF4DD0E1).copy(alpha = 0.25f)
                    else -> ElectricCyan.copy(alpha = 0.12f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .background(previewTint, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text("Active Look: ${grade.preset.label}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Exp ${"%.2f".format(grade.exposure)} • Con ${"%.2f".format(grade.contrast)} • Sat ${"%.2f".format(grade.saturation)} • Sharp ${(grade.sharpness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }

            item {
                Text("Cinematic LUT Presets", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ColorLutPreset.entries.size) { idx ->
                        val p = ColorLutPreset.entries[idx]
                        val sel = p == grade.preset
                        Surface(
                            onClick = { onUpdateGrade(grade.copy(preset = p)) },
                            color = if (sel) DirectorAmber.copy(alpha = 0.18f) else StudioSurfaceElevated,
                            border = BorderStroke(1.dp, if (sel) DirectorAmber else StudioBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(p.label, style = MaterialTheme.typography.labelLarge, color = if (sel) DirectorAmber else TextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
            }

            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioSliderRow("Exposure (${"%.2f".format(grade.exposure)})", grade.exposure, -0.5f..0.5f) {
                            onUpdateGrade(grade.copy(exposure = it))
                        }
                        StudioSliderRow("Contrast (${"%.2f".format(grade.contrast)})", grade.contrast, -0.4f..0.5f) {
                            onUpdateGrade(grade.copy(contrast = it))
                        }
                        StudioSliderRow("Saturation (${"%.2f".format(grade.saturation)})", grade.saturation, -0.6f..0.6f) {
                            onUpdateGrade(grade.copy(saturation = it))
                        }
                        StudioSliderRow("White Balance Warmth (${"%.2f".format(grade.warmth)})", grade.warmth, -0.5f..0.5f) {
                            onUpdateGrade(grade.copy(warmth = it))
                        }
                        StudioSliderRow("Sharpness (${(grade.sharpness * 100).toInt()}%)", grade.sharpness, 0f..1f) {
                            onUpdateGrade(grade.copy(sharpness = it))
                        }
                        StudioSliderRow("Denoise (${(grade.denoise * 100).toInt()}%)", grade.denoise, 0f..1f) {
                            onUpdateGrade(grade.copy(denoise = it))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Digital Stabilization", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = grade.stabilizationEnabled, onCheckedChange = { onUpdateGrade(grade.copy(stabilizationEnabled = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Dynamic Hook Punch-In Zoom", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = grade.dynamicZoomEnabled, onCheckedChange = { onUpdateGrade(grade.copy(dynamicZoomEnabled = it)) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = StudioBorder
            )
        )
    }
}
