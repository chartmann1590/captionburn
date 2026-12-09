package com.charlesh.captionburn.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.charlesh.captionburn.data.transcription.TranscriptionLanguages
import com.charlesh.captionburn.ui.onboarding.WhisperModelChoice
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "captionburn_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val ctx: Context,
) {
    private val ds = ctx.dataStore

    val installedModel: Flow<WhisperModelChoice?> = ds.data.map { prefs ->
        prefs[KEY_INSTALLED_MODEL]?.let { runCatching { WhisperModelChoice.valueOf(it) }.getOrNull() }
    }

    val wifiOnlyDownloads: Flow<Boolean> = ds.data.map { it[KEY_WIFI_ONLY] ?: true }

    val onboardingComplete: Flow<Boolean> = ds.data.map { it[KEY_ONBOARDED] ?: false }

    val telemetryEnabled: Flow<Boolean> = ds.data.map { it[KEY_TELEMETRY] ?: false }

    /** Whether the user has dismissed the one-time on-device explainer on Home. */
    val homeTipDismissed: Flow<Boolean> = ds.data.map { it[KEY_HOME_TIP_DISMISSED] ?: false }

    val anonymousId: Flow<String> = ds.data.map { it[KEY_ANONYMOUS_ID] ?: "" }

    /**
     * ISO-639-1 code of the language to force during transcription, or null
     * when the user wants Whisper to auto-detect (the default).
     */
    val transcriptionLanguage: Flow<String?> = ds.data.map { prefs ->
        prefs[KEY_TRANSCRIPTION_LANGUAGE]?.takeIf { code ->
            code.isNotBlank() && TranscriptionLanguages.isValid(code)
        }
    }

    suspend fun getOrCreateAnonymousId(): String {
        // Run first check to see if it exists
        val current = ds.data.map { it[KEY_ANONYMOUS_ID] }.first()
        if (current != null) return current
        
        // Generate new ID and write it
        val newId = java.util.UUID.randomUUID().toString()
        ds.edit { it[KEY_ANONYMOUS_ID] = newId }
        return newId
    }

    suspend fun setInstalledModel(choice: WhisperModelChoice) {
        ds.edit { it[KEY_INSTALLED_MODEL] = choice.name }
    }

    suspend fun clearInstalledModel() {
        ds.edit { it.remove(KEY_INSTALLED_MODEL) }
    }

    suspend fun setTranscriptionLanguage(code: String?) {
        if (code == null) {
            ds.edit { it.remove(KEY_TRANSCRIPTION_LANGUAGE) }
        } else {
            require(TranscriptionLanguages.isValid(code)) { "Unknown transcription language: $code" }
            ds.edit { it[KEY_TRANSCRIPTION_LANGUAGE] = code }
        }
    }

    suspend fun setWifiOnly(value: Boolean) {
        ds.edit { it[KEY_WIFI_ONLY] = value }
    }

    suspend fun setTelemetryEnabled(value: Boolean) {
        ds.edit { it[KEY_TELEMETRY] = value }
    }

    suspend fun setOnboardingComplete() {
        ds.edit { it[KEY_ONBOARDED] = true }
    }

    suspend fun setHomeTipDismissed() {
        ds.edit { it[KEY_HOME_TIP_DISMISSED] = true }
    }

    private companion object {
        val KEY_INSTALLED_MODEL = stringPreferencesKey("installed_model")
        val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val KEY_ONBOARDED = booleanPreferencesKey("onboarding_complete")
        val KEY_TELEMETRY = booleanPreferencesKey("telemetry_enabled")
        val KEY_HOME_TIP_DISMISSED = booleanPreferencesKey("home_tip_dismissed")
        val KEY_ANONYMOUS_ID = stringPreferencesKey("anonymous_user_id")
        val KEY_TRANSCRIPTION_LANGUAGE = stringPreferencesKey("transcription_language")
    }
}
