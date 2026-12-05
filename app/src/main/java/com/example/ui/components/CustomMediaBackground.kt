package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Movie
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.CustomBgMediaType
import com.example.ui.theme.ObsExtendedColors
import com.example.util.CustomMediaManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Renders user-uploaded custom background media behind the entire OBS UI:
 * - IMAGE: hardware-scaled full-bleed center-cropped photo
 * - GIF: smooth animated GIF / animated WebP (ImageDecoder + AnimatedImageDrawable on API 28+, Movie fallback on API 24-27)
 * - VIDEO: full-length unlimited seamlessly looping video with live audio/music playback,
 *   real-time volume slider, speed control, pause/play, and strict immediate stop/mute when exiting the app.
 */
@Composable
fun CustomMediaBackgroundLayer(
    path: String,
    type: CustomBgMediaType,
    dimAlpha: Float,
    obs: ObsExtendedColors,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sourceAvailable = remember(path) {
        CustomMediaManager.isMediaSourceAvailable(context, path)
    }
    if (!sourceAvailable || type == CustomBgMediaType.NONE) return

    Box(modifier = modifier.fillMaxSize()) {
        key(path, type) {
            when (type) {
                CustomBgMediaType.IMAGE -> StaticPhotoBackground(path = path)
                CustomBgMediaType.GIF -> AnimatedGifBackground(path = path)
                CustomBgMediaType.VIDEO -> LoopingVideoBackground(
                    path = path,
                    soundEnabled = obs.customBgVideoSoundEnabled,
                    volume = obs.customBgVideoVolume,
                    speed = obs.customBgVideoSpeed,
                    isUserPaused = obs.customBgVideoPaused
                )
                CustomBgMediaType.NONE -> Unit
            }
        }

        // Theme-tinted readability scrim so glass cards, numbers, and icons stay crisp
        val safeDim = dimAlpha.coerceIn(0.15f, 0.85f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            obs.bgTop.copy(alpha = (safeDim + 0.08f).coerceAtMost(0.92f)),
                            obs.bgMid.copy(alpha = safeDim),
                            obs.bgBottom.copy(alpha = (safeDim + 0.10f).coerceAtMost(0.94f))
                        )
                    )
                )
        )
    }
}

@Composable
private fun StaticPhotoBackground(path: String) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    bitmap?.let { img ->
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun AnimatedGifBackground(path: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val drawable by produceState<Drawable?>(initialValue = null, key1 = path) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (!file.exists()) return@runCatching null
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeDrawable(source)
                }.getOrNull()
            }
        }

        DisposableEffect(drawable, lifecycleOwner) {
            val anim = drawable as? AnimatedImageDrawable
            anim?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            anim?.start()
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> anim?.start()
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> anim?.stop()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                anim?.stop()
            }
        }

        drawable?.let { loaded ->
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageDrawable(loaded)
                    }
                },
                update = { iv ->
                    if (iv.drawable !== loaded) {
                        iv.setImageDrawable(loaded)
                    }
                    (loaded as? AnimatedImageDrawable)?.let { if (!it.isRunning) it.start() }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        @Suppress("DEPRECATION")
        val movie by produceState<Movie?>(initialValue = null, key1 = path) {
            value = withContext(Dispatchers.IO) {
                runCatching { Movie.decodeFile(path) }.getOrNull()
            }
        }
        val m = movie ?: return
        val duration = m.duration().takeIf { it > 0 } ?: 1000
        var elapsed by remember(path) { mutableLongStateOf(0L) }

        LaunchedEffect(path, duration) {
            val start = SystemClock.uptimeMillis()
            while (isActive) {
                elapsed = (SystemClock.uptimeMillis() - start) % duration
                delay(33L)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val mw = m.width().toFloat().coerceAtLeast(1f)
            val mh = m.height().toFloat().coerceAtLeast(1f)
            val scale = maxOf(size.width / mw, size.height / mh)
            val dx = (size.width - mw * scale) / 2f
            val dy = (size.height - mh * scale) / 2f
            @Suppress("DEPRECATION")
            m.setTime(elapsed.toInt())
            val canvas = drawContext.canvas.nativeCanvas
            canvas.save()
            canvas.translate(dx, dy)
            canvas.scale(scale, scale)
            @Suppress("DEPRECATION")
            m.draw(canvas, 0f, 0f)
            canvas.restore()
        }
    }
}

