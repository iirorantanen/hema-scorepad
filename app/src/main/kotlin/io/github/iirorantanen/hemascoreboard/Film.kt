package io.github.iirorantanen.hemascoreboard

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.media.MediaFormat
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import android.util.Rational
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.effects.Frame
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.Strip
import io.github.iirorantanen.hemascoreboard.bout.StripSide
import io.github.iirorantanen.hemascoreboard.bout.videoFileName
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Standard's Red and Blue (Screen.kt), which reach 7:1 on the strip's black.
private const val RED = 0xFFFF6060.toInt()
private const val BLUE = 0xFF4DA3FF.toInt()

/**
 * The camera of Film a bout (ADR 0038): the rear camera's picture, and from [start] to [stop] one video of it with the
 * microphone's sound, kept in the Movies folder. The strip is drawn into every frame of both, so the picture shows it as
 * the video has it. Nothing but the video is stored.
 */
class Film(private val context: Context) {
    /** The strip of the bout followed, or null before the first bout arrived. Set on the main thread and drawn on the frames' own. */
    @Volatile var strip: Strip? = null

    /** The line the strip reads in place of the bout while the scoreboard is not followed, or null. */
    @Volatile var line: String? = null

    /** Whether a video runs. */
    var filming by mutableStateOf(false)
        private set

    private val main = ContextCompat.getMainExecutor(context)
    private val provider = ProcessCameraProvider.getInstance(context)

    // H.264 and AAC, which every Android device encodes, in the MP4 the recorder then writes. Left to itself the recorder
    // takes the device's own default, seen on the emulator as the microphone's sound in AMR.
    private val capture = VideoCapture.withOutput(Recorder.Builder().setVideoMimeType(MediaFormat.MIMETYPE_VIDEO_AVC).setAudioMimeType(MediaFormat.MIMETYPE_AUDIO_AAC).build())

    /** The video that runs, or null. */
    private var video: Recording? = null
    private var closed = false

    // CameraX renders every frame of the picture and the video on this thread, not only the strip: a busy main thread
    // would drop frames from the video.
    private val frames = HandlerThread("film").apply { start() }
    private val effect = OverlayEffect(CameraEffect.PREVIEW or CameraEffect.VIDEO_CAPTURE, 0, Handler(frames.looper)) {}.apply {
        setOnDrawListener(::draw)
    }

