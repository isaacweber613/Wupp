package com.wa.beastclient.ui.camera

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.MirrorMode
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.wa.beastclient.R
import com.wa.beastclient.core.audio.RecordingAudioFocus
import com.wa.beastclient.data.media.RoundVideo
import com.wa.beastclient.ui.icons.Icon
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

/** What came out of a recording: the parts in order (a new part starts at each camera switch). */
internal data class RoundVideoTake(val parts: List<File>, val durationMs: Long)

/**
 * Records one round video message, 60 seconds at most like WhatsApp. It starts by itself as soon
 * as the camera shows a picture and ends with [finish] (keep it) or [cancel] (throw it away).
 * Nothing is sent from here.
 */
internal class RoundVideoRecorder(context: Context, private val owner: LifecycleOwner, private val onProblem: (Int) -> Unit) {
    private val appContext = context.applicationContext
    private val executor = ContextCompat.getMainExecutor(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val parts = mutableListOf<File>()
    private var recording: Recording? = null
    private var switchWanted = false
    private var stopWanted = false
    private var savedMs = 0L
    private val ended = CompletableDeferred<Unit>()

    var elapsedMs by mutableLongStateOf(0L)
        private set
    var isRecording by mutableStateOf(false)
        private set
    /** Nothing more will be recorded: the limit was reached, or it was stopped. */
    var isDone by mutableStateOf(false)
        private set
    var canSwitch by mutableStateOf(false)
        private set

    private val controller = LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.VIDEO_CAPTURE)
        cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        videoCaptureQualitySelector = QualitySelector.from(Quality.SD, FallbackStrategy.higherQualityOrLowerThan(Quality.SD))
        videoCaptureMirrorMode = MirrorMode.MIRROR_MODE_ON_FRONT_ONLY
        isPinchToZoomEnabled = false
        isTapToFocusEnabled = false
    }

    // A TextureView, so the picture can be cut to a circle.
    val previewView = PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
        controller = this@RoundVideoRecorder.controller
    }

    private val job: Job = scope.launch {
        try {
            run()
        } finally {
            isRecording = false
            isDone = true
            runCatching { controller.unbind() }
            RecordingAudioFocus.release()
            ended.complete(Unit)
        }
    }

    private suspend fun run() {
        val ready = suspendCancellableCoroutine { cont: CancellableContinuation<Boolean> ->
            val future = controller.initializationFuture
            future.addListener({ if (cont.isActive) cont.resume(runCatching { future.get() }.isSuccess) }, executor)
        }
        val hasFront = ready && runCatching { controller.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
        val hasBack = ready && runCatching { controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
        if (!hasFront && !hasBack) return onProblem(R.string.camera_error_no_camera)
        if (!hasFront) controller.cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        if (runCatching { controller.bindToLifecycle(owner) }.isFailure || !awaitPicture(true)) {
            if (!stopWanted) onProblem(R.string.camera_error_start)
            return
        }
        canSwitch = hasFront && hasBack
        RecordingAudioFocus.request(appContext)
        while (!stopWanted && savedMs < RoundVideo.MAX_MS) {
            if (!recordPart()) return
            if (!switchWanted) return
            switchWanted = false
            if (stopWanted) return
            val toBack = controller.cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA
            controller.cameraSelector = if (toBack) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
            // The old picture has to go before the new one counts as there.
            awaitPicture(false)
            if (!awaitPicture(true)) return
        }
    }

    private suspend fun awaitPicture(shown: Boolean): Boolean = withTimeoutOrNull(if (shown) START_TIMEOUT_MS else SWITCH_TIMEOUT_MS) {
        while ((previewView.previewStreamState.value == PreviewView.StreamState.STREAMING) != shown) {
            if (stopWanted) return@withTimeoutOrNull false
            delay(16)
        }
        true
    } ?: false

    /** One file from start to stop. False when it gave nothing usable. */
    private suspend fun recordPart(): Boolean {
        val file = CameraCaptureFiles.newVideoFile(appContext)
        val before = savedMs
        val end = suspendCancellableCoroutine { cont: CancellableContinuation<VideoRecordEvent.Finalize?> ->
            val output = FileOutputOptions.Builder(file).setDurationLimitMillis(RoundVideo.MAX_MS - before).build()
            recording = runCatching {
                controller.startRecording(output, AudioConfig.create(true), executor) { event ->
                    when (event) {
                        is VideoRecordEvent.Finalize -> if (cont.isActive) cont.resume(event)
                        else -> elapsedMs = (before + event.recordingStats.recordedDurationNanos / 1_000_000L).coerceAtMost(RoundVideo.MAX_MS)
                    }
                }
            }.getOrNull()
            if (recording == null) cont.resume(null) else isRecording = true
        }
        recording = null
        isRecording = false
        val usable = end != null && CameraUiLogic.isUsableRecording(end.error, file.length())
        if (usable) {
            parts += file
            savedMs = before + end.recordingStats.recordedDurationNanos / 1_000_000L
            elapsedMs = savedMs.coerceAtMost(RoundVideo.MAX_MS)
        } else {
            file.delete()
            // Letting go or switching in the first instant leaves an empty file; that is no error.
            if (!stopWanted && !switchWanted) onProblem(R.string.camera_video_failed)
        }
        return usable || switchWanted
    }

    /** Continues with the other camera, in the same message. */
    fun switchCamera() {
        val rec = recording ?: return
        if (!canSwitch || switchWanted || stopWanted) return
        switchWanted = true
        rec.stop()
    }

    /** Stops recording but keeps it, so it can still be sent or thrown away. */
    fun stop() {
        stopWanted = true
        recording?.stop()
    }

    /** Stops and hands over what was recorded. The files are the caller's from here on. */
    suspend fun finish(): RoundVideoTake {
        stop()
        ended.await()
        scope.cancel()
        return RoundVideoTake(parts.toList(), savedMs)
    }

    fun cancel() {
        stop()
        scope.launch {
            job.join()
            parts.forEach { it.delete() }
            scope.cancel()
        }
    }

    private companion object {
        const val START_TIMEOUT_MS = 8_000L
        const val SWITCH_TIMEOUT_MS = 1_500L
    }
}

private object WholeWindow : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
        IntOffset.Zero
}

