package com.music.bitchord.ui.onboarding

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.music.bitchord.R
import kotlinx.coroutines.delay

enum class GardenVideoPhase {
    /** Plays first half of garden_kamal_grow (0..3364ms) then loops garden_kamal_visit (butterfly). */
    BLOOM_AND_VISIT,

    /** Plays second half of garden_kamal_grow (3364..5997ms) where the flowers recede/fade out. */
    RECEDE_AND_END,
}

private const val GROW_CUT_MS = 3_364L
private const val GROW_END_MS = 5_997L
private const val RECEDE_ALMOST_DONE_MS = 1_850L

/**
 * Plays Kamal's two-part floral garden animation using dual pre-buffered Media3
 * TextureView [PlayerView]s so transitions are tear-free and have zero prepare stall:
 * 1. [GardenVideoPhase.BLOOM_AND_VISIT]: clips `garden_kamal_grow.mp4` (`0..3364 ms`)
 *    and transitions gaplessly into looping `garden_kamal_visit.mp4` (butterfly).
 * 2. [GardenVideoPhase.RECEDE_AND_END]: immediately starts the pre-buffered
 *    `3364..5997 ms` recede clip without re-preparing, smoothly fading into pure black.
 */
@OptIn(UnstableApi::class)
@Composable
fun KamalGardenPlayer(
    phase: GardenVideoPhase,
    onBloomReady: () -> Unit,
    onRecedeAlmostDone: () -> Unit,
    onRecedeComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBloomReady by rememberUpdatedState(onBloomReady)
    val currentOnRecedeAlmostDone by rememberUpdatedState(onRecedeAlmostDone)
    val currentOnRecedeComplete by rememberUpdatedState(onRecedeComplete)

    val growUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.garden_kamal_grow}")
    }
    val visitUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.garden_kamal_visit}")
    }

    var recedeFirstFrameRendered by remember { mutableStateOf(false) }

    val bloomVisitPlayer = remember(context) {
        val growFirstHalf = MediaItem.Builder()
            .setUri(growUri)
            .setMediaId("grow_first")
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(0L)
                    .setEndPositionMs(GROW_CUT_MS)
                    .build(),
            )
            .build()
        val visitLoop = MediaItem.Builder()
            .setUri(visitUri)
            .setMediaId("visit_loop")
            .build()

        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaItems(listOf(growFirstHalf, visitLoop), true)
            playWhenReady = true
            prepare()
        }
    }

    val recedePlayer = remember(context) {
        val growSecondHalf = MediaItem.Builder()
            .setUri(growUri)
            .setMediaId("grow_second")
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(GROW_CUT_MS)
                    .setEndPositionMs(GROW_END_MS)
                    .build(),
            )
            .build()

        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaItem(growSecondHalf)
            playWhenReady = false
            prepare()
        }
    }

    DisposableEffect(bloomVisitPlayer, recedePlayer) {
        val bloomListener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem?.mediaId == "visit_loop") {
                    bloomVisitPlayer.repeatMode = Player.REPEAT_MODE_ONE
                    currentOnBloomReady()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    currentOnBloomReady()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                currentOnBloomReady()
            }
        }

        val recedeListener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                recedeFirstFrameRendered = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && phase == GardenVideoPhase.RECEDE_AND_END) {
                    currentOnRecedeAlmostDone()
                    currentOnRecedeComplete()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (phase == GardenVideoPhase.RECEDE_AND_END) {
                    currentOnRecedeAlmostDone()
                    currentOnRecedeComplete()
                }
            }
        }

        bloomVisitPlayer.addListener(bloomListener)
        recedePlayer.addListener(recedeListener)
        onDispose {
            bloomVisitPlayer.removeListener(bloomListener)
            recedePlayer.removeListener(recedeListener)
        }
    }

    LaunchedEffect(phase, bloomVisitPlayer, recedePlayer) {
        when (phase) {
            GardenVideoPhase.BLOOM_AND_VISIT -> {
                recedePlayer.pause()
                recedePlayer.seekTo(0L)
                bloomVisitPlayer.playWhenReady = true
                bloomVisitPlayer.play()
            }

            GardenVideoPhase.RECEDE_AND_END -> {
                recedePlayer.seekTo(0L)
                recedePlayer.playWhenReady = true
                recedePlayer.play()

                var firedAlmostDone = false
                // Hold bloomVisitPlayer until recede crossfade finishes, then pause it cleanly
                delay(240L)
                bloomVisitPlayer.pause()

                while (true) {
                    val pos = recedePlayer.currentPosition
                    if (!firedAlmostDone && pos >= RECEDE_ALMOST_DONE_MS) {
                        firedAlmostDone = true
                        currentOnRecedeAlmostDone()
                    }
                    if (recedePlayer.playbackState == Player.STATE_ENDED) {
                        if (!firedAlmostDone) currentOnRecedeAlmostDone()
                        currentOnRecedeComplete()
                        break
                    }
                    delay(40L)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, bloomVisitPlayer, recedePlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (phase == GardenVideoPhase.BLOOM_AND_VISIT) {
                        bloomVisitPlayer.play()
                    } else {
                        recedePlayer.play()
                    }
                }

                Lifecycle.Event.ON_PAUSE -> {
                    bloomVisitPlayer.pause()
                    recedePlayer.pause()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            bloomVisitPlayer.release()
            recedePlayer.release()
        }
    }

    val showRecede = phase == GardenVideoPhase.RECEDE_AND_END && recedeFirstFrameRendered
    val recedeLayerAlpha by animateFloatAsState(
        targetValue = if (showRecede) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "recedeLayerAlpha",
    )
    val vignetteDarkness by animateFloatAsState(
        targetValue = if (phase == GardenVideoPhase.RECEDE_AND_END) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "gardenVignetteDarkness",
    )

    Box(
        modifier = modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 390.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        TexturePlayerViewBox(
            exoPlayer = bloomVisitPlayer,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - recedeLayerAlpha },
        )

        TexturePlayerViewBox(
            exoPlayer = recedePlayer,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = recedeLayerAlpha },
        )

        // Smooth vignette blending the 1:1 #0D0619 frame cleanly into pure black when receding
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edgeColor = Color(
                red = 0x0D / 255f * (1f - vignetteDarkness),
                green = 0x06 / 255f * (1f - vignetteDarkness),
                blue = 0x19 / 255f * (1f - vignetteDarkness),
                alpha = 1f,
            )
            drawRect(
                brush = Brush.radialGradient(
                    0.56f to Color.Transparent,
                    0.96f to edgeColor,
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.56f,
                ),
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun TexturePlayerViewBox(
    exoPlayer: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(
                R.layout.kamal_texture_player_view,
                null,
                false,
            ) as PlayerView).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                setKeepContentOnPlayerReset(true)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        },
        onRelease = { view ->
            view.player = null
        },
        modifier = modifier,
    )
}
