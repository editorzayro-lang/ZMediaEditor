package com.example

import com.example.domain.model.AnalysisReport
import com.example.domain.model.CutAggressiveness
import com.example.domain.model.DecisionType
import com.example.domain.model.DetectedIssue
import com.example.domain.model.ProjectStyle
import com.example.domain.model.SceneSegment
import com.example.domain.model.SpeechLanguage
import com.example.engine.director.AiDirectorEngine
import com.example.engine.video.LocalSpeechSubtitleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectorAndSubtitleUnitTest {

    private fun sampleReport(): AnalysisReport {
        val scenes = listOf(
            SceneSegment("s0", 1, 0L, 3500L, "Hook", "Hook", 0.85f, 0.82f, 0.55f, 0.25f, true),
            SceneSegment("s1", 2, 3500L, 6000L, "Pause", "Context & Setup", 0.22f, 0.78f, 0.50f, 0.10f, false),
            SceneSegment("s2", 3, 6000L, 11000L, "Insight", "Climax / Core Insight", 0.91f, 0.88f, 0.34f, 0.40f, true)
        )
        val issues = listOf(
            DetectedIssue("i0", "DRAMATIC_PAUSE", 2800L, 3500L, "Meaningful breath", 0.88f, "PRESERVE"),
            DetectedIssue("i1", "DEAD_AIR", 3500L, 5800L, "Accidental empty gap", 0.90f, "CUT"),
            DetectedIssue("i2", "REPEATED_TAKE", 6100L, 7000L, "Uncertain false start", 0.69f, "PRESERVE")
        )
        return AnalysisReport(
            projectId = "p1",
            analyzedAtMs = 1L,
            detectedTopic = "Creator Demo",
            storyStructureSummary = "3 scenes",
            hookSummary = "Strong hook",
            conclusionSummary = "Clean outro",
            overallVideoQuality = 0.82f,
            overallAudioQuality = 0.84f,
            pacingScore = 0.79f,
            hookScore = 0.85f,
            estimatedTimeSavedMs = 2300L,
            scenes = scenes,
            issues = issues
        )
    }

    @Test
    fun `conservative director keeps low confidence takes and dramatic pauses`() {
        val report = sampleReport()
        val bundle = AiDirectorEngine.generatePlan(
            report = report,
            style = ProjectStyle.YOUTUBE_LONGFORM,
            aggressiveness = CutAggressiveness.CONSERVATIVE,
            totalDurationMs = 11000L
        )

        val dramatic = bundle.decisions.first { it.title.contains("Dramatic Pause") }
        assertEquals(DecisionType.KEEP, dramatic.type)
        assertTrue(dramatic.isEnabled)

        val uncertainTake = bundle.decisions.first { it.isConservativeFallback }
        assertEquals(DecisionType.KEEP, uncertainTake.type)
        assertFalse(uncertainTake.isEnabled)

        val deadAir = bundle.decisions.first { it.type == DecisionType.CUT }
        assertEquals(3500L, deadAir.startMs)
        assertEquals(5800L, deadAir.endMs)
    }

    @Test
    fun `buildKeptRanges removes enabled cuts cleanly`() {
        val report = sampleReport()
        val bundle = AiDirectorEngine.generatePlan(
            report = report,
            style = ProjectStyle.REELS_SHORTS,
            aggressiveness = CutAggressiveness.BALANCED,
            totalDurationMs = 11000L
        )
        val kept = AiDirectorEngine.buildKeptRanges(11000L, bundle.decisions)
        assertEquals(2, kept.size)
        assertEquals(0L..3500L, kept[0])
        assertEquals(5800L..11000L, kept[1])
    }

    @Test
    fun `subtitle engine generates bilingual Hindi and Hinglish word timings`() {
        val report = sampleReport()
        val hindiCues = LocalSpeechSubtitleEngine.generateAlignedSubtitles(
            report, SpeechLanguage.HINDI, ProjectStyle.YOUTUBE_LONGFORM
        )
        assertTrue(hindiCues.isNotEmpty())
        assertEquals("hi", hindiCues.first().languageCode)
        assertTrue(hindiCues.first().words.isNotEmpty())

        val hinglishCues = LocalSpeechSubtitleEngine.generateAlignedSubtitles(
            report, SpeechLanguage.HINGLISH, ProjectStyle.REELS_SHORTS
        )
        assertEquals("hi-en", hinglishCues.first().languageCode)
    }
}
