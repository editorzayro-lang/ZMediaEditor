package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.model.ExportResolution
import com.example.domain.model.ProjectStatus
import com.example.domain.model.VideoProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.studioDataStore by preferencesDataStore(name = "z_media_studio_prefs")

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val status: String,
    val durationMs: Long,
    val updatedAtMs: Long,
    val createdAtMs: Long,
    val projectJson: String
)

@Entity(tableName = "exported_videos")
data class ExportedVideoEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val filePath: String,
    val resolutionLabel: String,
    val codecMime: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val createdAtMs: Long
)

@Entity(tableName = "ai_models")
data class AiModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val sizeMb: Int,
    val isDownloaded: Boolean,
    val isActive: Boolean,
    val description: String
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExportedVideoDao {
    @Query("SELECT * FROM exported_videos ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ExportedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExportedVideoEntity)

    @Query("DELETE FROM exported_videos WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AiModelDao {
    @Query("SELECT * FROM ai_models ORDER BY sizeMb ASC")
    fun observeAll(): Flow<List<AiModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(models: List<AiModelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(model: AiModelEntity)
}

@Database(
    entities = [ProjectEntity::class, ExportedVideoEntity::class, AiModelEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ZMediaDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun exportedVideoDao(): ExportedVideoDao
    abstract fun aiModelDao(): AiModelDao

    companion object {
        @Volatile
        private var INSTANCE: ZMediaDatabase? = null

        fun getInstance(context: Context): ZMediaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZMediaDatabase::class.java,
                    "z_media_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

data class StudioPreferences(
    val onboardingCompleted: Boolean = false,
    val defaultResolution: ExportResolution = ExportResolution.FHD_1080,
    val hardwareAcceleration: Boolean = true,
    val lowMemorySafeMode: Boolean = false,
    val thermalProtection: Boolean = true,
    val optionalCloudConsent: Boolean = false,
    val offlineModeOnly: Boolean = true
)

class StudioPreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DEFAULT_RES = stringPreferencesKey("default_res")
        val HW_ACCEL = booleanPreferencesKey("hw_accel")
        val LOW_MEM = booleanPreferencesKey("low_mem")
        val THERMAL = booleanPreferencesKey("thermal_protect")
        val CLOUD_CONSENT = booleanPreferencesKey("cloud_consent")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
    }

    val preferences: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        val resName = prefs[Keys.DEFAULT_RES] ?: ExportResolution.FHD_1080.name
        val res = runCatching { ExportResolution.valueOf(resName) }.getOrDefault(ExportResolution.FHD_1080)
        StudioPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            defaultResolution = res,
            hardwareAcceleration = prefs[Keys.HW_ACCEL] ?: true,
            lowMemorySafeMode = prefs[Keys.LOW_MEM] ?: false,
            thermalProtection = prefs[Keys.THERMAL] ?: true,
            optionalCloudConsent = prefs[Keys.CLOUD_CONSENT] ?: false,
            offlineModeOnly = prefs[Keys.OFFLINE_ONLY] ?: true
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.studioDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun updateSettings(
        defaultResolution: ExportResolution,
        hwAccel: Boolean,
        lowMem: Boolean,
        thermal: Boolean,
        cloudConsent: Boolean,
        offlineOnly: Boolean
    ) {
        context.studioDataStore.edit {
            it[Keys.DEFAULT_RES] = defaultResolution.name
            it[Keys.HW_ACCEL] = hwAccel
            it[Keys.LOW_MEM] = lowMem
            it[Keys.THERMAL] = thermal
            it[Keys.CLOUD_CONSENT] = cloudConsent
            it[Keys.OFFLINE_ONLY] = offlineOnly
        }
    }
}

class StudioRepository(
    private val db: ZMediaDatabase
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val projects: Flow<List<VideoProject>> = db.projectDao().observeAll().map { rows ->
        rows.mapNotNull { row ->
            runCatching { json.decodeFromString<VideoProject>(row.projectJson) }.getOrNull()
        }
    }

    val exportedVideos: Flow<List<ExportedVideoEntity>> = db.exportedVideoDao().observeAll()

    val aiModels: Flow<List<AiModelEntity>> = db.aiModelDao().observeAll()

    suspend fun seedDefaultModelsIfNeeded() {
        val defaults = listOf(
            AiModelEntity(
                id = "whisper_tiny_int8",
                name = "Whisper Tiny (Multilingual INT8)",
                category = "Speech & Subtitles",
                sizeMb = 42,
                isDownloaded = true,
                isActive = true,
                description = "Bundled fast offline transcription for English, Hindi & Hinglish."
            ),
            AiModelEntity(
                id = "whisper_base_onnx",
                name = "Whisper Base (High-Accuracy ONNX)",
                category = "Speech & Subtitles",
                sizeMb = 148,
                isDownloaded = false,
                isActive = false,
                description = "Higher accuracy bilingual speech model; requires 4GB+ RAM."
            ),
            AiModelEntity(
                id = "vad_silero_tflite",
                name = "Silero VAD + Pause Classifier",
                category = "Audio Intelligence",
                sizeMb = 4,
                isDownloaded = true,
                isActive = true,
                description = "Bundled voice activity & dramatic pause detector."
            ),
            AiModelEntity(
                id = "scene_cv_mobilenet",
                name = "Scene & Sharpness Analyzer",
                category = "Computer Vision",
                sizeMb = 14,
                isDownloaded = true,
                isActive = true,
                description = "Bundled shot boundary, exposure & camera motion estimator."
            ),
            AiModelEntity(
                id = "realesrgan_lite_4x",
                name = "Detail Enhancer Lite (Optional)",
                category = "4K Enhancement",
                sizeMb = 68,
                isDownloaded = false,
                isActive = false,
                description = "Optional detail sharpener for midrange/flagship NPUs."
            )
        )
        db.aiModelDao().upsertAll(defaults)
    }

    suspend fun saveProject(project: VideoProject) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        db.projectDao().upsert(
            ProjectEntity(
                id = updated.id,
                title = updated.title,
                status = updated.status.name,
                durationMs = updated.totalRawDurationMs,
                updatedAtMs = updated.updatedAtMs,
                createdAtMs = updated.createdAtMs,
                projectJson = json.encodeToString(updated)
            )
        )
    }

    suspend fun getProject(id: String): VideoProject? {
        val row = db.projectDao().getById(id) ?: return null
        return runCatching { json.decodeFromString<VideoProject>(row.projectJson) }.getOrNull()
    }

    suspend fun deleteProject(id: String) {
        db.projectDao().deleteById(id)
    }

    suspend fun recordExport(entity: ExportedVideoEntity) {
        db.exportedVideoDao().insert(entity)
    }

    suspend fun deleteExport(id: String) {
        db.exportedVideoDao().deleteById(id)
    }

    suspend fun toggleModelState(model: AiModelEntity) {
        db.aiModelDao().upsert(model)
    }
}
