package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.media3.common.util.UnstableApi
import com.example.data.local.AiModelEntity
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.StudioPreferences
import com.example.domain.model.DeviceCapabilities
import com.example.domain.model.ExportConfig
import com.example.domain.model.ExportResolution
import com.example.domain.model.GraphicTemplateType
import com.example.domain.model.SubtitleFontChoice
import com.example.domain.model.VideoCodecChoice
import com.example.domain.model.VideoProject
import com.example.engine.audio.StudioAudioAsset
import com.example.ui.components.RealVideoPlayerCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioTopBar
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

// Screen 16: Export Settings Screen
@Composable
fun ExportSettingsScreen(
    project: VideoProject?,
    capabilities: DeviceCapabilities?,
    thermalStatus: String,
    onUpdateExportConfig: (ExportConfig) -> Unit,
    onStartExport: () -> Unit,
    onBack: () -> Unit
) {
    val config = project?.exportConfig ?: ExportConfig()
    val srcHeight = project?.clips?.firstOrNull()?.metadata?.height ?: 1080
    val isUpscaling = config.resolution.height > srcHeight

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "4K Export & Enhancement",
                subtitle = "Media3 Hardware Encoder",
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
                Text("Output Resolution", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        val selected = res == config.resolution
                        val hwSupported = when (res) {
                            ExportResolution.UHD_4K -> capabilities?.supports4kEncode ?: false
                            ExportResolution.QHD_2K -> (capabilities?.maxSupportedHeight ?: 1080) >= 1440
                            else -> true
                        }
                        StudioCard(
                            accentColor = if (selected) ElectricCyan else StudioBorder,
                            onClick = { onUpdateExportConfig(config.copy(resolution = res, bitrateMbps = res.defaultBitrateMbps)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_res_${res.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${res.label} (${res.width}×${res.height})", style = MaterialTheme.typography.titleMedium, color = if (selected) ElectricCyan else TextPrimary)
                                    Text(
                                        if (hwSupported) "Hardware codec ready • ${res.defaultBitrateMbps} Mbps" else "High load on this GPU — may fallback to 1080p",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hwSupported) TextSecondary else DirectorAmber
                                    )
                                }
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ElectricCyan)
                            }
                        }
                    }
                }
            }

            if (isUpscaling) {
                item {
                    StudioCard(accentColor = DirectorAmber.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = DirectorAmber)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Honest Detail Notice: Source is ${srcHeight}p. Exporting to ${config.resolution.label} applies clean resolution scaling & edge sharpening — it does not fabricate true optical 4K sensor detail.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DirectorAmber
                            )
                        }
                    }
                }
            }

            item {
                Text("Video Codec", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    VideoCodecChoice.entries.forEach { codec ->
                        val sel = codec == config.codec
                        Surface(
                            onClick = { onUpdateExportConfig(config.copy(codec = codec)) },
                            color = if (sel) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                            border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(codec.label.substringBefore(" "), style = MaterialTheme.typography.labelLarge, color = if (sel) ElectricCyan else TextSecondary)
                            }
                        }
                    }
                }
            }

            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Bitrate: ${config.bitrateMbps} Mbps • FPS: ${config.fps} • Thermal: $thermalStatus", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Slider(
                            value = config.bitrateMbps.toFloat(),
                            onValueChange = { onUpdateExportConfig(config.copy(bitrateMbps = it.toInt())) },
                            valueRange = 4f..60f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Burn-in Subtitles", color = TextPrimary)
                            Switch(checked = config.burnInSubtitles, onCheckedChange = { onUpdateExportConfig(config.copy(burnInSubtitles = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Burn-in Motion Graphics", color = TextPrimary)
                            Switch(checked = config.burnInMotionGraphics, onCheckedChange = { onUpdateExportConfig(config.copy(burnInMotionGraphics = it)) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Hardware Acceleration", color = TextPrimary)
                            Switch(checked = config.hardwareAcceleration, onCheckedChange = { onUpdateExportConfig(config.copy(hardwareAcceleration = it)) })
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onStartExport,
                    colors = ButtonDefaults.buttonColors(containerColor = KeepEmerald, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("export_start_render_button")
                ) {
                    Text("Render & Export MP4", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

// Screen 17: Final Video Screen
@UnstableApi
@Composable
fun FinalVideoScreen(
    project: VideoProject?,
    isExporting: Boolean,
    exportProgress: Int,
    exportError: String?,
    lastSizeBytes: Long,
    lastDurationMs: Long,
    onSaveToGallery: () -> Unit,
    onBackHome: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val exportPath = project?.lastExportPath

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = if (isExporting) "Rendering MP4..." else "Final Studio Video",
                subtitle = project?.exportConfig?.resolution?.label ?: "MP4 Output",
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
            if (isExporting) {
                item {
                    StudioCard(accentColor = ElectricCyan.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Encoding with Media3 Transformer", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { exportProgress / 100f },
                                color = ElectricCyan,
                                trackColor = StudioSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("$exportProgress% complete • Safe background WorkManager job", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                    }
                }
            } else if (!exportError.isNullOrBlank()) {
                item {
                    StudioCard(accentColor = CutCrimson, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Export Error", style = MaterialTheme.typography.titleLarge, color = CutCrimson)
                            Spacer(Modifier.height(6.dp))
                            Text(exportError, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            } else if (!exportPath.isNullOrBlank() && File(exportPath).exists()) {
                item {
                    RealVideoPlayerCard(
                        videoUriString = android.net.Uri.fromFile(File(exportPath)).toString(),
                        totalDurationMs = lastDurationMs.takeIf { it > 0 } ?: (project.totalRawDurationMs),
                        skipActiveCuts = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    StudioCard(accentColor = KeepEmerald.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Render Complete", style = MaterialTheme.typography.titleMedium, color = KeepEmerald)
                            val sizeMb = (lastSizeBytes.takeIf { it > 0 } ?: File(exportPath).length()) / (1024f * 1024f)
                            Text(
                                "${project.exportConfig.resolution.label} • ${project.exportConfig.codec.mimeType} • ${"%.2f".format(sizeMb)} MB",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(exportPath, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onSaveToGallery,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("final_save_gallery_button")
                        ) {
                            Icon(Icons.Default.SaveAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save to Gallery")
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    File(exportPath)
                                )
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Rendered MP4"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("final_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Share MP4", color = TextPrimary)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onBackHome,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Return to Studio Dashboard", color = TextSecondary)
                }
            }
        }
    }
}

// Screen 18: Project History Screen
@Composable
fun ProjectHistoryScreen(
    projects: List<VideoProject>,
    onOpenProject: (VideoProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = projects.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) || it.style.label.contains(query, ignoreCase = true)
    }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Project History",
                subtitle = "${projects.size} saved in Room DB",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search projects...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered.size) { idx ->
                    val proj = filtered[idx]
                    StudioCard(onClick = { onOpenProject(proj) }, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${proj.style.label} • ${proj.status.label} • ${formatTimecode(proj.totalRawDurationMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = CutCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 19: Asset Library Screen
@Composable
fun AssetLibraryScreen(
    initialTab: Int,
    audioAssets: List<StudioAudioAsset>,
    playingAssetId: String?,
    exportedVideos: List<ExportedVideoEntity>,
    onToggleAudio: (StudioAudioAsset) -> Unit,
    onBack: () -> Unit
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Graphics", "Music & SFX", "Typography", "Exports")

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Studio Asset Library",
                subtitle = "Offline Templates, Audio & Exports",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab, containerColor = StudioSurface, contentColor = ElectricCyan) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label, style = MaterialTheme.typography.labelLarge) })
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> items(GraphicTemplateType.entries.size) { idx ->
                        val tpl = GraphicTemplateType.entries[idx]
                        StudioCard(accentColor = GraphicViolet.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(tpl.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = GraphicViolet)
                                Text(tpl.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                        }
                    }
                    1 -> items(audioAssets.size) { idx ->
                        val a = audioAssets[idx]
                        val playing = playingAssetId == a.id
                        StudioCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleAudio(a) }, modifier = Modifier.size(48.dp)) {
                                    Icon(if (playing) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Play audio", tint = DirectorAmber)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${a.category} • ${a.mood} • ${formatTimecode(a.durationMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                    2 -> items(SubtitleFontChoice.entries.size) { idx ->
                        val font = SubtitleFontChoice.entries[idx]
                        StudioCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(font.label, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                Text("Bundled offline TTF • नमस्ते दुनिया / Z Media Studio", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                    else -> items(exportedVideos.size) { idx ->
                        val ex = exportedVideos[idx]
                        StudioCard(accentColor = KeepEmerald.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(ex.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${ex.resolutionLabel} • ${"%.2f".format(ex.fileSizeBytes / (1024f * 1024f))} MB • ${formatTimecode(ex.durationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KeepEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Screen 20: App Settings Screen
@Composable
fun AppSettingsScreen(
    capabilities: DeviceCapabilities?,
    thermalStatus: String,
    cacheSizeMb: Float,
    aiModels: List<AiModelEntity>,
    preferences: StudioPreferences,
    onToggleModel: (AiModelEntity) -> Unit,
    onUpdatePrefs: (ExportResolution, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onCleanCache: () -> Unit,
    onBack: () -> Unit
) {
    var showLicenses by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            StudioTopBar(
                title = "Studio Settings & AI Models",
                subtitle = "Offline Engines, Cache & Security",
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Device Diagnostics", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        Text(
                            capabilities?.let {
                                "Tier: ${it.performanceTier}\nRAM: ${it.availableRamMb} / ${it.totalRamMb} MB • CPU: ${it.cpuCores} cores\nHEVC Encode: ${it.supportsHevcEncode} • 4K Encode: ${it.supports4kEncode}\nThermal: $thermalStatus • Free Disk: ${it.freeStorageMb} MB"
                            } ?: "Inspecting hardware...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                Text("Offline AI Models (${aiModels.count { it.isDownloaded }} ready)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(aiModels.size) { idx ->
                val m = aiModels[idx]
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${m.category} • ${m.sizeMb} MB • ${m.description}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { onToggleModel(m) }) {
                            if (!m.isDownloaded) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stage")
                            } else {
                                Text(if (m.isActive) "Active" else "Enable", color = if (m.isActive) KeepEmerald else TextSecondary)
                            }
                        }
                    }
                }
            }

            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Performance & Privacy", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Strict Offline-Only Mode", color = TextPrimary)
                            Switch(
                                checked = preferences.offlineModeOnly,
                                onCheckedChange = {
                                    onUpdatePrefs(preferences.defaultResolution, preferences.hardwareAcceleration, preferences.lowMemorySafeMode, preferences.thermalProtection, preferences.optionalCloudConsent, it)
                                }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Low-Memory Chunked Fallback", color = TextPrimary)
                            Switch(
                                checked = preferences.lowMemorySafeMode,
                                onCheckedChange = {
                                    onUpdatePrefs(preferences.defaultResolution, preferences.hardwareAcceleration, it, preferences.thermalProtection, preferences.optionalCloudConsent, preferences.offlineModeOnly)
                                }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Thermal Overheat Protection", color = TextPrimary)
                            Switch(
                                checked = preferences.thermalProtection,
                                onCheckedChange = {
                                    onUpdatePrefs(preferences.defaultResolution, preferences.hardwareAcceleration, preferences.lowMemorySafeMode, it, preferences.optionalCloudConsent, preferences.offlineModeOnly)
                                }
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Optional Cloud Sync Consent (Off)", color = TextPrimary)
                            Switch(
                                checked = preferences.optionalCloudConsent,
                                onCheckedChange = {
                                    onUpdatePrefs(preferences.defaultResolution, preferences.hardwareAcceleration, preferences.lowMemorySafeMode, preferences.thermalProtection, it, preferences.offlineModeOnly)
                                }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onCleanCache,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_clean_cache")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, tint = DirectorAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("Clean Temp Cache (${"%.1f".format(cacheSizeMb)} MB)", color = DirectorAmber)
                }
            }

            item {
                OutlinedButton(
                    onClick = { showLicenses = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Open-Source Licenses & Python Engine Info", color = TextSecondary)
                }
            }
        }
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Open-Source & Engine Notices") },
            text = {
                Text(
                    "Z Media Editor uses:\n" +
                        "• AndroidX Media3 (ExoPlayer, Transformer, Effect) — Apache 2.0\n" +
                        "• AndroidX Room, WorkManager, Compose, DataStore — Apache 2.0\n" +
                        "• Google Fonts (Space Grotesk, Plus Jakarta Sans, JetBrains Mono, Noto Sans Devanagari) — SIL OFL\n" +
                        "• Python Companion AI Engine (python_ai_engine/): Faster-Whisper, OpenCV, ONNX Runtime & FFmpeg CLI pipeline."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) {
                    Text("Close")
                }
            }
        )
    }
}
