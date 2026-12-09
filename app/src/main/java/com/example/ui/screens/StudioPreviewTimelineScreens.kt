package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.example.domain.model.DecisionType
import com.example.domain.model.VideoProject
import com.example.engine.director.AiDirectorEngine
import com.example.ui.components.RealVideoPlayerCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioTopBar
import com.example.ui.components.WaveformCanvas
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CutCrimson
import com.example.ui.theme.DirectorAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphicViolet
import com.example.ui.theme.KeepEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

// Screen 10: Video Preview Screen
@UnstableApi
@Composable
fun VideoPreviewScreen(
    project: VideoProject?,
    onOpenTimeline: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenMotionGraphics: () -> Unit,
    onOpenAudioMusic: () -> Unit,
    onOpenColorGrading: () -> Unit,
    onOpenExportSettings: () -> Unit,
    onBack: () -> Unit
) {
    var skipActiveCuts by remember { mutableStateOf(true) }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = project?.title ?: "Studio Preview",
                subtitle = "Media3 Real-Time Preview",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = onOpenExportSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("preview_export_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    ) { padding ->
        if (project == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No active project", color = TextSecondary)
            }
            return@Scaffold
        }

        val keptRanges = AiDirectorEngine.buildKeptRanges(project.totalRawDurationMs, project.decisions)
        val finalDurMs = keptRanges.sumOf { it.last - it.first }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                RealVideoPlayerCard(
                    videoUriString = project.clips.firstOrNull()?.uriString,
                    totalDurationMs = project.totalRawDurationMs,
                    decisions = project.decisions,
                    subtitles = project.subtitles,
                    subtitleStyle = project.subtitleStyle,
                    graphics = project.graphics,
                    colorGrade = project.colorGrade,
                    skipActiveCuts = skipActiveCuts,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preview AI Auto-Cuts Live", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Edited runtime: ${formatTimecode(finalDurMs)} (Raw ${formatTimecode(project.totalRawDurationMs)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                        Switch(
                            checked = skipActiveCuts,
                            onCheckedChange = { skipActiveCuts = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan, checkedThumbColor = StudioObsidian)
                        )
                    }
                }
            }

            item {
                Text("Studio Panels", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioToolChip("Timeline", Icons.Default.ViewTimeline, ElectricCyan, "tool_timeline", onOpenTimeline, Modifier.weight(1f))
                        StudioToolChip("Subtitles", Icons.Default.Subtitles, KeepEmerald, "tool_subtitles", onOpenSubtitles, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioToolChip("Motion GFX", Icons.Default.Layers, GraphicViolet, "tool_graphics", onOpenMotionGraphics, Modifier.weight(1f))
                        StudioToolChip("Audio & SFX", Icons.Default.Audiotrack, DirectorAmber, "tool_audio", onOpenAudioMusic, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StudioToolChip("Colour Grade", Icons.Default.ColorLens, Color(0xFFFF7043), "tool_color", onOpenColorGrading, Modifier.weight(1f))
                        StudioToolChip("4K Export", Icons.Default.FileDownload, ElectricCyan, "tool_export", onOpenExportSettings, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToolChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StudioCard(
        accentColor = accent.copy(alpha = 0.35f),
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// Screen 11: Multi-Track Timeline Screen
@UnstableApi
@Composable
fun TimelineEditorScreen(
    project: VideoProject?,
    onToggleDecision: (String) -> Unit,
    onAddManualCut: (Long) -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenMotionGraphics: () -> Unit,
    onOpenAudioMusic: () -> Unit,
    onOpenColorGrading: () -> Unit,
    onOpenExportSettings: () -> Unit,
    onBack: () -> Unit
) {
    var playheadMs by remember { mutableLongStateOf(0L) }
    var externalSeekMs by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Multi-Track Timeline",
                subtitle = project?.title ?: "Timeline",
                onBack = onBack,
                trailing = {
                    Button(
                        onClick = onOpenExportSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("Export", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    ) { padding ->
        if (project == null) return@Scaffold
        val totalMs = project.totalRawDurationMs.coerceAtLeast(1000L)
        val cuts = project.decisions.filter { it.type == DecisionType.CUT }
        val cutFractions = cuts.filter { it.isEnabled }.map {
            (it.startMs.toFloat() / totalMs)..(it.endMs.toFloat() / totalMs)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                RealVideoPlayerCard(
                    videoUriString = project.clips.firstOrNull()?.uriString,
                    totalDurationMs = totalMs,
                    decisions = project.decisions,
                    subtitles = project.subtitles,
                    subtitleStyle = project.subtitleStyle,
                    graphics = project.graphics,
                    colorGrade = project.colorGrade,
                    skipActiveCuts = true,
                    externalSeekMs = externalSeekMs,
                    onPositionChanged = { playheadMs = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Action strip: Split/Cut + quick track jump
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onAddManualCut(playheadMs) },
                        border = BorderStroke(1.dp, CutCrimson.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("timeline_add_cut_button")
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = CutCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cut 1s Here", color = CutCrimson)
                    }
                    OutlinedButton(
                        onClick = onOpenSubtitles,
                        border = BorderStroke(1.dp, KeepEmerald.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Subtitles", color = KeepEmerald)
                    }
                    OutlinedButton(
                        onClick = onOpenMotionGraphics,
                        border = BorderStroke(1.dp, GraphicViolet.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("GFX", color = GraphicViolet)
                    }
                }
            }

            // Track 1: Video Frames Strip
            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("V1 • VIDEO & SCENES", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Spacer(Modifier.height(6.dp))
                        val scenes = project.analysisReport?.scenes.orEmpty()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(scenes.size) { idx ->
                                val s = scenes[idx]
                                Box(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioSurfaceElevated)
                                        .clickable { externalSeekMs = s.startMs }
                                ) {
                                    if (!s.thumbnailPath.isNullOrBlank() && File(s.thumbnailPath).exists()) {
                                        AsyncImage(
                                            model = File(s.thumbnailPath),
                                            contentDescription = "Scene ${s.index}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        text = formatTimecode(s.startMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .background(StudioObsidian.copy(alpha = 0.7f))
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Track 2: Subtitles & Graphics Strips
            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("T1 • SUBTITLES (${project.subtitles.count { it.isEnabled }})", style = MaterialTheme.typography.labelSmall, color = KeepEmerald)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(project.subtitles.size) { idx ->
                                val cue = project.subtitles[idx]
                                Surface(
                                    onClick = { externalSeekMs = cue.startMs },
                                    color = KeepEmerald.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, KeepEmerald.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        cue.text.take(22),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Text("G1 • MOTION GRAPHICS (${project.graphics.count { it.isEnabled }})", style = MaterialTheme.typography.labelSmall, color = GraphicViolet)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(project.graphics.size) { idx ->
                                val g = project.graphics[idx]
                                Surface(
                                    onClick = { externalSeekMs = g.startMs },
                                    color = GraphicViolet.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, GraphicViolet.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        g.titleText.take(20),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Track 3: Audio Waveform + Music/SFX
            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("A1 • VOICE + ${project.audioMix.selectedMusicName.take(22)}", style = MaterialTheme.typography.labelSmall, color = DirectorAmber)
                            Text("Edit Mix", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.clickable { onOpenAudioMusic() })
                        }
                        Spacer(Modifier.height(6.dp))
                        WaveformCanvas(
                            peaks = project.analysisReport?.waveformPeaks.orEmpty(),
                            playheadFraction = (playheadMs.toFloat() / totalMs).coerceIn(0f, 1f),
                            cutRangesFraction = cutFractions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        )
                    }
                }
            }

            // Reversible Cut Chips
            item {
                Text("Reversible Cuts (${cuts.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(cuts.size) { idx ->
                val c = cuts[idx]
                StudioCard(
                    accentColor = if (c.isEnabled) CutCrimson.copy(alpha = 0.45f) else StudioBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${if (c.isEnabled) "CUT" else "RESTORED"} • ${formatTimecode(c.startMs)} → ${formatTimecode(c.endMs)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (c.isEnabled) CutCrimson else KeepEmerald
                            )
                            Text(c.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        OutlinedButton(
                            onClick = { onToggleDecision(c.id) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (c.isEnabled) "Restore" else "Re-Cut")
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenAudioMusic, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Audio Studio")
                    }
                    OutlinedButton(onClick = onOpenColorGrading, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Colour Grade")
                    }
                }
            }
        }
    }
}
