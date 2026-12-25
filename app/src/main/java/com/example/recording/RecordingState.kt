package com.example.recording

import android.net.Uri
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CaptureStatus {
    IDLE,
    COUNTDOWN,
    RECORDING,
    PAUSED,
    SAVED,
    ERROR,
}

enum class VideoQuality(val label: String, val shortLabel: String, val shortSide: Int, val bitrate: Int) {
    HD_720P("720p HD", "720p", 720, 2_500_000),
    FHD_1080P("1080p FHD", "1080p", 1080, 5_000_000),
}

enum class FrameRate(val fps: Int, val label: String) {
    FPS_30(30, "30 fps"),
    FPS_60(60, "60 fps"),
}

enum class AudioSourceOption(val label: String, val useMic: Boolean) {
    MIC("Microphone", true),
    NONE("No audio", false),
}

enum class CountdownOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE(3, "3s"),
    FIVE(5, "5s"),
}

data class RecorderSettings(
    val quality: VideoQuality = VideoQuality.FHD_1080P,
    val frameRate: FrameRate = FrameRate.FPS_30,
    val audioSource: AudioSourceOption = AudioSourceOption.MIC,
    val autoDelete7Days: Boolean = true,
    val countdown: CountdownOption = CountdownOption.OFF,
    val customLogoPath: String? = null,
)

data class RecordingSessionState(
    val status: CaptureStatus = CaptureStatus.IDLE,
    val countdownRemaining: Int = 0,
    val elapsedMs: Long = 0L,
    val segmentStartElapsedRealtime: Long = 0L,
    val activeQuality: VideoQuality = VideoQuality.FHD_1080P,
    val activeFps: FrameRate = FrameRate.FPS_30,
    val activeMicEnabled: Boolean = true,
    val lastSavedUri: Uri? = null,
    val isCapturingScreenshot: Boolean = false,
)

sealed interface RecordingEvent {
    data class Message(val text: String) : RecordingEvent
    data object LibraryChanged : RecordingEvent
}

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val isVideo: Boolean,
    val mimeType: String,
)

object RecordingStateHolder {
    private val _sessionState = MutableStateFlow(RecordingSessionState())
    val sessionState: StateFlow<RecordingSessionState> = _sessionState.asStateFlow()

    private val _events = MutableSharedFlow<RecordingEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<RecordingEvent> = _events.asSharedFlow()

    fun updateState(transform: (RecordingSessionState) -> RecordingSessionState) {
        _sessionState.update(transform)
    }

    fun emitMessage(text: String) {
        _events.tryEmit(RecordingEvent.Message(text))
    }

    fun notifyLibraryChanged() {
        _events.tryEmit(RecordingEvent.LibraryChanged)
    }
}
