package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProjectStyle(val label: String, val description: String) {
    YOUTUBE_LONGFORM("YouTube Longform", "Story-driven pacing, chapter cards & clean B-roll rhythm"),
    REELS_SHORTS("Reels & Shorts", "Fast hooks, punch-in zooms & karaoke captions"),
    PODCAST_INTERVIEW("Podcast / Talk", "Speaker focus, gentle pause trim & voice clarity"),
    TUTORIAL_EXPLAINER("Tutorial / Tech", "Callout boxes, step indicators & highlight arrows"),
    CINEMATIC_VLOG("Cinematic Vlog", "Atmospheric grades, subtle music swells & keep pauses")
}

@Serializable
enum class SpeechLanguage(val label: String, val code: String) {
    AUTO("Auto Detect", "auto"),
    ENGLISH("English", "en"),
    HINDI("Hindi (हिन्दी)", "hi"),
    HINGLISH("Hinglish (Mixed)", "hi-en")
}

@Serializable
enum class CutAggressiveness(val label: String, val minPauseMs: Long, val minConfidence: Float) {
    CONSERVATIVE("Conservative (Safe)", 1800L, 0.84f),
    BALANCED("Balanced Director", 1100L, 0.72f),
    TIGHT("Tight Creator Cut", 650L, 0.62f)
}

@Serializable
enum class ProjectStatus(val label: String) {
    IMPORTED("Raw Imported"),
    ANALYZING("Deep AI Analyzing"),
    ANALYZED("Analysis Ready"),
    PLANNED("Plan Generated"),
    EDITING("Timeline Active"),
    EXPORTING("Rendering MP4"),
    EXPORTED("Export Ready")
}

@Serializable
data class MediaTechMetadata(
    val durationMs: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
    val fps: Float = 30f,
    val bitrateBps: Long = 8_000_000L,
    val videoCodec: String = "video/avc",
    val audioCodec: String = "audio/mp4a-latm",
    val audioSampleRate: Int = 44100,
    val audioChannels: Int = 2,
    val fileSizeBytes: Long = 0L,
    val rotationDegrees: Int = 0
)

@Serializable
data class ClipSource(
    val id: String,
    val uriString: String,
    val displayName: String,
    val metadata: MediaTechMetadata = MediaTechMetadata(),
    val thumbnailPaths: List<String> = emptyList()
)

@Serializable
data class SceneSegment(
    val id: String,
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val topicTag: String,
    val role: String, // Hook, Setup, Core Insight, Climax, Conclusion
    val energyScore: Float, // 0..1
    val sharpnessScore: Float, // 0..1
    val brightnessScore: Float, // 0..1
    val motionScore: Float, // 0..1
    val hasSpeech: Boolean,
    val thumbnailPath: String? = null
)

@Serializable
data class DetectedIssue(
    val id: String,
    val type: String, // DEAD_AIR, REPEATED_TAKE, DRAMATIC_PAUSE, LOW_LIGHT, CAMERA_SHAKE, AUDIO_CLIPPING
    val startMs: Long,
    val endMs: Long,
    val description: String,
    val confidence: Float,
    val recommendedAction: String // CUT, PRESERVE, ENHANCE
)

@Serializable
data class AnalysisReport(
    val projectId: String,
    val analyzedAtMs: Long,
    val detectedTopic: String,
    val storyStructureSummary: String,
    val hookSummary: String,
    val conclusionSummary: String,
    val overallVideoQuality: Float,
    val overallAudioQuality: Float,
    val pacingScore: Float,
    val hookScore: Float,
    val estimatedTimeSavedMs: Long,
    val waveformPeaks: List<Float> = emptyList(),
    val scenes: List<SceneSegment> = emptyList(),
    val issues: List<DetectedIssue> = emptyList(),
    val keyStatements: List<String> = emptyList(),
    val processingNotes: List<String> = emptyList()
)

@Serializable
enum class DecisionType(val label: String) {
    CUT("Smart Cut"),
    KEEP("Preserve Moment"),
    ZOOM("Dynamic Zoom"),
    SUBTITLE("Subtitle Emphasis"),
    GRAPHIC("Motion Graphic"),
    SFX("Sound Effect"),
    MUSIC("Music Cue"),
    COLOR("Colour Treatment"),
    SPEED("Speed Ramp")
}

@Serializable
data class EditingDecision(
    val id: String,
    val type: DecisionType,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val reason: String,
    val confidence: Float,
    val isEnabled: Boolean = true,
    val isConservativeFallback: Boolean = false,
    val targetValue: String = ""
)