@Composable
private fun LoopingVideoBackground(
    path: String,
    soundEnabled: Boolean,
    volume: Float,
    speed: Float,
    isUserPaused: Boolean
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var playerRef by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember(path) { mutableStateOf<Surface?>(null) }
    var isPrepared by remember(path) { mutableStateOf(false) }

    val latestSoundEnabled by rememberUpdatedState(soundEnabled)
    val latestVolume by rememberUpdatedState(volume.coerceIn(0f, 1f))
    val latestSpeed by rememberUpdatedState(speed.coerceIn(0.5f, 1.5f))
    val latestUserPaused by rememberUpdatedState(isUserPaused)

    // Smoothly update volume, mute, speed, and pause/play in real time WITHOUT restarting the video
    LaunchedEffect(playerRef, isPrepared, soundEnabled, volume, speed, isUserPaused) {
        val mp = playerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        val isForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val effectiveVol = if (isForeground && soundEnabled && !isUserPaused) volume.coerceIn(0f, 1f) else 0f
        runCatching { mp.setVolume(effectiveVol, effectiveVol) }
        runCatching {
            val safeSpeed = speed.coerceIn(0.5f, 1.5f)
            val currentParams = mp.playbackParams
            if (kotlin.math.abs(currentParams.speed - safeSpeed) > 0.01f) {
                mp.playbackParams = currentParams.setSpeed(safeSpeed)
            }
        }
        runCatching {
            if (!isForeground || isUserPaused) {
                if (mp.isPlaying) mp.pause()
            } else {
                if (!mp.isPlaying) mp.start()
            }
        }
    }

    // Strict lifecycle guard: IMMEDIATELY silence & pause sound on background/exit/swipe-away
    DisposableEffect(lifecycleOwner, path) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = playerRef ?: return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (isPrepared) {
                            val vol = if (latestSoundEnabled && !latestUserPaused) latestVolume else 0f
                            mp.setVolume(vol, vol)
                            if (!latestUserPaused && !mp.isPlaying) {
                                mp.start()
                            }
                        }
                    }
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                        mp.setVolume(0f, 0f)
                        if (isPrepared && mp.isPlaying) {
                            mp.pause()
                        }
                    }
                    Lifecycle.Event.ON_DESTROY -> {
                        mp.setVolume(0f, 0f)
                        if (isPrepared) mp.stop()
                        mp.release()
                        playerRef = null
                        isPrepared = false
                    }
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { playerRef?.setVolume(0f, 0f) }
            runCatching { if (isPrepared) playerRef?.stop() }
            runCatching { playerRef?.release() }
            playerRef = null
            isPrepared = false
            runCatching { surfaceRef?.release() }
            surfaceRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                val textureView = this
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var videoW = 0
                    private var videoH = 0

                    private fun applyCenterCrop(viewW: Int, viewH: Int) {
                        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                        val viewRatio = viewW.toFloat() / viewH.toFloat()
                        val videoRatio = videoW.toFloat() / videoH.toFloat()
                        val scaleX: Float
                        val scaleY: Float
                        if (videoRatio > viewRatio) {
                            scaleX = videoRatio / viewRatio
                            scaleY = 1f
                        } else {
                            scaleX = 1f
                            scaleY = viewRatio / videoRatio
                        }
                        val matrix = Matrix()
                        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
                        textureView.setTransform(matrix)
                    }

                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        runCatching {
                            val surface = Surface(st)
                            surfaceRef = surface
                            val mp = MediaPlayer().apply {
                                setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                        .build()
                                )
                                if (path.startsWith("content://")) {
                                    setDataSource(ctx, Uri.parse(path))
                                } else {
                                    setDataSource(path)
                                }
                                setSurface(surface)
                                isLooping = true
                                setVolume(0f, 0f)
                                setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                setOnVideoSizeChangedListener { _, vw, vh ->
                                    videoW = vw
                                    videoH = vh
                                    applyCenterCrop(textureView.width, textureView.height)
                                }
                                // Backup loop guard for long videos on OEM codecs that ignore isLooping
                                setOnCompletionListener { finishedPlayer ->
                                    val isFg = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                                    if (isFg && !latestUserPaused) {
                                        runCatching {
                                            finishedPlayer.seekTo(0)
                                            finishedPlayer.start()
                                        }
                                    }
                                }
                                setOnPreparedListener { readyPlayer ->
                                    isPrepared = true
                                    videoW = readyPlayer.videoWidth
                                    videoH = readyPlayer.videoHeight
                                    applyCenterCrop(textureView.width, textureView.height)

                                    val isFg = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                                    val vol = if (isFg && latestSoundEnabled && !latestUserPaused) latestVolume else 0f
                                    readyPlayer.setVolume(vol, vol)
                                    runCatching {
                                        if (kotlin.math.abs(latestSpeed - 1.0f) > 0.01f) {
                                            readyPlayer.playbackParams = readyPlayer.playbackParams.setSpeed(latestSpeed)
                                        }
                                    }
                                    if (isFg && !latestUserPaused) {
                                        readyPlayer.start()
                                    } else {
                                        // Render frame 1 cleanly without playing audio in background or while paused
                                        readyPlayer.seekTo(1)
                                    }
                                }
                                setOnErrorListener { _, _, _ -> true }
                                prepareAsync()
                            }
                            playerRef = mp
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                        applyCenterCrop(width, height)
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        runCatching { playerRef?.setVolume(0f, 0f) }
                        runCatching { if (isPrepared) playerRef?.stop() }
                        runCatching { playerRef?.release() }
                        playerRef = null
                        isPrepared = false
                        runCatching { surfaceRef?.release() }
                        surfaceRef = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
