package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalysisStage
import com.example.domain.model.CutAggressiveness
import com.example.domain.model.ProjectStyle
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.VideoProject
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioTopBar
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CutCrimson
import com.example.ui.theme.DirectorAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.KeepEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

// Screen 4: New AI Project Screen
@Composable
fun NewProjectScreen(
    draftTitle: String,
    draftStyle: ProjectStyle,
    draftLanguage: SpeechLanguage,
    draftAggressiveness: CutAggressiveness,
    onUpdateDraft: (String, ProjectStyle, SpeechLanguage, CutAggressiveness) -> Unit,
    onProceedToImport: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "New AI Project",
                subtitle = "Step 1 of 4 • Director Brief",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { onUpdateDraft(it, draftStyle, draftLanguage, draftAggressiveness) },
                    label = { Text("Project Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = StudioBorder,
                        focusedLabelColor = ElectricCyan,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_title_input")
                )
            }

            item {
                Text("Content Style", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProjectStyle.entries.forEach { style ->
                        val selected = style == draftStyle
                        StudioCard(
                            accentColor = if (selected) ElectricCyan else StudioBorder,
                            onClick = { onUpdateDraft(draftTitle, style, draftLanguage, draftAggressiveness) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("style_option_${style.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.label, style = MaterialTheme.typography.titleMedium, color = if (selected) ElectricCyan else TextPrimary)
                                    Text(style.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Spoken Language & Subtitles", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SpeechLanguage.entries.forEach { lang ->
                        val selected = lang == draftLanguage
                        Surface(
                            onClick = { onUpdateDraft(draftTitle, draftStyle, lang, draftAggressiveness) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_${lang.name}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lang.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ElectricCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("AI Cutting Confidence Policy", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CutAggressiveness.entries.forEach { mode ->
                        val selected = mode == draftAggressiveness
                        StudioCard(
                            accentColor = if (selected) DirectorAmber else StudioBorder,
                            onClick = { onUpdateDraft(draftTitle, draftStyle, draftLanguage, mode) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(mode.label, style = MaterialTheme.typography.titleMedium, color = if (selected) DirectorAmber else TextPrimary)
                                    Text(
                                        "Min pause ${mode.minPauseMs}ms • Confidence ≥ ${(mode.minConfidence * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DirectorAmber)
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onProceedToImport,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("new_project_continue_import")
                ) {
                    Text("Continue to Video Import", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

// Screen 5: Video Import Screen
@Composable
fun VideoImportScreen(
    currentProject: VideoProject?,
    isGeneratingSample: Boolean,
    onImportUris: (List<android.net.Uri>) -> Unit,
    onGenerateSampleFootage: () -> Unit,
    onStartAnalysis: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportUris(uris)
        }
    }

    val safDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            onImportUris(uris)
        }
    }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Import Raw Video",
                subtitle = "Zero-Permission Photo Picker & SAF",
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
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = KeepEmerald)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Original raw files are never overwritten or uploaded. Long videos stream in low-RAM chunks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("import_photo_picker_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Pick Raw Video(s) from Gallery", style = MaterialTheme.typography.titleMedium)
                }
            }

            item {
                OutlinedButton(
                    onClick = { safDocumentPicker.launch(arrayOf("video/*")) },
                    border = BorderStroke(1.dp, StudioBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("import_saf_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(10.dp))
                    Text("Browse Long Video Files (SAF)", color = TextPrimary)
                }
            }

            item {
                OutlinedButton(
                    onClick = onGenerateSampleFootage,
                    enabled = !isGeneratingSample,
                    border = BorderStroke(1.dp, DirectorAmber.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("import_generate_demo_button")
                ) {
                    if (isGeneratingSample) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DirectorAmber)
                        Spacer(Modifier.width(10.dp))
                        Text("Encoding Local H.264/AAC Test Video...", color = DirectorAmber)
                    } else {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, tint = DirectorAmber)
                        Spacer(Modifier.width(10.dp))
                        Text("Create Local Test Footage (H.264 + AAC)", color = DirectorAmber)
                    }
                }
            }

            if (currentProject != null && currentProject.clips.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Imported Clips (${currentProject.clips.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                items(currentProject.clips.size) { idx ->
                    val clip = currentProject.clips[idx]
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(clip.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${clip.metadata.width}x${clip.metadata.height} • ${clip.metadata.fps.toInt()} FPS • ${formatTimecode(clip.metadata.durationMs)} • ${clip.metadata.videoCodec}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = onStartAnalysis,
                        colors = ButtonDefaults.buttonColors(containerColor = KeepEmerald, contentColor = StudioObsidian),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("import_start_ai_analysis")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Run Deep AI Video Analysis", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

// Screen 6: Media Analysis Screen
@Composable
fun MediaAnalysisScreen(
    stage: AnalysisStage,
    log: String,
    onBeginIfIdle: () -> Unit,
    onCancel: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (stage == AnalysisStage.IDLE) {
            onBeginIfIdle()
        }
    }

    val animatedProgress by animateFloatAsState(targetValue = stage.fraction, label = "analysisProgress")

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Deep AI Analysis",
                subtitle = "Chunked On-Device Pipeline",
                onBack = onCancel
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                StudioCard(accentColor = ElectricCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(10.dp))
                            Text(stage.label, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = ElectricCyan,
                            trackColor = StudioSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${(animatedProgress * 100).toInt()}% • $log",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                AnalysisStage.entries.filter { it != AnalysisStage.IDLE }.forEach { step ->
                    val done = stage.ordinal > step.ordinal || stage == AnalysisStage.COMPLETE
                    val active = stage == step && stage != AnalysisStage.COMPLETE
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        when {
                            done -> Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KeepEmerald, modifier = Modifier.size(20.dp))
                            active -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                            else -> Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (done || active) TextPrimary else TextMuted
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, CutCrimson.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("analysis_cancel_button")
            ) {
                Text("Pause & Cancel Analysis", color = CutCrimson)
            }
        }
    }
}