@Serializable
data class WordTiming(
    val word: String,
    val startMs: Long,
    val endMs: Long,
    val isEmphasized: Boolean = false
)

@Serializable
data class SubtitleCue(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val languageCode: String = "en",
    val speakerLabel: String? = null,
    val words: List<WordTiming> = emptyList(),
    val isEnabled: Boolean = true
)

@Serializable
enum class SubtitleAnimation(val label: String) {
    KARAOKE_POP("Karaoke Highlight"),
    SLIDE_UP("Slide Up"),
    FADE_CLEAN("Clean Fade"),
    TYPE_BOUNCE("Word Bounce")
}

@Serializable
enum class SubtitleFontChoice(val label: String) {
    SPACE_GROTESK("Space Grotesk Bold"),
    PLUS_JAKARTA("Plus Jakarta Sans"),
    NOTO_DEVANAGARI("Noto Sans Devanagari"),
    JETBRAINS_MONO("JetBrains Mono")
}

@Serializable
data class SubtitleStyleConfig(
    val fontChoice: SubtitleFontChoice = SubtitleFontChoice.SPACE_GROTESK,
    val fontSizeSp: Float = 22f,
    val primaryColorHex: Long = 0xFFFFFFFF,
    val highlightColorHex: Long = 0xFF00E5FF,
    val useGradientText: Boolean = false,
    val gradientEndColorHex: Long = 0xFFFFB300,
    val outlineWidth: Float = 4f,
    val outlineColorHex: Long = 0xFF090B10,
    val shadowEnabled: Boolean = true,
    val backgroundPlateAlpha: Float = 0.55f,
    val verticalPositionFraction: Float = 0.80f, // 0.1 top .. 0.9 bottom
    val animation: SubtitleAnimation = SubtitleAnimation.KARAOKE_POP,
    val showSpeakerLabels: Boolean = true,
    val timingOffsetMs: Long = 0L,
    val customFontPath: String? = null
)

@Serializable
enum class GraphicTemplateType(val label: String, val category: String) {
    ANIMATED_TITLE("Animated Hero Title", "Titles"),
    KINETIC_TYPOGRAPHY("Kinetic Word Pop", "Typography"),
    LOWER_THIRD("Creator Lower Third", "Identity"),
    CHAPTER_CARD("Chapter Marker Card", "Structure"),
    CALLOUT_BOX("Insight Callout Box", "Explainer"),
    ANIMATED_ARROW("Focus Arrow Pointer", "Highlights"),
    HIGHLIGHT_CIRCLE("Target Highlight Ring", "Highlights"),
    ANIMATED_COUNTER("Animated Stat Number", "Infographic"),
    PROGRESS_BAR("Story Progress Bar", "Overlay"),
    QUOTE_CARD("Key Quote Card", "Social"),
    END_SCREEN("Subscribe & Next End Screen", "Outro")
}

@Serializable
data class MotionGraphicOverlay(
    val id: String,
    val template: GraphicTemplateType,
    val titleText: String,
    val subtitleText: String = "",
    val startMs: Long,
    val endMs: Long,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.22f,
    val scale: Float = 1.0f,
    val opacity: Float = 0.95f,
    val rotationDeg: Float = 0f,
    val animationSpeed: Float = 1.0f,
    val motionIntensity: Float = 0.8f,
    val accentColorHex: Long = 0xFF00E5FF,
    val fontChoice: SubtitleFontChoice = SubtitleFontChoice.SPACE_GROTESK,
    val reason: String = "",
    val isEnabled: Boolean = true
)

@Serializable
enum class SfxType(val label: String, val fileName: String) {
    WHOOSH("Air Whoosh", "sfx_whoosh.wav"),
    IMPACT("Cinema Impact", "sfx_impact.wav"),
    POP("Crisp Pop", "sfx_pop.wav"),
    CLICK("UI Click", "sfx_click.wav"),
    RISER("Tension Riser", "sfx_riser.wav")
}

@Serializable
data class SfxMarker(
    val id: String,
    val type: SfxType,
    val timestampMs: Long,
    val volume: Float = 0.65f,
    val reason: String = "",
    val isEnabled: Boolean = true
)

