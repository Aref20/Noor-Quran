package com.example

import android.app.Application
import com.example.audio.QuranAudioController
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.NoorDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranDatasetSeeder
import com.example.data.remote.AlQuranApi
import com.example.notifications.ReminderScheduler

class AppContainer(application: Application) {
    val database: NoorDatabase = NoorDatabase.getInstance(application)
    val dao = database.quranDao()
    val preferencesRepository = PreferencesRepository(application)
    val okHttpClient = AlQuranApi.createOkHttpClient()
    val alQuranApi = AlQuranApi.create(okHttpClient)
    val datasetSeeder = QuranDatasetSeeder(application, database)
    val audioController = QuranAudioController(application, dao, okHttpClient)
    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(application, dao, preferencesRepository)
    }
}

class NoorQuranApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.ensureChannel(this)
    }
}
