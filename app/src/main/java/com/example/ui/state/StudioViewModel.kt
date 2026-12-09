package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.ZMediaApplication
import com.example.data.local.AiModelEntity
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.StudioPreferences
import com.example.domain.model.AnalysisStage
import com.example.domain.model.AudioMixConfig
import com.example.domain.model.ClipSource
import com.example.domain.model.ColorGradeConfig
import com.example.domain.model.CutAggressiveness
import com.example.domain.model.DecisionType
import com.example.domain.model.DeviceCapabilities
import com.example.domain.model.EditingDecision
import com.example.domain.model.ExportConfig
import com.example.domain.model.ExportResolution
import com.example.domain.model.GraphicTemplateType
import com.example.domain.model.MotionGraphicOverlay
import com.example.domain.model.ProjectStatus
import com.example.domain.model.ProjectStyle
import com.example.domain.model.SfxMarker
import com.example.domain.model.SfxType
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.VideoProject
import com.example.engine.audio.SoundAssetGenerator
import com.example.engine.audio.SoundPreviewPlayer
import com.example.engine.audio.StudioAudioAsset
import com.example.engine.director.AiDirectorEngine
import com.example.engine.export.VideoExportEngine
import com.example.engine.export.VideoExportWorker
import com.example.engine.video.DeviceCapabilityInspector
import com.example.engine.video.LocalSpeechSubtitleEngine
import com.example.engine.video.SampleStudioVideoGenerator
import com.example.engine.video.VideoAnalyzerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class StudioUiState(
    val currentProject: VideoProject? = null,
    val draftTitle: String = "Untitled AI Cut",
    val draftStyle: ProjectStyle = ProjectStyle.YOUTUBE_LONGFORM,
    val draftLanguage: SpeechLanguage = SpeechLanguage.AUTO,
    val draftAggressiveness: CutAggressiveness = CutAggressiveness.BALANCED,
    val analysisStage: AnalysisStage = AnalysisStage.IDLE,
    val analysisLog: String = "",
    val autoEditProgress: Float = 0f,
    val autoEditStepLabel: String = "Preparing Timeline",
    val exportProgress: Int = 0,
    val isExporting: Boolean = false,
    val exportError: String? = null,
    val lastExportSizeBytes: Long = 0L,
    val lastExportDurationMs: Long = 0L,
    val deviceCapabilities: DeviceCapabilities? = null,
    val thermalStatus: String = "Normal",
    val audioAssets: List<StudioAudioAsset> = emptyList(),
    val playingAudioAssetId: String? = null,
    val cacheSizeMb: Float = 0f,
    val statusBanner: String? = null,
    val isGeneratingSample: Boolean = false
)

