package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.ProjectStatus
import com.example.ui.navigation.StudioRoute
import com.example.ui.screens.AnalysisReportScreen
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.AssetLibraryScreen
import com.example.ui.screens.AudioMusicEditorScreen
import com.example.ui.screens.AutoEditProgressScreen
import com.example.ui.screens.ColorGradingScreen
import com.example.ui.screens.EditingPlanScreen
import com.example.ui.screens.ExportSettingsScreen
import com.example.ui.screens.FinalVideoScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MediaAnalysisScreen
import com.example.ui.screens.MotionGraphicsEditorScreen
import com.example.ui.screens.NewProjectScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProjectHistoryScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubtitleEditorScreen
import com.example.ui.screens.TimelineEditorScreen
import com.example.ui.screens.VideoImportScreen
import com.example.ui.screens.VideoPreviewScreen
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.ZMediaEditorTheme

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZMediaEditorTheme {
                ZMediaStudioRoot()
            }
        }
    }
}

@UnstableApi
@Composable
fun ZMediaStudioRoot(
    viewModel: StudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val exports by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val aiModels by viewModel.aiModels.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    Scaffold(
        containerColor = StudioObsidian,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = StudioSurfaceElevated,
                    contentColor = TextPrimary,
                    actionColor = ElectricCyan
                )
            }
        }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            NavHost(
                navController = navController,
                startDestination = StudioRoute.Splash
            ) {
                composable<StudioRoute.Splash> {
                    SplashScreen(
                        onboardingCompleted = preferences.onboardingCompleted,
                        onDone = { onboarded ->
                            navController.navigate(if (onboarded) StudioRoute.Home else StudioRoute.Onboarding) {
                                popUpTo(StudioRoute.Splash) { inclusive = true }
                            }
                        }
                    )
                }

                composable<StudioRoute.Onboarding> {
                    OnboardingScreen(
                        onFinish = {
                            viewModel.completeOnboarding()
                            navController.navigate(StudioRoute.Home) {
                                popUpTo(StudioRoute.Onboarding) { inclusive = true }
                            }
                        }
                    )
                }

                composable<StudioRoute.Home> {
                    HomeDashboardScreen(
                        projects = projects,
                        exports = exports,
                        capabilities = uiState.deviceCapabilities,
                        onCreateAiVideo = { navController.navigate(StudioRoute.NewProject) },
                        onImportRawVideo = { navController.navigate(StudioRoute.VideoImport) },
                        onOpenProjects = { navController.navigate(StudioRoute.ProjectHistory) },
                        onOpenMotionGraphics = { navController.navigate(StudioRoute.AssetLibrary(0)) },
                        onOpenMusicLibrary = { navController.navigate(StudioRoute.AssetLibrary(1)) },
                        onOpenExportedVideos = { navController.navigate(StudioRoute.AssetLibrary(3)) },
                        onOpenSettings = { navController.navigate(StudioRoute.AppSettings) },
                        onResumeProject = { proj ->
                            viewModel.openProject(proj) {
                                val dest = when (proj.status) {
                                    ProjectStatus.IMPORTED -> StudioRoute.MediaAnalysis
                                    ProjectStatus.ANALYZED, ProjectStatus.PLANNED -> StudioRoute.AnalysisReport
                                    ProjectStatus.EXPORTED -> StudioRoute.FinalVideo
                                    else -> StudioRoute.VideoPreview
                                }
                                navController.navigate(dest)
                            }
                        }
                    )
                }

                composable<StudioRoute.NewProject> {
                    NewProjectScreen(
                        draftTitle = uiState.draftTitle,
                        draftStyle = uiState.draftStyle,
                        draftLanguage = uiState.draftLanguage,
                        draftAggressiveness = uiState.draftAggressiveness,
                        onUpdateDraft = { t, s, l, a -> viewModel.updateDraftConfig(t, s, l, a) },
                        onProceedToImport = { navController.navigate(StudioRoute.VideoImport) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.VideoImport> {
                    VideoImportScreen(
                        currentProject = uiState.currentProject,
                        isGeneratingSample = uiState.isGeneratingSample,
                        onImportUris = { uris -> viewModel.importVideoUris(uris) {} },
                        onGenerateSampleFootage = { viewModel.generateSampleFootageAndImport {} },
                        onStartAnalysis = {
                            navController.navigate(StudioRoute.MediaAnalysis)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.MediaAnalysis> {
                    MediaAnalysisScreen(
                        stage = uiState.analysisStage,
                        log = uiState.analysisLog,
                        onBeginIfIdle = {
                            viewModel.startDeepAnalysis {
                                navController.navigate(StudioRoute.AnalysisReport) {
                                    popUpTo(StudioRoute.MediaAnalysis) { inclusive = true }
                                }
                            }
                        },
                        onCancel = {
                            viewModel.cancelAnalysis()
                            navController.popBackStack()
                        }
                    )
                }

                composable<StudioRoute.AnalysisReport> {
                    AnalysisReportScreen(
                        project = uiState.currentProject,
                        onOpenEditingPlan = { navController.navigate(StudioRoute.EditingPlan) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.EditingPlan> {
                    EditingPlanScreen(
                        project = uiState.currentProject,
                        onToggleDecision = viewModel::toggleDecision,
                        onApplyPlan = { navController.navigate(StudioRoute.AutoEditProgress) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.AutoEditProgress> {
                    AutoEditProgressScreen(
                        progress = uiState.autoEditProgress,
                        stepLabel = uiState.autoEditStepLabel,
                        onRunAutoEdit = {
                            viewModel.applyAllSafeEdits {
                                navController.navigate(StudioRoute.VideoPreview) {
                                    popUpTo(StudioRoute.AutoEditProgress) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable<StudioRoute.VideoPreview> {
                    VideoPreviewScreen(
                        project = uiState.currentProject,
                        onOpenTimeline = { navController.navigate(StudioRoute.MultiTrackTimeline) },
                        onOpenSubtitles = { navController.navigate(StudioRoute.SubtitleEditor) },
                        onOpenMotionGraphics = { navController.navigate(StudioRoute.MotionGraphicsEditor) },
                        onOpenAudioMusic = { navController.navigate(StudioRoute.AudioMusicEditor) },
                        onOpenColorGrading = { navController.navigate(StudioRoute.ColorGrading) },
                        onOpenExportSettings = { navController.navigate(StudioRoute.ExportSettings) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.MultiTrackTimeline> {
                    TimelineEditorScreen(
                        project = uiState.currentProject,
                        onToggleDecision = viewModel::toggleDecision,
                        onAddManualCut = viewModel::addManualCutSplit,
                        onOpenSubtitles = { navController.navigate(StudioRoute.SubtitleEditor) },
                        onOpenMotionGraphics = { navController.navigate(StudioRoute.MotionGraphicsEditor) },
                        onOpenAudioMusic = { navController.navigate(StudioRoute.AudioMusicEditor) },
                        onOpenColorGrading = { navController.navigate(StudioRoute.ColorGrading) },
                        onOpenExportSettings = { navController.navigate(StudioRoute.ExportSettings) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.SubtitleEditor> {
                    SubtitleEditorScreen(
                        project = uiState.currentProject,
                        onUpdateCue = viewModel::updateSubtitleCue,
                        onUpdateStyle = viewModel::updateSubtitleStyle,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.MotionGraphicsEditor> {
                    MotionGraphicsEditorScreen(
                        project = uiState.currentProject,
                        onAddOrUpdateGraphic = viewModel::addOrUpdateGraphic,
                        onAddFromTemplate = viewModel::addGraphicFromTemplate,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.AudioMusicEditor> {
                    AudioMusicEditorScreen(
                        project = uiState.currentProject,
                        audioAssets = uiState.audioAssets,
                        playingAssetId = uiState.playingAudioAssetId,
                        onTogglePreview = viewModel::toggleAudioPreview,
                        onUpdateMix = viewModel::updateAudioMix,
                        onAddSfx = viewModel::addSfxMarker,
                        onBack = {
                            viewModel.stopAudioPreview()
                            navController.popBackStack()
                        }
                    )
                }

                composable<StudioRoute.ColorGrading> {
                    ColorGradingScreen(
                        project = uiState.currentProject,
                        onUpdateGrade = viewModel::updateColorGrade,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.ExportSettings> {
                    ExportSettingsScreen(
                        project = uiState.currentProject,
                        capabilities = uiState.deviceCapabilities,
                        thermalStatus = uiState.thermalStatus,
                        onUpdateExportConfig = viewModel::updateExportConfig,
                        onStartExport = {
                            viewModel.startExport()
                            navController.navigate(StudioRoute.FinalVideo)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.FinalVideo> {
                    FinalVideoScreen(
                        project = uiState.currentProject,
                        isExporting = uiState.isExporting,
                        exportProgress = uiState.exportProgress,
                        exportError = uiState.exportError,
                        lastSizeBytes = uiState.lastExportSizeBytes,
                        lastDurationMs = uiState.lastExportDurationMs,
                        onSaveToGallery = viewModel::saveLatestExportToGallery,
                        onBackHome = {
                            navController.navigate(StudioRoute.Home) {
                                popUpTo(StudioRoute.Home) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.ProjectHistory> {
                    ProjectHistoryScreen(
                        projects = projects,
                        onOpenProject = { proj ->
                            viewModel.openProject(proj) {
                                navController.navigate(StudioRoute.VideoPreview)
                            }
                        },
                        onDeleteProject = viewModel::deleteProject,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<StudioRoute.AssetLibrary> { backStackEntry ->
                    val route = backStackEntry.toRoute<StudioRoute.AssetLibrary>()
                    AssetLibraryScreen(
                        initialTab = route.initialTab,
                        audioAssets = uiState.audioAssets,
                        playingAssetId = uiState.playingAudioAssetId,
                        exportedVideos = exports,
                        onToggleAudio = viewModel::toggleAudioPreview,
                        onBack = {
                            viewModel.stopAudioPreview()
                            navController.popBackStack()
                        }
                    )
                }

                composable<StudioRoute.AppSettings> {
                    AppSettingsScreen(
                        capabilities = uiState.deviceCapabilities,
                        thermalStatus = uiState.thermalStatus,
                        cacheSizeMb = uiState.cacheSizeMb,
                        aiModels = aiModels,
                        preferences = preferences,
                        onToggleModel = viewModel::toggleModelDownload,
                        onUpdatePrefs = viewModel::updateSettings,
                        onCleanCache = viewModel::cleanTemporaryCache,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
