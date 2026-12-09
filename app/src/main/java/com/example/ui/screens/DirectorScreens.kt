package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.DecisionType
import com.example.domain.model.VideoProject
import com.example.ui.components.ConfidencePill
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
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

// Screen 7: AI Analysis Report Screen
@Composable
fun AnalysisReportScreen(
    project: VideoProject?,
    onOpenEditingPlan: () -> Unit,
    onBack: () -> Unit
) {
    val report = project?.analysisReport

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "AI Analysis Report",
                subtitle = project?.title ?: "Diagnostics",
                onBack = onBack
            )
        }
    ) { padding ->
        if (report == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No analysis report available yet.", color = TextSecondary)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ScoreCard("Hook", "${(report.hookScore * 100).toInt()}%", ElectricCyan, Modifier.weight(1f))
                    ScoreCard("Video", "${(report.overallVideoQuality * 100).toInt()}%", KeepEmerald, Modifier.weight(1f))
                    ScoreCard("Audio", "${(report.overallAudioQuality * 100).toInt()}%", DirectorAmber, Modifier.weight(1f))
                    ScoreCard("Trimmed", "-${report.estimatedTimeSavedMs / 1000}s", CutCrimson, Modifier.weight(1f))
                }
            }

            item {
                StudioCard(accentColor = ElectricCyan.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = DirectorAmber)
                            Spacer(Modifier.width(8.dp))
                            Text(report.detectedTopic, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(report.storyStructureSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text("Hook: ${report.hookSummary}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    }
                }
            }

            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Voice Activity & Pause Waveform", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        WaveformCanvas(
                            peaks = report.waveformPeaks,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    }
                }
            }

            item {
                Text("Detected Scenes (${report.scenes.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(report.scenes.size) { idx ->
                        val scene = report.scenes[idx]
                        StudioCard(modifier = Modifier.width(172.dp)) {
                            Column {
                                if (!scene.thumbnailPath.isNullOrBlank() && File(scene.thumbnailPath).exists()) {
                                    AsyncImage(
                                        model = File(scene.thumbnailPath),
                                        contentDescription = scene.role,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(86.dp)
                                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                    )
                                }
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Scene ${scene.index}: ${scene.role}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, maxLines = 1)
                                    Text("${formatTimecode(scene.startMs)}–${formatTimecode(scene.endMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Explainable Findings (${report.issues.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }

            items(report.issues.size) { idx ->
                val issue = report.issues[idx]
                val badgeColor = when (issue.recommendedAction) {
                    "CUT" -> CutCrimson
                    "PRESERVE" -> KeepEmerald
                    else -> DirectorAmber
                }
                StudioCard(accentColor = badgeColor.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${issue.type} • ${formatTimecode(issue.startMs)}", style = MaterialTheme.typography.labelLarge, color = badgeColor)
                            ConfidencePill(issue.confidence, isSafeFallback = issue.recommendedAction == "PRESERVE")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(issue.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenEditingPlan,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("report_view_editing_plan")
                ) {
                    Text("Inspect AI Director Editing Plan", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun ScoreCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    StudioCard(modifier = modifier, accentColor = color.copy(alpha = 0.35f)) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

// Screen 8: Editing Plan Screen
@Composable
fun EditingPlanScreen(
    project: VideoProject?,
    onToggleDecision: (String) -> Unit,
    onApplyPlan: () -> Unit,
    onBack: () -> Unit
) {
    val decisions = project?.decisions.orEmpty()

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "AI Editing Plan",
                subtitle = "${decisions.count { it.isEnabled }} active • 100% reversible",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(decisions.size) { idx ->
                    val d = decisions[idx]
                    val accent = when (d.type) {
                        DecisionType.CUT -> CutCrimson
                        DecisionType.KEEP -> KeepEmerald
                        DecisionType.GRAPHIC -> GraphicViolet
                        DecisionType.ZOOM, DecisionType.COLOR -> DirectorAmber
                        else -> ElectricCyan
                    }
                    StudioCard(
                        accentColor = if (d.isEnabled) accent.copy(alpha = 0.45f) else StudioBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plan_decision_${d.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        color = accent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            d.type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    ConfidencePill(d.confidence, d.isConservativeFallback)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(d.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${formatTimecode(d.startMs)} → ${formatTimecode(d.endMs)} • ${d.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = d.isEnabled,
                                onCheckedChange = { onToggleDecision(d.id) },
                                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = StudioObsidian),
                                modifier = Modifier.testTag("plan_toggle_${d.id}")
                            )
                        }
                    }
                }
            }

            Surface(color = StudioSurfaceElevated, border = BorderStroke(1.dp, StudioBorder)) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = onApplyPlan,
                        colors = ButtonDefaults.buttonColors(containerColor = KeepEmerald, contentColor = StudioObsidian),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("editing_plan_apply_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Auto-Edit & Build Timeline", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

// Screen 9: Automatic Editing Progress Screen
@Composable
fun AutoEditProgressScreen(
    progress: Float,
    stepLabel: String,
    onRunAutoEdit: () -> Unit
) {
    LaunchedEffect(Unit) {
        onRunAutoEdit()
    }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioCard(accentColor = ElectricCyan.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.MovieFilter, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("Assembling AI Studio Edit", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(stepLabel, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    Spacer(Modifier.height(18.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = ElectricCyan,
                        trackColor = StudioSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                }
            }
        }
    }
}
