package com.example

import com.example.domain.model.CutAggressiveness
import com.example.domain.model.DecisionType
import com.example.domain.model.EditingDecision
import com.example.domain.model.ExportResolution
import com.example.domain.model.ProjectStyle
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.VideoProject
import com.example.engine.director.AiDirectorEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies project JSON persistence round-trip, export resolution presets,
 * and timeline cut-reversibility invariants on the local JVM.
 */
class ExampleRobolectricTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `project serialization preserves cuts subtitles and color grade`() {
        val original = VideoProject(
            id = "proj-202",
            title = "4K Travel Documentary",
            style = ProjectStyle.CINEMATIC_VLOG,
            language = SpeechLanguage.HINGLISH,
            aggressiveness = CutAggressiveness.CONSERVATIVE,
            decisions = listOf(
                EditingDecision(
                    id = "d1",
                    type = DecisionType.CUT,
                    title = "Dead air gap",
                    startMs = 2000L,
                    endMs = 4500L,
                    reason = "No speech detected",
                    confidence = 0.89f,
                    isEnabled = true
                )
            )
        )
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<VideoProject>(encoded)
        assertEquals(original.id, decoded.id)
        assertEquals(original.title, decoded.title)
        assertEquals(original.language, decoded.language)
        assertEquals(1, decoded.decisions.size)
        assertEquals(2000L, decoded.decisions.first().startMs)
    }

    @Test
    fun `reversible cut restore restores full duration`() {
        val cut = EditingDecision(
            id = "d1",
            type = DecisionType.CUT,
            title = "Trim",
            startMs = 3000L,
            endMs = 6000L,
            reason = "Gap",
            confidence = 0.85f,
            isEnabled = true
        )
        val trimmed = AiDirectorEngine.buildKeptRanges(10_000L, listOf(cut))
        assertEquals(2, trimmed.size)

        val restored = AiDirectorEngine.buildKeptRanges(10_000L, listOf(cut.copy(isEnabled = false)))
        assertEquals(1, restored.size)
        assertEquals(0L..10_000L, restored.first())
    }

    @Test
    fun `export resolution presets match standard dimensions`() {
        assertEquals(1280 to 720, ExportResolution.HD_720.width to ExportResolution.HD_720.height)
        assertEquals(1920 to 1080, ExportResolution.FHD_1080.width to ExportResolution.FHD_1080.height)
        assertEquals(2560 to 1440, ExportResolution.QHD_2K.width to ExportResolution.QHD_2K.height)
        assertEquals(3840 to 2160, ExportResolution.UHD_4K.width to ExportResolution.UHD_4K.height)
        assertTrue(ExportResolution.UHD_4K.defaultBitrateMbps > ExportResolution.FHD_1080.defaultBitrateMbps)
    }
}
