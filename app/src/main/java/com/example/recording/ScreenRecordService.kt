package com.example.recording

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.Display
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RecordingsRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class ScreenRecordService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_RECORDING"
        const val ACTION_STOP = "com.example.action.STOP_RECORDING"
        const val ACTION_PAUSE_RESUME = "com.example.action.PAUSE_RESUME_RECORDING"
        const val ACTION_SCREENSHOT = "com.example.action.TAKE_SCREENSHOT"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_QUALITY = "extra_quality"
        const val EXTRA_FPS = "extra_fps"
        const val EXTRA_USE_MIC = "extra_use_mic"

        private const val CHANNEL_ID = "getcilp_recording_channel"
        private const val NOTIFICATION_ID = 4109
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var legacyOutputFile: File? = null

    private var captureWidth: Int = 1080
    private var captureHeight: Int = 1920
    private var captureDensity: Int = 320

    private var isRecording = false
    private var isPaused = false
    private var accumulatedMs = 0L
    private var segmentStartRealtime = 0L
    private var activeMicEnabled = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post {
                if (isRecording) {
                    stopRecordingInternal(savedMessage = true)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        bgThread = HandlerThread("GetCilpCaptureThread").also {
            it.start()
            bgHandler = Handler(it.looper)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStartIntent(intent)
            ACTION_STOP -> stopRecordingInternal(savedMessage = true)
            ACTION_PAUSE_RESUME -> togglePauseResume()
            ACTION_SCREENSHOT -> captureScreenshot()
        }
        return START_NOT_STICKY
    }

    private fun handleStartIntent(intent: Intent) {
        if (isRecording) return

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultData == null) {
            RecordingStateHolder.updateState { it.copy(status = CaptureStatus.ERROR) }
            RecordingStateHolder.emitMessage(getString(R.string.msg_recording_error))
            stopSelf()
            return
        }

        val qualityName = intent.getStringExtra(EXTRA_QUALITY)
        val quality = VideoQuality.entries.firstOrNull { it.name == qualityName } ?: VideoQuality.FHD_1080P
        val fpsValue = intent.getIntExtra(EXTRA_FPS, FrameRate.FPS_30.fps)
        val fps = FrameRate.entries.firstOrNull { it.fps == fpsValue } ?: FrameRate.FPS_30
        val requestedMic = intent.getBooleanExtra(EXTRA_USE_MIC, true)
        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        activeMicEnabled = requestedMic && hasMicPermission

        if (requestedMic && !hasMicPermission) {
            RecordingStateHolder.emitMessage(getString(R.string.msg_mic_denied))
        }

        startForegroundWithTypes(activeMicEnabled)

        val projectionManager = getSystemService(MediaProjectionManager::class.java)
        val projection = runCatching {
            projectionManager.getMediaProjection(resultCode, resultData)
        }.getOrNull()

        if (projection == null) {
            RecordingStateHolder.updateState { it.copy(status = CaptureStatus.ERROR) }
            RecordingStateHolder.emitMessage(getString(R.string.msg_recording_error))
            stopForegroundAndSelf()
            return
        }

        mediaProjection = projection
        projection.registerCallback(projectionCallback, mainHandler)

        computeCaptureDimensions(quality)

        val started = runCatching {
            prepareMediaRecorder(quality, fps, activeMicEnabled)
            virtualDisplay = projection.createVirtualDisplay(
                "GETCILP-Display",
                captureWidth,
                captureHeight,
                captureDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mediaRecorder?.surface,
                null,
                mainHandler,
            )
            mediaRecorder?.start()
            true
        }.getOrElse {
            false
        }

        if (!started) {
            cleanupResources(deleteIncompleteOutput = true)
            RecordingStateHolder.updateState {
                it.copy(status = CaptureStatus.ERROR, elapsedMs = 0L, segmentStartElapsedRealtime = 0L)
            }
            RecordingStateHolder.emitMessage(getString(R.string.msg_recording_error))
            stopForegroundAndSelf()
            return
        }

        isRecording = true
        isPaused = false
        accumulatedMs = 0L
        segmentStartRealtime = SystemClock.elapsedRealtime()

        RecordingStateHolder.updateState {
            it.copy(
                status = CaptureStatus.RECORDING,
                countdownRemaining = 0,
                elapsedMs = 0L,
                segmentStartElapsedRealtime = segmentStartRealtime,
                activeQuality = quality,
                activeFps = fps,
                activeMicEnabled = activeMicEnabled,
            )
        }
        updateNotification()
    }

    private fun startForegroundWithTypes(withMic: Boolean) {
        val notification = buildNotification(isPausedState = false)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (withMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            type
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    @Suppress("DEPRECATION")
    private fun computeCaptureDimensions(quality: VideoQuality) {
        val displayManager = getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        display?.getRealMetrics(metrics)

        val rawW = metrics.widthPixels.coerceAtLeast(720)
        val rawH = metrics.heightPixels.coerceAtLeast(1280)
        captureDensity = metrics.densityDpi.coerceAtLeast(160)

        val isPortrait = rawH >= rawW
        val targetShort = quality.shortSide
        val scale = targetShort.toFloat() / minOf(rawW, rawH).toFloat()
        val scaledW = (rawW * scale).roundToInt()
        val scaledH = (rawH * scale).roundToInt()

        // Ensure encoder-friendly even dimensions divisible by 16/2
        captureWidth = (scaledW / 2) * 2
        captureHeight = (scaledH / 2) * 2
        if (isPortrait && captureWidth > captureHeight) {
            val tmp = captureWidth
            captureWidth = captureHeight
            captureHeight = tmp
        }
    }

    @Suppress("DEPRECATION")
    private fun prepareMediaRecorder(quality: VideoQuality, fps: FrameRate, useMic: Boolean) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${RecordingsRepository.ALBUM_NAME}_$timestamp.mp4"

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            MediaRecorder()
        }

        if (useMic) {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
        }
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${RecordingsRepository.RELATIVE_VIDEO_PATH}/")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Failed to create MediaStore video entry")
            outputUri = uri
            val pfd = contentResolver.openFileDescriptor(uri, "w")
                ?: throw IllegalStateException("Failed to open video file descriptor")
            outputPfd = pfd
            recorder.setOutputFile(pfd.fileDescriptor)
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                RecordingsRepository.ALBUM_NAME,
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            legacyOutputFile = file
            recorder.setOutputFile(file.absolutePath)
        }

        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        recorder.setVideoSize(captureWidth, captureHeight)
        recorder.setVideoFrameRate(fps.fps)
        recorder.setVideoEncodingBitRate(quality.bitrate)

        if (useMic) {
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128_000)
            recorder.setAudioSamplingRate(44_100)
        }

        recorder.prepare()
        mediaRecorder = recorder
    }

    private fun togglePauseResume() {
        if (!isRecording) return
        val recorder = mediaRecorder ?: return

        if (!isPaused) {
            runCatching { recorder.pause() }.onSuccess {
                accumulatedMs += SystemClock.elapsedRealtime() - segmentStartRealtime
                isPaused = true
                RecordingStateHolder.updateState {
                    it.copy(
                        status = CaptureStatus.PAUSED,
                        elapsedMs = accumulatedMs,
                        segmentStartElapsedRealtime = 0L,
                    )
                }
                updateNotification()
            }
        } else {
            runCatching { recorder.resume() }.onSuccess {
                segmentStartRealtime = SystemClock.elapsedRealtime()
                isPaused = false
                RecordingStateHolder.updateState {
                    it.copy(
                        status = CaptureStatus.RECORDING,
                        elapsedMs = accumulatedMs,
                        segmentStartElapsedRealtime = segmentStartRealtime,
                    )
                }
                updateNotification()
            }
        }
    }

    private fun stopRecordingInternal(savedMessage: Boolean) {
        if (!isRecording) {
            stopForegroundAndSelf()
            return
        }
        isRecording = false
        isPaused = false

        var stopSucceeded = true
        runCatching { mediaRecorder?.stop() }.onFailure { stopSucceeded = false }

        val savedUri = finalizeOutput(deleteIfFailed = !stopSucceeded)
        cleanupResources(deleteIncompleteOutput = false)

        RecordingStateHolder.updateState {
            it.copy(
                status = if (stopSucceeded && savedMessage) CaptureStatus.SAVED else CaptureStatus.IDLE,
                elapsedMs = 0L,
                segmentStartElapsedRealtime = 0L,
                lastSavedUri = savedUri,
                isCapturingScreenshot = false,
            )
        }
        if (stopSucceeded && savedMessage) {
            RecordingStateHolder.emitMessage(getString(R.string.status_saved))
            RecordingStateHolder.notifyLibraryChanged()
        }
        stopForegroundAndSelf()
    }

    private fun finalizeOutput(deleteIfFailed: Boolean): Uri? {
        val uri = outputUri
        val file = legacyOutputFile
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri != null) {
            if (deleteIfFailed) {
                runCatching { contentResolver.delete(uri, null, null) }
                null
            } else {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                runCatching { contentResolver.update(uri, values, null, null) }
                uri
            }
        } else if (file != null) {
            if (deleteIfFailed) {
                file.delete()
                null
            } else {
                MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("video/mp4"), null)
                Uri.fromFile(file)
            }
        } else {
            null
        }
    }

    private fun captureScreenshot() {
        val projection = mediaProjection ?: run {
            RecordingStateHolder.emitMessage(getString(R.string.msg_screenshot_failed))
            return
        }
        val handler = bgHandler ?: return

        RecordingStateHolder.updateState { it.copy(isCapturingScreenshot = true) }

        val w = captureWidth.coerceAtLeast(360)
        val h = captureHeight.coerceAtLeast(640)
        val imageReader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        var shotDisplay: VirtualDisplay? = null
        var captured = false

        imageReader.setOnImageAvailableListener({ reader ->
            if (captured) return@setOnImageAvailableListener
            val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            captured = true
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * w
                val paddedBitmap = Bitmap.createBitmap(
                    w + rowPadding / pixelStride,
                    h,
                    Bitmap.Config.ARGB_8888,
                )
                paddedBitmap.copyPixelsFromBuffer(buffer)
                val finalBitmap = Bitmap.createBitmap(paddedBitmap, 0, 0, w, h)
                if (finalBitmap != paddedBitmap) {
                    paddedBitmap.recycle()
                }
                val saved = saveScreenshotBitmap(finalBitmap)
                finalBitmap.recycle()

                mainHandler.post {
                    RecordingStateHolder.updateState { it.copy(isCapturingScreenshot = false) }
                    if (saved) {
                        RecordingStateHolder.emitMessage(getString(R.string.msg_screenshot_saved))
                        RecordingStateHolder.notifyLibraryChanged()
                    } else {
                        RecordingStateHolder.emitMessage(getString(R.string.msg_screenshot_failed))
                    }
                }
            } finally {
                image.close()
                shotDisplay?.release()
                reader.close()
            }
        }, handler)

        shotDisplay = runCatching {
            projection.createVirtualDisplay(
                "GETCILP-Screenshot",
                w,
                h,
                captureDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.surface,
                null,
                handler,
            )
        }.getOrNull()

        if (shotDisplay == null) {
            imageReader.close()
            RecordingStateHolder.updateState { it.copy(isCapturingScreenshot = false) }
            RecordingStateHolder.emitMessage(getString(R.string.msg_screenshot_failed))
        }
    }

    private fun saveScreenshotBitmap(bitmap: Bitmap): Boolean = runCatching {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${RecordingsRepository.ALBUM_NAME}_Shot_$timestamp.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${RecordingsRepository.RELATIVE_IMAGE_PATH}/")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return@runCatching false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                RecordingsRepository.ALBUM_NAME,
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("image/png"), null)
            true
        }
    }.getOrDefault(false)

    private fun cleanupResources(deleteIncompleteOutput: Boolean) {
        if (deleteIncompleteOutput) {
            finalizeOutput(deleteIfFailed = true)
        }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null

        runCatching { outputPfd?.close() }
        outputPfd = null
        outputUri = null
        legacyOutputFile = null

        runCatching {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        }
        mediaProjection = null
    }

    private fun stopForegroundAndSelf() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(isPausedState = isPaused))
    }

    private fun buildNotification(isPausedState: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val pauseResumeIntent = Intent(this, ScreenRecordService::class.java).apply {
            action = ACTION_PAUSE_RESUME
        }
        val pauseResumePending = PendingIntent.getService(
            this,
            1,
            pauseResumeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val stopIntent = Intent(this, ScreenRecordService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val shotIntent = Intent(this, ScreenRecordService::class.java).apply {
            action = ACTION_SCREENSHOT
        }
        val shotPending = PendingIntent.getService(
            this,
            3,
            shotIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val title = if (isPausedState) {
            getString(R.string.notif_paused_title)
        } else {
            getString(R.string.notif_recording_title)
        }

        val pauseLabel = if (isPausedState) getString(R.string.action_resume) else getString(R.string.action_pause)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_record)
            .setContentTitle(title)
            .setContentText(getString(R.string.notif_tap_to_return))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(ContextCompat.getColor(this, R.color.getcilp_crimson))
            .setUsesChronometer(!isPausedState && isRecording)
            .setWhen(
                if (isRecording && !isPausedState) {
                    System.currentTimeMillis() - accumulatedMs
                } else {
                    System.currentTimeMillis()
                },
            )
            .addAction(0, pauseLabel, pauseResumePending)
            .addAction(0, getString(R.string.action_screenshot), shotPending)
            .addAction(0, getString(R.string.action_stop), stopPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (isRecording) {
            cleanupResources(deleteIncompleteOutput = false)
        }
        bgThread?.quitSafely()
        bgThread = null
        bgHandler = null
        super.onDestroy()
    }
}
