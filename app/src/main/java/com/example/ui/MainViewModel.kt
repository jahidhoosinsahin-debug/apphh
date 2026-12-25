package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.RecordingsRepository
import com.example.data.SettingsRepository
import com.example.recording.AudioSourceOption
import com.example.recording.CaptureStatus
import com.example.recording.CountdownOption
import com.example.recording.FrameRate
import com.example.recording.MediaItem
import com.example.recording.RecorderSettings
import com.example.recording.RecordingEvent
import com.example.recording.RecordingSessionState
import com.example.recording.RecordingStateHolder
import com.example.recording.VideoQuality
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    RECORDER,
    SETTINGS,
    LIBRARY,
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    SCREENSHOTS("Screenshots"),
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    val recordingsRepo = RecordingsRepository(application)

    val settings: StateFlow<RecorderSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecorderSettings(),
    )

    val sessionState: StateFlow<RecordingSessionState> = RecordingStateHolder.sessionState

    private val _currentTab = MutableStateFlow(AppTab.RECORDER)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _recordings = MutableStateFlow<List<MediaItem>>(emptyList())
    val recordings: StateFlow<List<MediaItem>> = _recordings.asStateFlow()

    private val _isLoadingLibrary = MutableStateFlow(false)
    val isLoadingLibrary: StateFlow<Boolean> = _isLoadingLibrary.asStateFlow()

    private val _displayTimerMs = MutableStateFlow(0L)
    val displayTimerMs: StateFlow<Long> = _displayTimerMs.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var timerJob: Job? = null
    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            val initialSettings = settingsRepo.settingsFlow.first()
            if (initialSettings.autoDelete7Days) {
                recordingsRepo.cleanupOlderThan7Days()
            }
            refreshLibrary()
        }

        viewModelScope.launch {
            RecordingStateHolder.events.collect { event ->
                when (event) {
                    is RecordingEvent.Message -> _snackbarMessages.tryEmit(event.text)
                    RecordingEvent.LibraryChanged -> refreshLibrary()
                }
            }
        }

        viewModelScope.launch {
            RecordingStateHolder.sessionState.collect { state ->
                when (state.status) {
                    CaptureStatus.RECORDING -> startTimerTick(state)
                    CaptureStatus.PAUSED -> {
                        stopTimerTick()
                        _displayTimerMs.value = state.elapsedMs
                    }
                    CaptureStatus.IDLE,
                    CaptureStatus.SAVED,
                    CaptureStatus.ERROR,
                    CaptureStatus.COUNTDOWN,
                    -> {
                        stopTimerTick()
                        if (state.status != CaptureStatus.COUNTDOWN) {
                            _displayTimerMs.value = 0L
                        }
                    }
                }
            }
        }
    }

    private fun startTimerTick(initialState: RecordingSessionState) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val current = RecordingStateHolder.sessionState.value
                if (current.status != CaptureStatus.RECORDING) break
                val delta = if (current.segmentStartElapsedRealtime > 0L) {
                    (SystemClock.elapsedRealtime() - current.segmentStartElapsedRealtime).coerceAtLeast(0L)
                } else {
                    0L
                }
                _displayTimerMs.value = current.elapsedMs + delta
                delay(250L)
            }
        }
        // Seed immediately
        if (initialState.segmentStartElapsedRealtime > 0L) {
            _displayTimerMs.value = initialState.elapsedMs +
                (SystemClock.elapsedRealtime() - initialState.segmentStartElapsedRealtime).coerceAtLeast(0L)
        }
    }

    private fun stopTimerTick() {
        timerJob?.cancel()
        timerJob = null
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
        if (tab == AppTab.LIBRARY) {
            refreshLibrary()
        }
    }

    fun selectFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _isLoadingLibrary.value = true
            _recordings.value = recordingsRepo.loadRecordings()
            _isLoadingLibrary.value = false
        }
    }

    fun runCountdownThen(onComplete: () -> Unit) {
        val seconds = settings.value.countdown.seconds
        if (seconds <= 0) {
            onComplete()
            return
        }
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (remaining in seconds downTo 1) {
                RecordingStateHolder.updateState {
                    it.copy(status = CaptureStatus.COUNTDOWN, countdownRemaining = remaining)
                }
                delay(1_000L)
            }
            RecordingStateHolder.updateState {
                it.copy(status = CaptureStatus.IDLE, countdownRemaining = 0)
            }
            onComplete()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        if (RecordingStateHolder.sessionState.value.status == CaptureStatus.COUNTDOWN) {
            RecordingStateHolder.updateState {
                it.copy(status = CaptureStatus.IDLE, countdownRemaining = 0)
            }
        }
    }

    fun showMessage(text: String) {
        _snackbarMessages.tryEmit(text)
    }

    fun setQuality(quality: VideoQuality) {
        viewModelScope.launch { settingsRepo.setQuality(quality) }
    }

    fun setFrameRate(frameRate: FrameRate) {
        viewModelScope.launch { settingsRepo.setFrameRate(frameRate) }
    }

    fun setAudioSource(audioSource: AudioSourceOption) {
        viewModelScope.launch { settingsRepo.setAudioSource(audioSource) }
    }

    fun setAutoDelete7Days(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoDelete7Days(enabled) }
    }

    fun setCountdown(countdown: CountdownOption) {
        viewModelScope.launch { settingsRepo.setCountdown(countdown) }
    }

    fun saveCustomLogo(uri: Uri) {
        viewModelScope.launch {
            val ok = settingsRepo.saveCustomLogo(uri)
            if (ok) {
                _snackbarMessages.tryEmit(getApplication<Application>().getString(R.string.msg_logo_updated))
            }
        }
    }

    fun resetCustomLogo() {
        viewModelScope.launch {
            settingsRepo.resetCustomLogo()
            _snackbarMessages.tryEmit(getApplication<Application>().getString(R.string.msg_logo_reset))
        }
    }

    fun deleteRecording(item: MediaItem) {
        viewModelScope.launch {
            val deleted = recordingsRepo.deleteItem(item)
            if (deleted) {
                refreshLibrary()
            }
        }
    }

    fun runManualCleanup() {
        viewModelScope.launch {
            val deletedCount = recordingsRepo.cleanupOlderThan7Days()
            val app = getApplication<Application>()
            if (deletedCount > 0) {
                _snackbarMessages.tryEmit("Removed $deletedCount old item${if (deletedCount == 1) "" else "s"}")
                refreshLibrary()
            } else {
                _snackbarMessages.tryEmit(app.getString(R.string.msg_cleanup_none))
            }
        }
    }
}
