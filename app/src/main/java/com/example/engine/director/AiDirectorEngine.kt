package com.example.engine.director

import com.example.domain.model.AnalysisReport
import com.example.domain.model.AudioMixConfig
import com.example.domain.model.ColorGradeConfig
import com.example.domain.model.ColorLutPreset
import com.example.domain.model.CutAggressiveness
import com.example.domain.model.DecisionType
import com.example.domain.model.EditingDecision
import com.example.domain.model.GraphicTemplateType
import com.example.domain.model.MotionGraphicOverlay
import com.example.domain.model.ProjectStyle
import com.example.domain.model.SfxMarker
import com.example.domain.model.SfxType
import java.util.UUID

data class DirectorPlanBundle(
    val decisions: List<EditingDecision>,
    val graphics: List<MotionGraphicOverlay>,
    val audioMix: AudioMixConfig,
    val colorGrade: ColorGradeConfig
)

/**
 * Central AI Video Director.
 * Creates an explainable, reversible editing plan from the Deep AI Analysis Report.
 * Low-confidence edits default to conservative KEEP decisions.
 */
object AiDirectorEngine {

    fun generatePlan(
        report: AnalysisReport,
        style: ProjectStyle,
        aggressiveness: CutAggressiveness,
        totalDurationMs: Long
    ): DirectorPlanBundle {
        val decisions = mutableListOf<EditingDecision>()
        val graphics = mutableListOf<MotionGraphicOverlay>()
        val sfxMarkers = mutableListOf<SfxMarker>()

        // 1. Cuts & Preserved Pauses from detected issues
        report.issues.forEach { issue ->
            when (issue.type) {
                "DEAD_AIR" -> {
                    val isConfident = issue.confidence >= aggressiveness.minConfidence
                    decisions.add(
                        EditingDecision(
                            id = UUID.randomUUID().toString(),
                            type = if (isConfident) DecisionType.CUT else DecisionType.KEEP,
                            title = if (isConfident) "Remove Empty Gap" else "Keep Low-Confidence Pause",
                            startMs = issue.startMs,
                            endMs = issue.endMs,
                            reason = issue.description,
                            confidence = issue.confidence,
                            isEnabled = isConfident,
                            isConservativeFallback = !isConfident
                        )
                    )
                }
                "DRAMATIC_PAUSE" -> {
                    decisions.add(
                        EditingDecision(
                            id = UUID.randomUUID().toString(),
                            type = DecisionType.KEEP,
                            title = "Preserve Dramatic Pause",
                            startMs = issue.startMs,
                            endMs = issue.endMs,
                            reason = issue.description,
                            confidence = issue.confidence,
                            isEnabled = true
                        )
                    )
                }
                "REPEATED_TAKE" -> {
                    val isConfident = issue.confidence >= aggressiveness.minConfidence
                    decisions.add(
                        EditingDecision(
                            id = UUID.randomUUID().toString(),
                            type = if (isConfident) DecisionType.CUT else DecisionType.KEEP,
                            title = if (isConfident) "Trim Repeated Take" else "Hold Uncertain Take (Safe)",
                            startMs = issue.startMs,
                            endMs = issue.endMs,
                            reason = issue.description,
                            confidence = issue.confidence,
                            isEnabled = isConfident,
                            isConservativeFallback = !isConfident
                        )
                    )
                }
            }
        }

        // 2. Dynamic Zoom on Hook & Climax (not everywhere!)
        val hookScene = report.scenes.firstOrNull()
        if (hookScene != null) {
            val zoomEnd = (hookScene.startMs + 2800L).coerceAtMost(hookScene.endMs)
            decisions.add(
                EditingDecision(
                    id = UUID.randomUUID().toString(),
                    type = DecisionType.ZOOM,
                    title = "Opening Hook Punch-In (1.0x → 1.12x)",
                    startMs = hookScene.startMs,
                    endMs = zoomEnd,
                    reason = "Subtle forward zoom increases opening viewer retention without jarring framing.",
                    confidence = 0.89f,
                    isEnabled = true,
                    targetValue = "1.12x"
                )
            )
            // Meaning-driven opening title / lower third
            graphics.add(
                MotionGraphicOverlay(
                    id = UUID.randomUUID().toString(),
                    template = if (style == ProjectStyle.REELS_SHORTS) GraphicTemplateType.KINETIC_TYPOGRAPHY else GraphicTemplateType.LOWER_THIRD,
                    titleText = if (style == ProjectStyle.TUTORIAL_EXPLAINER) "STUDIO WALKTHROUGH" else "KEY STORY",
                    subtitleText = report.detectedTopic.take(36),
                    startMs = 300L,
                    endMs = (3600L).coerceAtMost(totalDurationMs),
                    xFraction = 0.5f,
                    yFraction = if (style == ProjectStyle.REELS_SHORTS) 0.24f else 0.72f,
                    reason = "Establishes context during the opening hook.",
                    accentColorHex = 0xFF00E5FF
                )
            )
            decisions.add(
                EditingDecision(
                    id = UUID.randomUUID().toString(),
                    type = DecisionType.GRAPHIC,
                    title = "Add Hook Identity Graphic",
                    startMs = 300L,
                    endMs = (3600L).coerceAtMost(totalDurationMs),
                    reason = "Anchors topic authority in the first 3 seconds.",
                    confidence = 0.86f
                )
            )
        }

        // 3. Climax Highlight Graphic + Selective SFX (never at every cut!)
        val climaxScene = report.scenes.getOrNull(report.scenes.size / 2)
        if (climaxScene != null && totalDurationMs > 4000L) {
            val gStart = climaxScene.startMs
            val gEnd = (gStart + 3000L).coerceAtMost(totalDurationMs)
            graphics.add(
                MotionGraphicOverlay(
                    id = UUID.randomUUID().toString(),
                    template = GraphicTemplateType.CALLOUT_BOX,
                    titleText = "KEY INSIGHT",
                    subtitleText = "Core Takeaway • High Confidence",
                    startMs = gStart,
                    endMs = gEnd,
                    xFraction = 0.5f,
                    yFraction = 0.18f,
                    reason = "Highlights peak spoken energy segment for comprehension.",
                    accentColorHex = 0xFFFFB300
                )
            )
            sfxMarkers.add(
                SfxMarker(
                    id = UUID.randomUUID().toString(),
                    type = SfxType.WHOOSH,
                    timestampMs = gStart,
                    volume = 0.55f,
                    reason = "Accentuates entry into core insight section."
                )
            )
            decisions.add(
                EditingDecision(
                    id = UUID.randomUUID().toString(),
                    type = DecisionType.SFX,
                    title = "Selective Whoosh on Climax Transition",
                    startMs = gStart,
                    endMs = gStart + 550L,
                    reason = "Placed only on major narrative pivot — avoids repetitive cut noise.",
                    confidence = 0.83f
                )
            )
        }

        // 4. Story Progress Bar & End Screen for longer edits
        if (totalDurationMs > 6000L) {
            val outroStart = (totalDurationMs - 2800L).coerceAtLeast(0L)
            graphics.add(
                MotionGraphicOverlay(
                    id = UUID.randomUUID().toString(),
                    template = GraphicTemplateType.END_SCREEN,
                    titleText = "THANKS FOR WATCHING",
                    subtitleText = "Edited with Z Media AI Director",
                    startMs = outroStart,
                    endMs = totalDurationMs,
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    reason = "Clean closing CTA matched to outro cadence.",
                    accentColorHex = 0xFF00E5FF
                )
            )
        }

        // 5. Scene-matched Color Treatment
        val avgBright = report.scenes.map { it.brightnessScore }.average().toFloat()
        val exposureFix = if (avgBright < 0.42f) 0.18f else 0.04f
        val preset = when (style) {
            ProjectStyle.CINEMATIC_VLOG -> ColorLutPreset.TEAL_ORANGE
            ProjectStyle.PODCAST_INTERVIEW -> ColorLutPreset.WARM_STORY
            ProjectStyle.REELS_SHORTS -> ColorLutPreset.VIBRANT_CREATOR
            else -> ColorLutPreset.NATURAL
        }
        val colorGrade = ColorGradeConfig(
            preset = preset,
            exposure = exposureFix,
            contrast = 0.10f,
            saturation = if (style == ProjectStyle.REELS_SHORTS) 0.16f else 0.08f,
            warmth = if (style == ProjectStyle.PODCAST_INTERVIEW) 0.08f else 0.0f,
            sharpness = 0.28f,
            denoise = if (avgBright < 0.42f) 0.35f else 0.15f,
            stabilizationEnabled = report.issues.any { it.type == "CAMERA_SHAKE" },
            dynamicZoomEnabled = true
        )
        decisions.add(
            EditingDecision(
                id = UUID.randomUUID().toString(),
                type = DecisionType.COLOR,
                title = "Apply ${preset.label} Grade",
                startMs = 0L,
                endMs = totalDurationMs,
                reason = if (avgBright < 0.42f) "Lifts shadow exposure (+0.18) and applies balanced studio contrast." else "Tailored tonal balance for ${style.label}.",
                confidence = 0.87f,
                targetValue = preset.label
            )
        )

        // 6. Voice-Priority Music Selection
        val musicTrack = when (style) {
            ProjectStyle.REELS_SHORTS -> "music_creator_drive" to "Creator Kinetic Drive (Royalty-Free)"
            ProjectStyle.PODCAST_INTERVIEW -> "music_lofi_focus" to "Warm Documentary Pad (Royalty-Free)"
            else -> "music_ambient_pulse" to "Midnight Studio Pulse (Royalty-Free)"
        }
        val audioMix = AudioMixConfig(
            preserveOriginalVoice = true,
            voiceGainDb = 2.5f,
            normalizeAudio = true,
            noiseReductionStrength = if (report.overallAudioQuality < 0.72f) 0.6f else 0.35f,
            antiClippingLimiter = true,
            selectedMusicTrackId = musicTrack.first,
            selectedMusicName = musicTrack.second,
            musicVolume = if (style == ProjectStyle.PODCAST_INTERVIEW) 0.14f else 0.22f,
            autoDuckingStrength = 0.78f,
            sfxMarkers = sfxMarkers
        )
        decisions.add(
            EditingDecision(
                id = UUID.randomUUID().toString(),
                type = DecisionType.MUSIC,
                title = "Bed Music: ${musicTrack.second}",
                startMs = 0L,
                endMs = totalDurationMs,
                reason = "Ducked automatically by 78% whenever original voice is active.",
                confidence = 0.91f
            )
        )

        return DirectorPlanBundle(
            decisions = decisions.sortedBy { it.startMs },
            graphics = graphics,
            audioMix = audioMix,
            colorGrade = colorGrade
        )
    }

    /**
     * Converts enabled CUT decisions into kept timeline intervals [startMs, endMs]
     * so Media3 Transformer or ExoPlayer skips unwanted gaps cleanly.
     */
    fun buildKeptRanges(totalDurationMs: Long, decisions: List<EditingDecision>): List<LongRange> {
        val cuts = decisions
            .filter { it.type == DecisionType.CUT && it.isEnabled && it.endMs > it.startMs }
            .sortedBy { it.startMs }

        if (cuts.isEmpty()) return listOf(0L..totalDurationMs.coerceAtLeast(1000L))

        val kept = mutableListOf<LongRange>()
        var cursor = 0L
        for (cut in cuts) {
            val cStart = cut.startMs.coerceIn(cursor, totalDurationMs)
            val cEnd = cut.endMs.coerceIn(cStart, totalDurationMs)
            if (cStart - cursor >= 250L) {
                kept.add(cursor..cStart)
            }
            cursor = cEnd
        }
        if (totalDurationMs - cursor >= 250L) {
            kept.add(cursor..totalDurationMs)
        }
        return kept.ifEmpty { listOf(0L..totalDurationMs) }
    }
}
