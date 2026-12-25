package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.recording.AudioSourceOption
import com.example.recording.CountdownOption
import com.example.recording.FrameRate
import com.example.recording.RecorderSettings
import com.example.recording.VideoQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "getcilp_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val QUALITY = stringPreferencesKey("video_quality")
        val FRAME_RATE = intPreferencesKey("frame_rate")
        val AUDIO_MIC = booleanPreferencesKey("audio_mic")
        val AUTO_DELETE = booleanPreferencesKey("auto_delete_7_days")
        val COUNTDOWN = intPreferencesKey("countdown_seconds")
        val CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_path")
    }

    val settingsFlow: Flow<RecorderSettings> = context.dataStore.data.map { prefs ->
        val quality = prefs[Keys.QUALITY]
            ?.let { name -> VideoQuality.entries.firstOrNull { it.name == name } }
            ?: VideoQuality.FHD_1080P
        val fps = prefs[Keys.FRAME_RATE]
            ?.let { value -> FrameRate.entries.firstOrNull { it.fps == value } }
            ?: FrameRate.FPS_30
        val mic = prefs[Keys.AUDIO_MIC] ?: true
        val autoDelete = prefs[Keys.AUTO_DELETE] ?: true
        val countdown = prefs[Keys.COUNTDOWN]
            ?.let { sec -> CountdownOption.entries.firstOrNull { it.seconds == sec } }
            ?: CountdownOption.OFF
        val logoPath = prefs[Keys.CUSTOM_LOGO_PATH]?.takeIf { path -> File(path).exists() }

        RecorderSettings(
            quality = quality,
            frameRate = fps,
            audioSource = if (mic) AudioSourceOption.MIC else AudioSourceOption.NONE,
            autoDelete7Days = autoDelete,
            countdown = countdown,
            customLogoPath = logoPath,
        )
    }

    suspend fun setQuality(quality: VideoQuality) {
        context.dataStore.edit { it[Keys.QUALITY] = quality.name }
    }

    suspend fun setFrameRate(frameRate: FrameRate) {
        context.dataStore.edit { it[Keys.FRAME_RATE] = frameRate.fps }
    }

    suspend fun setAudioSource(audioSource: AudioSourceOption) {
        context.dataStore.edit { it[Keys.AUDIO_MIC] = audioSource.useMic }
    }

    suspend fun setAutoDelete7Days(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DELETE] = enabled }
    }

    suspend fun setCountdown(countdown: CountdownOption) {
        context.dataStore.edit { it[Keys.COUNTDOWN] = countdown.seconds }
    }

    suspend fun saveCustomLogo(sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(context.filesDir, "custom_app_logo.img")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            context.dataStore.edit { it[Keys.CUSTOM_LOGO_PATH] = destFile.absolutePath }
            true
        }.getOrDefault(false)
    }

    suspend fun resetCustomLogo() = withContext(Dispatchers.IO) {
        val destFile = File(context.filesDir, "custom_app_logo.img")
        if (destFile.exists()) {
            destFile.delete()
        }
        context.dataStore.edit { it.remove(Keys.CUSTOM_LOGO_PATH) }
    }
}
