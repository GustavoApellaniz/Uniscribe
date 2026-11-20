package com.uniscribe.app.config

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Values coming from Remote Config (keys and defaults: docs/ai-contract.md). */
data class AppSettings(
    val model: String = DEFAULT_MODEL,
    val maxRecordingMinutes: Int = DEFAULT_MAX_MINUTES,
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        const val DEFAULT_MAX_MINUTES = 60
        const val KEY_MODEL = "gemini_model"
        const val KEY_MAX_MINUTES = "max_recording_minutes"

        /** Inline upload limit: more than this does not fit in one request. */
        const val HARD_MAX_MINUTES = 60
    }
}

interface AppConfig {
    /** Never throws: falls back to defaults when Remote Config is unreachable. */
    suspend fun load(): AppSettings
}

class RemoteAppConfig : AppConfig {
    private val remoteConfig by lazy {
        Firebase.remoteConfig.also { rc ->
            rc.setConfigSettingsAsync(remoteConfigSettings { minimumFetchIntervalInSeconds = 3600 })
            rc.setDefaultsAsync(
                mapOf(
                    AppSettings.KEY_MODEL to AppSettings.DEFAULT_MODEL,
                    AppSettings.KEY_MAX_MINUTES to AppSettings.DEFAULT_MAX_MINUTES.toLong(),
                ),
            )
        }
    }

    override suspend fun load(): AppSettings = try {
        withTimeoutOrNull(FETCH_TIMEOUT_MS) { remoteConfig.fetchAndActivate().await() }
        val model = remoteConfig.getString(AppSettings.KEY_MODEL).ifBlank { AppSettings.DEFAULT_MODEL }
        val minutes = remoteConfig.getLong(AppSettings.KEY_MAX_MINUTES).toInt()
            .takeIf { it > 0 } ?: AppSettings.DEFAULT_MAX_MINUTES
        AppSettings(model, minutes.coerceAtMost(AppSettings.HARD_MAX_MINUTES))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppSettings()
    }

    private companion object {
        const val FETCH_TIMEOUT_MS = 5_000L
    }
}
