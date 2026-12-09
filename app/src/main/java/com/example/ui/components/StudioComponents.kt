package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.PlayerSurface
import com.example.domain.model.ColorGradeConfig
import com.example.domain.model.DecisionType
import com.example.domain.model.EditingDecision
import com.example.domain.model.MotionGraphicOverlay
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleFontChoice
import com.example.domain.model.SubtitleStyleConfig
import com.example.ui.theme.CutCrimson
import com.example.ui.theme.DirectorAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KeepEmerald
import com.example.ui.theme.NotoDevanagariFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

@Composable
fun StudioTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("top_bar_back")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    accentColor: Color = StudioBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, accentColor),
        tonalElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun ConfidencePill(confidence: Float, isSafeFallback: Boolean = false) {
    val pct = (confidence * 100).toInt().coerceIn(0, 100)
    val color = when {
        isSafeFallback -> DirectorAmber
        pct >= 80 -> KeepEmerald
        pct >= 68 -> ElectricCyan
        else -> DirectorAmber
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = if (isSafeFallback) "SAFE $pct%" else "AI $pct%",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun WaveformCanvas(
    peaks: List<Float>,
    playheadFraction: Float = 0f,
    cutRangesFraction: List<ClosedFloatingPointRange<Float>> = emptyList(),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (peaks.isEmpty()) return@Canvas
        val barWidth = (size.width / peaks.size).coerceAtLeast(2f)
        val gap = (barWidth * 0.28f).coerceAtLeast(1f)
        val midY = size.height / 2f

        peaks.forEachIndexed { idx, p ->
            val frac = idx.toFloat() / peaks.size
            val inCut = cutRangesFraction.any { frac in it }
            val barH = (p * size.height * 0.88f).coerceAtLeast(4f)
            val x = idx * barWidth
            val color = when {
                inCut -> CutCrimson.copy(alpha = 0.45f)
                frac <= playheadFraction -> ElectricCyan
                else -> TextMuted.copy(alpha = 0.55f)
            }
            drawLine(
                color = color,
                start = Offset(x + barWidth / 2f, midY - barH / 2f),
                end = Offset(x + barWidth / 2f, midY + barH / 2f),
                strokeWidth = (barWidth - gap).coerceAtLeast(1.5f)
            )
        }

        val px = (playheadFraction * size.width).coerceIn(0f, size.width)
        drawLine(
            color = DirectorAmber,
            start = Offset(px, 0f),
            end = Offset(px, size.height),
            strokeWidth = 2.5f
        )
    }
}

@UnstableApi
@Composable
fun RealVideoPlayerCard(
    videoUriString: String?,
    totalDurationMs: Long,
    decisions: List<EditingDecision> = emptyList(),
    subtitles: List<SubtitleCue> = emptyList(),
    subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    graphics: List<MotionGraphicOverlay> = emptyList(),
    colorGrade: ColorGradeConfig = ColorGradeConfig(),
    skipActiveCuts: Boolean = true,
    externalSeekMs: Long? = null,
    onPositionChanged: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember(totalDurationMs) { mutableLongStateOf(totalDurationMs.coerceAtLeast(1000L)) }

    val exoPlayer = remember(videoUriString) {
        ExoPlayer.Builder(context).build().apply {
            if (!videoUriString.isNullOrBlank()) {
                setMediaItem(MediaItem.fromUri(Uri.parse(videoUriString)))
                prepare()
            }
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0) {
                    durationMs = exoPlayer.duration
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(externalSeekMs) {
        if (externalSeekMs != null) {
            exoPlayer.seekTo(externalSeekMs)
            currentMs = externalSeekMs
        }
    }

    LaunchedEffect(exoPlayer, skipActiveCuts, decisions) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentMs = pos
            onPositionChanged(pos)
            if (skipActiveCuts && exoPlayer.isPlaying) {
                val activeCut = decisions.firstOrNull {
                    it.type == DecisionType.CUT && it.isEnabled && pos in it.startMs until it.endMs
                }
                if (activeCut != null && activeCut.endMs < durationMs) {
                    exoPlayer.seekTo(activeCut.endMs)
                }
            }
            delay(80L)
        }
    }

    val activeSubtitle = subtitles.firstOrNull {
        it.isEnabled && currentMs in (it.startMs + subtitleStyle.timingOffsetMs)..(it.endMs + subtitleStyle.timingOffsetMs)
    }
    val activeGraphics = graphics.filter { it.isEnabled && currentMs in it.startMs..it.endMs }

    val subFontFamily = when (subtitleStyle.fontChoice) {
        SubtitleFontChoice.SPACE_GROTESK -> SpaceGroteskFamily
        SubtitleFontChoice.PLUS_JAKARTA -> PlusJakartaSansFamily
        SubtitleFontChoice.NOTO_DEVANAGARI -> NotoDevanagariFamily
        SubtitleFontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
                .background(StudioObsidian)
        ) {
            if (!videoUriString.isNullOrBlank()) {
                PlayerSurface(
                    player = exoPlayer,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Import video to preview", color = TextMuted)
                }
            }

            // Color grade tint preview scrim
            val warmAlpha = (kotlin.math.abs(colorGrade.warmth) * 0.16f).coerceIn(0f, 0.2f)
            if (warmAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (colorGrade.warmth >= 0f) Color(0xFFFF9800).copy(alpha = warmAlpha)
                            else Color(0xFF00B8D4).copy(alpha = warmAlpha)
                        )
                )
            }

            // Active Motion Graphics Overlay Preview
            activeGraphics.forEach { g ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = if (g.yFraction < 0.45f) Alignment.TopCenter else Alignment.BottomCenter
                ) {
                    Surface(
                        color = StudioObsidian.copy(alpha = 0.82f * g.opacity),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Color(g.accentColorHex)),
                        modifier = Modifier.padding(bottom = if (g.yFraction >= 0.45f) 42.dp else 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = g.titleText,
                                color = TextPrimary,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            if (g.subtitleText.isNotBlank()) {
                                Text(
                                    text = g.subtitleText,
                                    color = Color(g.accentColorHex),
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // Active Bilingual Subtitle Overlay Preview
            if (activeSubtitle != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = when {
                        subtitleStyle.verticalPositionFraction < 0.35f -> Alignment.TopCenter
                        subtitleStyle.verticalPositionFraction < 0.65f -> Alignment.Center
                        else -> Alignment.BottomCenter
                    }
                ) {
                    Surface(
                        color = StudioObsidian.copy(alpha = subtitleStyle.backgroundPlateAlpha),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        val text = if (subtitleStyle.showSpeakerLabels && !activeSubtitle.speakerLabel.isNullOrBlank()) {
                            "${activeSubtitle.speakerLabel}: ${activeSubtitle.text}"
                        } else activeSubtitle.text
                        Text(
                            text = text,
                            fontFamily = subFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (subtitleStyle.fontSizeSp * 0.72f).coerceIn(12f, 22f).sp,
                            color = Color(subtitleStyle.primaryColorHex),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Center Play/Pause overlay pill
            Surface(
                onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                shape = CircleShape,
                color = StudioObsidian.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(52.dp)
                    .testTag("video_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause video" else "Play video",
                        tint = ElectricCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Timecode Pill
            Surface(
                color = StudioObsidian.copy(alpha = 0.76f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "${formatTimecode(currentMs)} / ${formatTimecode(durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = { exoPlayer.seekTo(0L) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Restart playback", tint = TextSecondary)
            }
            Slider(
                value = (currentMs.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val target = (frac * durationMs).toLong()
                    exoPlayer.seekTo(target)
                    currentMs = target
                },
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                    inactiveTrackColor = StudioBorder
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
