package com.example.engine.export

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.StudioRepository
import com.example.data.local.ZMediaDatabase
import com.example.domain.model.ProjectStatus
import java.util.UUID

@UnstableApi
class VideoExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val projectId = inputData.getString(KEY_PROJECT_ID) ?: return Result.failure()
        val repo = StudioRepository(ZMediaDatabase.getInstance(applicationContext))
        val project = repo.getProject(projectId) ?: return Result.failure()

        ensureChannel()
        setForeground(createForegroundInfo(0))

        return try {
            repo.saveProject(project.copy(status = ProjectStatus.EXPORTING))
            val outcome = VideoExportEngine.exportProject(applicationContext, project) { pct ->
                setProgressAsync(workDataOf(KEY_PROGRESS to pct))
            }

            repo.recordExport(
                ExportedVideoEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = project.id,
                    title = project.title,
                    filePath = outcome.outputFile.absolutePath,
                    resolutionLabel = project.exportConfig.resolution.label,
                    codecMime = outcome.codecMime,
                    fileSizeBytes = outcome.fileSizeBytes,
                    durationMs = outcome.durationMs,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            repo.saveProject(
                project.copy(
                    status = ProjectStatus.EXPORTED,
                    lastExportPath = outcome.outputFile.absolutePath
                )
            )

            Result.success(
                workDataOf(
                    KEY_OUTPUT_PATH to outcome.outputFile.absolutePath,
                    KEY_FILE_SIZE to outcome.fileSizeBytes,
                    KEY_DURATION_MS to outcome.durationMs
                )
            )
        } catch (t: Throwable) {
            repo.saveProject(project.copy(status = ProjectStatus.EDITING))
            Result.failure(workDataOf(KEY_ERROR to (t.message ?: "Export failed")))
        }
    }

    private fun createForegroundInfo(progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Z Media Editor Rendering MP4")
            .setContentText("Applying AI cuts, color & overlays ($progress%)")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setProgress(100, progress, progress == 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIF_ID, notification)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.export_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_FILE_SIZE = "file_size"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_ERROR = "error"
        private const val CHANNEL_ID = "z_media_export_channel"
        private const val NOTIF_ID = 4201
    }
}
