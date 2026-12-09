package com.example.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes for all 20 Z Media Editor screens.
 */
sealed interface StudioRoute {
    @Serializable data object Splash : StudioRoute
    @Serializable data object Onboarding : StudioRoute
    @Serializable data object Home : StudioRoute
    @Serializable data object NewProject : StudioRoute
    @Serializable data object VideoImport : StudioRoute
    @Serializable data object MediaAnalysis : StudioRoute
    @Serializable data object AnalysisReport : StudioRoute
    @Serializable data object EditingPlan : StudioRoute
    @Serializable data object AutoEditProgress : StudioRoute
    @Serializable data object VideoPreview : StudioRoute
    @Serializable data object MultiTrackTimeline : StudioRoute
    @Serializable data object SubtitleEditor : StudioRoute
    @Serializable data object MotionGraphicsEditor : StudioRoute
    @Serializable data object AudioMusicEditor : StudioRoute
    @Serializable data object ColorGrading : StudioRoute
    @Serializable data object ExportSettings : StudioRoute
    @Serializable data object FinalVideo : StudioRoute
    @Serializable data object ProjectHistory : StudioRoute
    @Serializable data class AssetLibrary(val initialTab: Int = 0) : StudioRoute
    @Serializable data object AppSettings : StudioRoute
}