    /** What the frames last got, and when. */
    private var drawn: Any? = null
    private var drawnAt = 0L

    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        fontFeatureSettings = "tnum"
    }

    /** Draws the strip along the bottom edge of [frame] as its viewer sees it. A frame waits for no drawing while the strip stays as it is. */
    private fun draw(frame: Frame): Boolean {
        val drawing = listOf(strip, line, frame.size, frame.cropRect, frame.rotationDegrees)
        // Also twice a second with nothing changed, should the camera have started over with no strip drawn.
        if (drawing == drawn && frame.timestampNanos - drawnAt < 500_000_000) return true
        drawn = drawing
        drawnAt = frame.timestampNanos
        val crop = frame.cropRect
        val turned = frame.rotationDegrees % 180 != 0
        val width = if (turned) crop.height() else crop.width()
        val height = if (turned) crop.width() else crop.height()
        frame.overlayCanvas.run {
            drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            save()
            // The frame is turned clockwise by its rotation after this drawing, so the strip is drawn turned back.
            translate(crop.exactCenterX(), crop.exactCenterY())
            rotate(-frame.rotationDegrees.toFloat())
            translate(-width / 2f, -height / 2f)
            drawStrip(width.toFloat(), height.toFloat())
            restore()
        }
        return true
    }

    /** The strip on a picture of [width] by [height]: a black bar with the names from its ends, the scores beside the bout timer, and the bout timer in its middle. */
    private fun Canvas.drawStrip(width: Float, height: Float) {
        val strip = strip
        val line = line
        if (strip == null && line == null) return
        val bar = minOf(width, height) / 12
        val gap = bar / 3
        val middle = width / 2
        paint.textSize = bar * 0.6f
        val baseline = height - bar / 2 - (paint.ascent() + paint.descent()) / 2

        fun text(text: String, x: Float, align: Paint.Align, colour: Int) {
            paint.textAlign = align
            paint.color = colour
            drawText(text, x, baseline, paint)
        }
        paint.color = Color.BLACK
        drawRect(0f, height - bar, width, height, paint)
        if (line != null || strip == null) return text(line.orEmpty(), middle, Paint.Align.CENTER, Color.WHITE)
        val timer = strip.timer.orEmpty()
        text(timer, middle, Paint.Align.CENTER, Color.WHITE)
        val beside = paint.measureText(timer) / 2 + gap

        // A name too long for the room between its end of the strip and its score is cut with "…".
        fun side(side: StripSide, towards: Float, nameAlign: Paint.Align, scoreAlign: Paint.Align) {
            val colour = if (side.fencer == Fencer.RED) RED else BLUE
            text(side.score, middle + towards * beside, scoreAlign, colour)
            val room = middle - beside - paint.measureText(side.score) - 2 * gap
            text(TextUtils.ellipsize(side.name, paint, room, TextUtils.TruncateAt.END).toString(), middle + towards * (middle - gap), nameAlign, colour)
        }
        side(strip.left, -1f, Paint.Align.LEFT, Paint.Align.RIGHT)
        side(strip.right, 1f, Paint.Align.RIGHT, Paint.Align.LEFT)
    }

    /** Shows the rear camera's picture in [view] while [owner] is in front, as wide as the display at this [rotation] is, or else as tall. */
    fun show(owner: LifecycleOwner, view: PreviewView, rotation: Int) {
        provider.addListener({
            if (closed) return@addListener
            val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
            // One 16:9 cut for the picture and the video. Without it each takes its own cut of the camera's frame, seen on the
            // emulator as a video that lost the names at the strip's ends.
            val portrait = view.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
            val cut = ViewPort.Builder(if (portrait) Rational(9, 16) else Rational(16, 9), rotation).build()
            val useCases = UseCaseGroup.Builder().addUseCase(preview).addUseCase(capture).addEffect(effect).setViewPort(cut).build()
            provider.get().run {
                unbindAll()
                bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, useCases)
            }
        }, main)
    }

    /**
     * Begins a video, an MP4 with H.264 and AAC, in the Movies folder, named by this moment as
     * "HEMA Scorepad 2026-12-10 14.05.33.mp4". It keeps the display's [rotation] of this moment.
     */
    // The screen asks for the camera, the microphone and, on Android 8 and 9, storage before it shows Film a bout.
    @SuppressLint("MissingPermission")
    fun start(rotation: Int) {
        if (video != null) return
        capture.targetRotation = rotation
        // Dots in the time, as a file name takes no colon. Locale.ROOT, so the digits are the same on every phone.
        val name = videoFileName(SimpleDateFormat("yyyy-MM-dd HH.mm.ss", Locale.ROOT).format(Date()), "mp4")
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES)
            } else {
                // Before Android 10 the media store takes the folder only as a path.
                @Suppress("DEPRECATION")
                put(MediaStore.Video.Media.DATA, File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), name).path)
            }
        }
        val options = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
        var started: Recording? = null
        // A video that ends by itself, as with the storage full, shows Start filming again. One ended by stop is no longer this one.
        started = capture.output.prepareRecording(context, options).withAudioEnabled().start(main) {
            if (it is VideoRecordEvent.Finalize && video === started) stop()
        }
        video = started
        filming = true
    }

    /** Ends the video, which is kept. */
    fun stop() {
        video?.stop()
        video = null
        filming = false
    }

    /** Ends the video, which is kept, and lets the camera go. */
    fun close() {
        closed = true
        stop()
        if (provider.isDone) provider.get().unbindAll()
        effect.close()
        frames.quitSafely()
    }
}
