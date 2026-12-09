package com.example

import android.app.Application
import com.example.data.local.StudioPreferencesRepository
import com.example.data.local.StudioRepository
import com.example.data.local.ZMediaDatabase
import com.example.engine.audio.SoundAssetGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ZMediaApplication : Application() {

    val database by lazy { ZMediaDatabase.getInstance(this) }
    val repository by lazy { StudioRepository(database) }
    val preferencesRepository by lazy { StudioPreferencesRepository(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.seedDefaultModelsIfNeeded()
            SoundAssetGenerator.ensureBuiltInAssets(this@ZMediaApplication)
        }
    }
}