@UnstableApi
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ZMediaApplication
    private val repo = app.repository
    private val prefsRepo = app.preferencesRepository
    private val workManager = WorkManager.getInstance(application)
    private val soundPreviewPlayer = SoundPreviewPlayer()

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val projects: StateFlow<List<VideoProject>> = repo.projects.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val exportedVideos: StateFlow<List<ExportedVideoEntity>> = repo.exportedVideos.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val aiModels: StateFlow<List<AiModelEntity>> = repo.aiModels.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val preferences: StateFlow<StudioPreferences> = prefsRepo.preferences.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences()
    )

    private var analysisJob: Job? = null

    init {
        refreshDiagnostics()
        viewModelScope.launch {
            val assets = SoundAssetGenerator.ensureBuiltInAssets(app)
            _uiState.update { it.copy(audioAssets = assets) }
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            val caps = DeviceCapabilityInspector.inspect(app)
            val thermal = DeviceCapabilityInspector.getThermalStatusLabel(app)
            val cacheMb = computeCacheSizeMb()
            _uiState.update {
                it.copy(
                    deviceCapabilities = caps,
                    thermalStatus = thermal,
                    cacheSizeMb = cacheMb
                )
            }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun updateDraftConfig(
        title: String = _uiState.value.draftTitle,
        style: ProjectStyle = _uiState.value.draftStyle,
        language: SpeechLanguage = _uiState.value.draftLanguage,
        aggressiveness: CutAggressiveness = _uiState.value.draftAggressiveness
    ) {
        _uiState.update {
            it.copy(
                draftTitle = title,
                draftStyle = style,
                draftLanguage = language,
                draftAggressiveness = aggressiveness
            )
        }
    }

    fun importVideoUris(uris: List<Uri>, onReady: () -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val clips = uris.map { uri ->
                VideoAnalyzerEngine.extractMetadata(app, uri)
            }
            val state = _uiState.value
            val projectTitle = state.draftTitle.ifBlank {
                clips.first().displayName.substringBeforeLast(".")
            }
            val project = VideoProject(
                id = UUID.randomUUID().toString(),
                title = projectTitle,
                style = state.draftStyle,
                language = state.draftLanguage,
                aggressiveness = state.draftAggressiveness,
                status = ProjectStatus.IMPORTED,
                clips = clips,
                exportConfig = ExportConfig(resolution = preferences.value.defaultResolution)
            )
            repo.saveProject(project)
            _uiState.update { it.copy(currentProject = project, statusBanner = "Imported ${clips.size} clip(s) safely") }
            onReady()
        }
    }

    fun generateSampleFootageAndImport(onReady: () -> Unit) {
        if (_uiState.value.isGeneratingSample) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingSample = true) }
            try {
                val uri = SampleStudioVideoGenerator.createDemoFootage(app)
                val clip = VideoAnalyzerEngine.extractMetadata(app, uri)
                val state = _uiState.value
                val project = VideoProject(
                    id = UUID.randomUUID().toString(),
                    title = state.draftTitle.ifBlank { "Z Studio Demo Take" },
                    style = state.draftStyle,
                    language = state.draftLanguage,
                    aggressiveness = state.draftAggressiveness,
                    status = ProjectStatus.IMPORTED,
                    clips = listOf(clip),
                    exportConfig = ExportConfig(resolution = preferences.value.defaultResolution)
                )
                repo.saveProject(project)
                _uiState.update {
                    it.copy(
                        currentProject = project,
                        isGeneratingSample = false,
                        statusBanner = "Generated local H.264/AAC studio footage"
                    )
                }
                onReady()
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isGeneratingSample = false, statusBanner = "Sample error: ${t.message}")
                }
            }
        }
    }

    fun openProject(project: VideoProject, onOpened: () -> Unit) {
        _uiState.update { it.copy(currentProject = project) }
        onOpened()
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repo.deleteProject(projectId)
            File(app.filesDir, "projects/$projectId").deleteRecursively()
            if (_uiState.value.currentProject?.id == projectId) {
                _uiState.update { it.copy(currentProject = null) }
            }
            refreshDiagnostics()
        }
    }

    fun startDeepAnalysis(onComplete: () -> Unit) {
        val project = _uiState.value.currentProject ?: return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisStage = AnalysisStage.METADATA,
                    analysisLog = "Starting deep AI inspection..."
                )
            }
            val analyzing = project.copy(status = ProjectStatus.ANALYZING)
            repo.saveProject(analyzing)

            val report = VideoAnalyzerEngine.analyzeProject(
                context = app,
                projectId = project.id,
                clips = project.clips,
                style = project.style,
                language = project.language,
                aggressiveness = project.aggressiveness
            ) { stage, log ->
                _uiState.update { it.copy(analysisStage = stage, analysisLog = log) }
            }

            val planBundle = AiDirectorEngine.generatePlan(
                report = report,
                style = project.style,
                aggressiveness = project.aggressiveness,
                totalDurationMs = project.totalRawDurationMs
            )

            val subtitles = LocalSpeechSubtitleEngine.generateAlignedSubtitles(
                report = report,
                language = project.language,
                style = project.style
            )

            val updated = analyzing.copy(
                status = ProjectStatus.PLANNED,
                analysisReport = report,
                decisions = planBundle.decisions,
                graphics = planBundle.graphics,
                audioMix = planBundle.audioMix,
                colorGrade = planBundle.colorGrade,
                subtitles = subtitles
            )
            repo.saveProject(updated)
            _uiState.update { it.copy(currentProject = updated) }
            refreshDiagnostics()
            delay(350L)
            onComplete()
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        _uiState.update { it.copy(analysisStage = AnalysisStage.IDLE, analysisLog = "Analysis paused") }
    }

    fun toggleDecision(decisionId: String) {
        updateCurrentProject { project ->
            val updatedDecisions = project.decisions.map { d ->
                if (d.id == decisionId) d.copy(isEnabled = !d.isEnabled) else d
            }
            project.copy(decisions = updatedDecisions)
        }
    }

    fun applyAllSafeEdits(onComplete: () -> Unit) {
        val project = _uiState.value.currentProject ?: return
        viewModelScope.launch {
            val steps = listOf(
                0.22f to "Applying reversible smart cuts & pacing...",
                0.48f to "Syncing multilingual word-timed subtitles...",
                0.72f to "Compositing contextual motion graphics...",
                0.91f to "Balancing voice-priority ducking & color grade...",
                1.0f to "Timeline ready in studio"
            )
            for ((p, label) in steps) {
                _uiState.update { it.copy(autoEditProgress = p, autoEditStepLabel = label) }
                delay(240L)
            }
            val updated = project.copy(status = ProjectStatus.EDITING)
            repo.saveProject(updated)
            _uiState.update { it.copy(currentProject = updated) }
            onComplete()
        }
    }

    fun addManualCutSplit(atMs: Long) {
        updateCurrentProject { project ->
            val cut = EditingDecision(
                id = UUID.randomUUID().toString(),
                type = DecisionType.CUT,
                title = "Manual Trim Segment",
                startMs = atMs.coerceAtLeast(0L),
                endMs = (atMs + 1000L).coerceAtMost(project.totalRawDurationMs),
                reason = "User-inserted timeline cut (reversible).",
                confidence = 1.0f,
                isEnabled = true
            )
            project.copy(decisions = (project.decisions + cut).sortedBy { it.startMs })
        }
    }

    fun updateSubtitleCue(cue: SubtitleCue) {
        updateCurrentProject { project ->
            val words = LocalSpeechSubtitleEngine.tokenizeWithTimings(cue.text, cue.startMs, cue.endMs)
            val normalized = cue.copy(words = words)
            val list = if (project.subtitles.any { it.id == cue.id }) {
                project.subtitles.map { if (it.id == cue.id) normalized else it }
            } else {
                (project.subtitles + normalized).sortedBy { it.startMs }
            }
            project.copy(subtitles = list)
        }
    }

    fun updateSubtitleStyle(style: SubtitleStyleConfig) {
        updateCurrentProject { it.copy(subtitleStyle = style) }
    }

    fun addOrUpdateGraphic(graphic: MotionGraphicOverlay) {
        updateCurrentProject { project ->
            val list = if (project.graphics.any { it.id == graphic.id }) {
                project.graphics.map { if (it.id == graphic.id) graphic else it }
            } else {
                (project.graphics + graphic).sortedBy { it.startMs }
            }
            project.copy(graphics = list)
        }
    }

    fun addGraphicFromTemplate(template: GraphicTemplateType, atMs: Long) {
        val dur = (_uiState.value.currentProject?.totalRawDurationMs ?: 10_000L)
        val g = MotionGraphicOverlay(
            id = UUID.randomUUID().toString(),
            template = template,
            titleText = template.label.uppercase(),
            subtitleText = "Z Media Studio Overlay",
            startMs = atMs.coerceIn(0L, (dur - 1500L).coerceAtLeast(0L)),
            endMs = (atMs + 2800L).coerceAtMost(dur),
            reason = "Added from Motion Graphics Studio"
        )
        addOrUpdateGraphic(g)
        _uiState.update { it.copy(statusBanner = "Added ${template.label} to timeline") }
    }

    fun updateAudioMix(mix: AudioMixConfig) {
        updateCurrentProject { it.copy(audioMix = mix) }
    }

    fun addSfxMarker(type: SfxType, atMs: Long) {
        updateCurrentProject { project ->
            val marker = SfxMarker(
                id = UUID.randomUUID().toString(),
                type = type,
                timestampMs = atMs,
                reason = "Placed in Audio Studio"
            )
            project.copy(
                audioMix = project.audioMix.copy(
                    sfxMarkers = (project.audioMix.sfxMarkers + marker).sortedBy { it.timestampMs }
                )
            )
        }
    }

    fun updateColorGrade(grade: ColorGradeConfig) {
        updateCurrentProject { it.copy(colorGrade = grade) }
    }

    fun updateExportConfig(config: ExportConfig) {
        updateCurrentProject { it.copy(exportConfig = config) }
    }

    fun toggleAudioPreview(asset: StudioAudioAsset) {
        val playing = soundPreviewPlayer.togglePlay(asset.id, asset.filePath) {
            _uiState.update { it.copy(playingAudioAssetId = null) }
        }
        _uiState.update { it.copy(playingAudioAssetId = if (playing) asset.id else null) }
    }

    fun stopAudioPreview() {
        soundPreviewPlayer.stop()
        _uiState.update { it.copy(playingAudioAssetId = null) }
    }

    fun startExport() {
        val project = _uiState.value.currentProject ?: return
        _uiState.update {
            it.copy(
                isExporting = true,
                exportProgress = 0,
                exportError = null
            )
        }

        viewModelScope.launch {
            repo.saveProject(project)
            val request = OneTimeWorkRequestBuilder<VideoExportWorker>()
                .setInputData(workDataOf(VideoExportWorker.KEY_PROJECT_ID to project.id))
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()

            workManager.enqueueUniqueWork(
                "export_${project.id}",
                ExistingWorkPolicy.REPLACE,
                request
            )

            workManager.getWorkInfoByIdFlow(request.id).collect { info ->
                if (info == null) return@collect
                val pct = info.progress.getInt(VideoExportWorker.KEY_PROGRESS, _uiState.value.exportProgress)
                when (info.state) {
                    WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED -> {
                        _uiState.update { it.copy(exportProgress = pct) }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        val path = info.outputData.getString(VideoExportWorker.KEY_OUTPUT_PATH)
                        val size = info.outputData.getLong(VideoExportWorker.KEY_FILE_SIZE, 0L)
                        val dur = info.outputData.getLong(VideoExportWorker.KEY_DURATION_MS, project.totalRawDurationMs)
                        val refreshed = repo.getProject(project.id) ?: project.copy(
                            status = ProjectStatus.EXPORTED,
                            lastExportPath = path
                        )
                        _uiState.update {
                            it.copy(
                                currentProject = refreshed,
                                isExporting = false,
                                exportProgress = 100,
                                lastExportSizeBytes = size,
                                lastExportDurationMs = dur,
                                statusBanner = "MP4 rendered successfully!"
                            )
                        }
                        refreshDiagnostics()
                    }
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        val err = info.outputData.getString(VideoExportWorker.KEY_ERROR) ?: "Export interrupted"
                        _uiState.update {
                            it.copy(
                                isExporting = false,
                                exportError = err
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    fun saveLatestExportToGallery() {
        val path = _uiState.value.currentProject?.lastExportPath ?: return
        val title = _uiState.value.currentProject?.title ?: "ZMediaExport"
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) {
                _uiState.update { it.copy(statusBanner = "Export file not found on disk") }
                return@launch
            }
            val uri = VideoExportEngine.saveToDeviceGallery(app, file, "${title}_ZMedia")
            _uiState.update {
                it.copy(
                    statusBanner = if (uri != null) "Saved MP4 to Movies/ZMediaEditor" else "Could not write to MediaStore"
                )
            }
        }
    }

    fun toggleModelDownload(model: AiModelEntity) {
        viewModelScope.launch {
            val next = if (!model.isDownloaded) {
                model.copy(isDownloaded = true, isActive = true)
            } else {
                model.copy(isActive = !model.isActive)
            }
            repo.toggleModelState(next)
        }
    }

    fun updateSettings(
        defaultResolution: ExportResolution,
        hwAccel: Boolean,
        lowMem: Boolean,
        thermal: Boolean,
        cloudConsent: Boolean,
        offlineOnly: Boolean
    ) {
        viewModelScope.launch {
            prefsRepo.updateSettings(defaultResolution, hwAccel, lowMem, thermal, cloudConsent, offlineOnly)
            _uiState.update { it.copy(statusBanner = "Studio preferences saved") }
        }
    }

    fun cleanTemporaryCache() {
        viewModelScope.launch(Dispatchers.IO) {
            app.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            File(app.filesDir, "demo_media").deleteRecursively()
            refreshDiagnostics()
            _uiState.update { it.copy(statusBanner = "Temporary cache cleaned safely (projects preserved)") }
        }
    }

    private fun updateCurrentProject(transform: (VideoProject) -> VideoProject) {
        val current = _uiState.value.currentProject ?: return
        val next = transform(current)
        _uiState.update { it.copy(currentProject = next) }
        viewModelScope.launch { repo.saveProject(next) }
    }

    private suspend fun computeCacheSizeMb(): Float = withContext(Dispatchers.IO) {
        val bytes = dirSize(app.cacheDir) + dirSize(File(app.filesDir, "demo_media"))
        bytes / (1024f * 1024f)
    }

    private fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    override fun onCleared() {
        soundPreviewPlayer.stop()
        super.onCleared()
    }
}
