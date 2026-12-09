package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExportedVideoEntity
import com.example.domain.model.DeviceCapabilities
import com.example.domain.model.VideoProject
import com.example.ui.components.StudioCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.DirectorAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphicViolet
import com.example.ui.theme.KeepEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

// Screen 1: Splash Screen
@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onDone: (Boolean) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(550),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1100L)
        onDone(onboardingCompleted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(StudioObsidian, Color(0xFF0E1422), StudioObsidian)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alpha)
                .padding(32.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon_mark_1796816876855),
                contentDescription = "Z Media Editor emblem",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Z MEDIA EDITOR",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "OFFLINE AI VIDEO DIRECTOR STUDIO",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }
    }
}

// Screen 2: Onboarding Screen
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val pages = listOf(
        Triple(
            "Deep AI Video Director",
            "Before cutting a single frame, Z Media inspects every scene, voice cadence, pause, lighting level, and narrative beat.",
            Icons.Default.AutoAwesome
        ),
        Triple(
            "Bilingual Subtitles & Motion Graphics",
            "Word-timed English, Hindi & Hinglish captions plus context-aware lower thirds, callouts, and voice-priority sound design.",
            Icons.Default.Layers
        ),
        Triple(
            "Offline-First 4K Media3 Pipeline",
            "Chunked streaming processes long raw videos safely on-device without cloud uploads or mandatory paid APIs.",
            Icons.Default.Movie
        )
    )
    var step by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Z MEDIA STUDIO", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Surface(
                    onClick = onFinish,
                    color = Color.Transparent,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(R.drawable.img_onboarding_director_1796816877525),
                    contentDescription = "AI Director illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(Modifier.height(28.dp))
                val (title, desc, icon) = pages[step]
                Surface(
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.14f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = ElectricCyan)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                Text(desc, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }

            Column {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pages.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (idx == step) 28.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (idx == step) ElectricCyan else StudioBorder)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        if (step < pages.lastIndex) step++ else onFinish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (step < pages.lastIndex) "Continue" else "Enter Z Media Studio",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

// Screen 3: Home Dashboard Screen
@Composable
fun HomeDashboardScreen(
    projects: List<VideoProject>,
    exports: List<ExportedVideoEntity>,
    capabilities: DeviceCapabilities?,
    onCreateAiVideo: () -> Unit,
    onImportRawVideo: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenMotionGraphics: () -> Unit,
    onOpenMusicLibrary: () -> Unit,
    onOpenExportedVideos: () -> Unit,
    onOpenSettings: () -> Unit,
    onResumeProject: (VideoProject) -> Unit
) {
    Scaffold(
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = StudioSurface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Studio") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricCyan,
                        selectedTextColor = ElectricCyan,
                        indicatorColor = ElectricCyan.copy(alpha = 0.14f)
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenProjects,
                    icon = { Icon(Icons.Default.FolderOpen, contentDescription = "Projects") },
                    label = { Text("Projects") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenMotionGraphics,
                    icon = { Icon(Icons.Default.Layers, contentDescription = "Assets") },
                    label = { Text("Assets") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenSettings,
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Z MEDIA EDITOR", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text(
                            text = capabilities?.let {
                                "${it.performanceTier} • ${it.freeStorageMb} MB free"
                            } ?: "Offline AI Video Director",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = KeepEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KeepEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KeepEmerald, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("OFFLINE READY", style = MaterialTheme.typography.labelSmall, color = KeepEmerald)
                        }
                    }
                }
            }

            // Hero Studio Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(StudioSurface)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_studio_hero_1796816877765),
                        contentDescription = "Z Media Studio Hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        StudioObsidian.copy(alpha = 0.25f),
                                        StudioObsidian.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "AI Video Director",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Raw Footage → Deep Analysis → Auto-Cut, Bilingual Subtitles, Motion GFX & 4K Export",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCreateAiVideo,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = StudioObsidian),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_create_ai_video")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create AI Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onImportRawVideo,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_import_raw_video")
                            ) {
                                Icon(Icons.Default.VideoFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import Raw Video", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // 4 Quick Studio Tiles: My Projects, Motion Graphics, Music Library, Exported Videos
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        HomeActionTile(
                            title = "My Projects",
                            subtitle = "${projects.size} saved timelines",
                            icon = Icons.Default.FolderOpen,
                            accent = ElectricCyan,
                            tag = "home_my_projects",
                            onClick = onOpenProjects,
                            modifier = Modifier.weight(1f)
                        )
                        HomeActionTile(
                            title = "Motion Graphics",
                            subtitle = "11 studio templates",
                            icon = Icons.Default.Layers,
                            accent = GraphicViolet,
                            tag = "home_motion_graphics",
                            onClick = onOpenMotionGraphics,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        HomeActionTile(
                            title = "Music Library",
                            subtitle = "Royalty-free & SFX",
                            icon = Icons.Default.MusicNote,
                            accent = DirectorAmber,
                            tag = "home_music_library",
                            onClick = onOpenMusicLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        HomeActionTile(
                            title = "Exported Videos",
                            subtitle = "${exports.size} rendered MP4s",
                            icon = Icons.Default.VideoLibrary,
                            accent = KeepEmerald,
                            tag = "home_exported_videos",
                            onClick = onOpenExportedVideos,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recent Project Resume
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Studio Sessions", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    if (projects.isNotEmpty()) {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            modifier = Modifier
                                .padding(6.dp)
                                .testTag("home_view_all_projects")
                        )
                    }
                }
            }

            if (projects.isEmpty()) {
                item {
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No Projects Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap 'Create AI Video' or 'Import Raw Video' to start deep scene analysis.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(projects.take(3).size) { idx ->
                    val proj = projects[idx]
                    StudioCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_project_${proj.id}"),
                        onClick = { onResumeProject(proj) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioSurfaceElevated,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${proj.style.label} • ${formatTimecode(proj.totalRawDurationMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ElectricCyan.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    proj.status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StudioCard(
        modifier = modifier.testTag(tag),
        accentColor = accent.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}
