package com.uniscribe.app

import android.app.Application
import androidx.room.Room
import com.google.firebase.FirebaseApp
import com.uniscribe.app.ai.FirebaseTranscriptionRepository
import com.uniscribe.app.ai.TranscriptionRepository
import com.uniscribe.app.audio.AndroidRecordingController
import com.uniscribe.app.audio.RecordingController
import com.uniscribe.app.config.AppConfig
import com.uniscribe.app.config.RemoteAppConfig
import com.uniscribe.app.data.AppDatabase
import com.uniscribe.app.data.HistoryRepository
import com.uniscribe.app.data.RoomHistoryRepository
import com.uniscribe.app.data.SharedUserPreferences
import com.uniscribe.app.data.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container (small app; no DI framework needed). */
class AppContainer(application: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val config: AppConfig = RemoteAppConfig()
    val transcription: TranscriptionRepository = FirebaseTranscriptionRepository(config)
    val preferences: UserPreferences = SharedUserPreferences(application)
    val recordingController: RecordingController = AndroidRecordingController(application, appScope)

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(application, AppDatabase::class.java, "uniscribe.db").build()
    }
    val history: HistoryRepository by lazy { RoomHistoryRepository(database.historyDao()) }
}

class UniScribeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        AppCheckSetup.install()
        container = AppContainer(this)
    }
}