@Serializable
data class AudioMixConfig(
    val preserveOriginalVoice: Boolean = true,
    val voiceGainDb: Float = 2.0f,
    val normalizeAudio: Boolean = true,
    val noiseReductionStrength: Float = 0.45f,
    val antiClippingLimiter: Boolean = true,
    val selectedMusicTrackId: String? = "music_ambient_pulse",
    val selectedMusicName: String = "Midnight Studio Pulse (Royalty-Free)",
    val selectedMusicPath: String? = null,
    val musicVolume: Float = 0.22f,
    val autoDuckingStrength: Float = 0.72f, // ducks music during voice
    val fadeInMs: Long = 1200L,
    val fadeOutMs: Long = 1800L,
    val sfxMarkers: List<SfxMarker> = emptyList()
)

@Serializable
enum class ColorLutPreset(val label: String) {
    NATURAL("Natural True-Tone"),
    TEAL_ORANGE("Cinema Teal & Amber"),
    MOODY_NOIR("Obsidian Moody Contrast"),
    WARM_STORY("Warm Documentary Film"),
    VIBRANT_CREATOR("Crisp Creator Pop")
}

@Serializable
data class ColorGradeConfig(
    val preset: ColorLutPreset = ColorLutPreset.NATURAL,
    val exposure: Float = 0.0f,      // -1..1
    val contrast: Float = 0.08f,     // -1..1
    val saturation: Float = 0.08f,   // -1..1
    val warmth: Float = 0.0f,        // -1..1 (white balance)
    val sharpness: Float = 0.25f,    // 0..1
    val denoise: Float = 0.2f,       // 0..1
    val stabilizationEnabled: Boolean = true,
    val dynamicZoomEnabled: Boolean = true,
    val backgroundBlur: Float = 0.0f // 0..1
)

@Serializable
enum class ExportResolution(val label: String, val width: Int, val height: Int, val defaultBitrateMbps: Int) {
    HD_720("720p HD", 1280, 720, 6),
    FHD_1080("1080p Full HD", 1920, 1080, 14),
    QHD_2K("2K QHD", 2560, 1440, 24),
    UHD_4K("4K Ultra HD", 3840, 2160, 42)
}

@Serializable
enum class VideoCodecChoice(val label: String, val mimeType: String) {
    H264("H.264 / AVC (Max Compatibility)", "video/avc"),
    HEVC("H.265 / HEVC (4K Efficiency)", "video/hevc")
}

@Serializable
data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val codec: VideoCodecChoice = VideoCodecChoice.H264,
    val fps: Int = 30,
    val bitrateMbps: Int = 14,
    val hardwareAcceleration: Boolean = true,
    val burnInSubtitles: Boolean = true,
    val burnInMotionGraphics: Boolean = true,
    val aiDetailEnhance: Boolean = false
)

@Serializable
data class VideoProject(
    val id: String,
    val title: String,
    val style: ProjectStyle = ProjectStyle.YOUTUBE_LONGFORM,
    val language: SpeechLanguage = SpeechLanguage.AUTO,
    val aggressiveness: CutAggressiveness = CutAggressiveness.BALANCED,
    val status: ProjectStatus = ProjectStatus.IMPORTED,
    val clips: List<ClipSource> = emptyList(),
    val analysisReport: AnalysisReport? = null,
    val decisions: List<EditingDecision> = emptyList(),
    val subtitles: List<SubtitleCue> = emptyList(),
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    val graphics: List<MotionGraphicOverlay> = emptyList(),
    val audioMix: AudioMixConfig = AudioMixConfig(),
    val colorGrade: ColorGradeConfig = ColorGradeConfig(),
    val exportConfig: ExportConfig = ExportConfig(),
    val lastExportPath: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalRawDurationMs: Long
        get() = clips.sumOf { it.metadata.durationMs }.coerceAtLeast(1000L)
}

@Serializable
data class DeviceCapabilities(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val cpuCores: Int,
    val supportsHevcEncode: Boolean,
    val supports4kEncode: Boolean,
    val maxSupportedWidth: Int,
    val maxSupportedHeight: Int,
    val freeStorageMb: Long,
    val performanceTier: String, // High, Midrange, Low-Memory
    val lowMemoryModeRecommended: Boolean
)

enum class AnalysisStage(val label: String, val fraction: Float) {
    IDLE("Ready", 0f),
    METADATA("Inspecting Streams & Codecs", 0.12f),
    AUDIO_VAD("Chunked Audio VAD & Pause Scan", 0.34f),
    VISUAL_CV("Scene Cuts, Exposure & Sharpness CV", 0.60f),
    SPEECH_SUBTITLES("Aligning Bilingual Subtitles", 0.82f),
    AI_DIRECTOR("Generating Explainable Director Plan", 0.96f),
    COMPLETE("Analysis Complete", 1.0f)
}
