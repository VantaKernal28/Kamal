package com.music.bitchord.ui.onboarding

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

enum class GardenVideoPhase {
    /** Plays first half of garden_kamal_grow (0..3364ms) then loops garden_kamal_visit (butterfly). */
    BLOOM_AND_VISIT,

    /** Plays second half of garden_kamal_grow (3364..5997ms) where the flowers recede/fade out. */
    RECEDE_AND_END,
}

private const val GROW_CUT_MS = 3_364L
private const val GROW_END_MS = 5_997L

/**
 * Plays Kamal's two-part floral garden animation using Media3 [ExoPlayer]:
 * 1. [GardenVideoPhase.BLOOM_AND_VISIT]: clips `garden_kamal_grow.mp4` at peak bloom
 *    (`3364 ms`) and transitions gaplessly into looping `garden_kamal_visit.mp4`
 *    (butterfly visiting the flowers).
 * 2. [GardenVideoPhase.RECEDE_AND_END]: on Start, plays the second half of
 *    `garden_kamal_grow.mp4` (`3364..5997 ms`) so the flowers fade away cleanly.
 */
@OptIn(UnstableApi::class)
@Composable
fun KamalGardenPlayer(
    phase: GardenVideoPhase,
    onBloomReady: () -> Unit,
    onRecedeComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBloomReady by rememberUpdatedState(onBloomReady)
    val currentOnRecedeComplete by rememberUpdatedState(onRecedeComplete)

    val growUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.garden_kamal_grow}")
    }
    val visitUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.garden_kamal_visit}")
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem?.mediaId == "visit_loop") {
                    exoPlayer.repeatMode = Player.REPEAT_MODE_ONE
                    currentOnBloomReady()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    when (exoPlayer.currentMediaItem?.mediaId) {
                        "grow_first", "visit_loop" -> currentOnBloomReady()
                        "grow_second" -> currentOnRecedeComplete()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                currentOnBloomReady()
                currentOnRecedeComplete()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(phase, exoPlayer) {
        when (phase) {
            GardenVideoPhase.BLOOM_AND_VISIT -> {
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

                exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
                exoPlayer.setMediaItems(listOf(growFirstHalf, visitLoop), true)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }

            GardenVideoPhase.RECEDE_AND_END -> {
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

                exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
                exoPlayer.setMediaItem(growSecondHalf)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            }
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 390.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(AndroidColor.parseColor("#0D0619"))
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
            modifier = Modifier.fillMaxSize(),
        )

        // Soft vignette around edges so the 1:1 #0D0619 frame blends seamlessly
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edgeColor = if (phase == GardenVideoPhase.RECEDE_AND_END) {
                Color.Black
            } else {
                Color(0xFF0D0619)
            }
            drawRect(
                brush = Brush.radialGradient(
                    0.58f to Color.Transparent,
                    0.98f to edgeColor,
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.56f,
                ),
            )
        }
    }
}