private val RecordRed = Color(0xFFF15C6D)
private val SendGreen = Color(0xFF21C063)

/**
 * The screen while a round video is recorded. [held]: the finger is still on the button, so letting
 * go sends and sliding cancels. Otherwise there are buttons to throw it away, stop and send.
 */
@Composable
internal fun RoundVideoOverlay(
    recorder: RoundVideoRecorder,
    held: Boolean,
    slidePx: () -> Float,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    BackHandler(onBack = onCancel)
    Popup(
        popupPositionProvider = WholeWindow,
        // Not focusable: the finger that started the recording must keep its grip on the button.
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false, clippingEnabled = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                // Taps must not reach the chat underneath.
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(bottom = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RecordingTime(recorder)
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(0.84f).aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CirclePreview(recorder)
                    Canvas(Modifier.fillMaxSize()) {
                        val line = 4.dp.toPx()
                        val inset = Offset(line / 2, line / 2)
                        val area = Size(size.width - line, size.height - line)
                        drawArc(Color.White.copy(alpha = 0.25f), 0f, 360f, false, inset, area, style = Stroke(line))
                        val part = recorder.elapsedMs.toFloat() / RoundVideo.MAX_MS
                        drawArc(SendGreen, -90f, 360f * part, false, inset, area, style = Stroke(line, cap = StrokeCap.Round))
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (recorder.canSwitch && !recorder.isDone) {
                    RoundAction(Icons.Rounded.Cameraswitch, stringResource(R.string.camera_switch), Color(0xFF2A3236), onClick = recorder::switchCamera)
                } else {
                    Spacer(Modifier.height(52.dp))
                }
            }
            if (held) {
                HeldHints(slidePx, Modifier.align(Alignment.BottomCenter))
            } else {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 28.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundAction(Icons.Rounded.Delete, stringResource(R.string.camera_discard_recording), Color(0xFF2A3236), onClick = onCancel)
                    if (!recorder.isDone) {
                        RoundAction(Icons.Rounded.Stop, stringResource(R.string.camera_stop_recording), RecordRed, onClick = recorder::stop)
                    }
                    RoundAction(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.chat_sticker_send), SendGreen, onClick = onSend)
                }
            }
        }
    }
}

@Composable
private fun CirclePreview(recorder: RoundVideoRecorder) {
    AndroidView(
        factory = { recorder.previewView },
        modifier = Modifier.fillMaxSize().padding(8.dp).clip(CircleShape).background(Color(0xFF1A2228))
    )
    DisposableEffect(recorder) {
        onDispose { (recorder.previewView.parent as? android.view.ViewGroup)?.removeView(recorder.previewView) }
    }
}

@Composable
private fun RecordingTime(recorder: RoundVideoRecorder) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .padding(end = 8.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(if (recorder.isRecording) RecordRed else Color.Gray)
        )
        Text(CameraUiLogic.formatRecordingDuration(recorder.elapsedMs * 1_000_000L), color = Color.White, fontSize = 18.sp)
    }
}

/** Slide away to cancel, slide up to let go of the button and keep recording. */
@Composable
private fun HeldHints(slidePx: () -> Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .graphicsLayer {
                    translationX = slidePx() * 0.6f
                    alpha = (1f - kotlin.math.abs(slidePx()) / 110.dp.toPx()).coerceIn(0f, 1f)
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.voice_slide_to_cancel), color = Color.White, fontSize = 15.sp)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 76.dp)
                .clip(CircleShape)
                .background(Color(0xFF2A3236))
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Icon(Icons.Rounded.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, background: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(52.dp).clip(CircleShape).background(background).clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
