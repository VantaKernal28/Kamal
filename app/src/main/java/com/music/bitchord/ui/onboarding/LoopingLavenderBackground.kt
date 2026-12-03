package com.music.bitchord.ui.onboarding

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen looping lavender gradient backdrop powered by Media3 [ExoPlayer]
 * playing `res/raw/lavender_gradient_loop.mp4`, backed by a live Compose
 * lavender gradient fallback so there is never a black frame on startup.
 */
@OptIn(UnstableApi::class)
@Composable
fun LoopingLavenderBackground(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var firstFrameRendered by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        val rawUri = Uri.parse("android.resource://${context.packageName}/${R.raw.lavender_gradient_loop}")
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(rawUri))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
            }

            override fun onPlayerError(error: PlaybackException) {
                firstFrameRendered = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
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

    val videoAlpha by animateFloatAsState(
        targetValue = if (firstFrameRendered) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "lavenderVideoAlpha",
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Fallback & pre-first-frame animated lavender mesh
        AnimatedLavenderFallback(modifier = Modifier.fillMaxSize())

        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(
                    R.layout.kamal_texture_player_view,
                    null,
                    false,
                ) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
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
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = videoAlpha },
        )
    }
}

@Composable
private fun AnimatedLavenderFallback(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lavenderFallback")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lavenderPhase",
    )

    Canvas(modifier = modifier) {
        drawRect(Color(0xFF090612))

        val cx1 = size.width * (0.5f + 0.28f * cos(phase))
        val cy1 = size.height * (0.36f + 0.18f * sin(phase))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x665B3899), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = size.maxDimension * 0.65f,
            ),
            radius = size.maxDimension * 0.65f,
            center = Offset(cx1, cy1),
        )

        val cx2 = size.width * (0.5f - 0.26f * sin(phase + 0.8f))
        val cy2 = size.height * (0.68f - 0.18f * cos(phase + 0.4f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x557E57C2), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = size.maxDimension * 0.6f,
            ),
            radius = size.maxDimension * 0.6f,
            center = Offset(cx2, cy2),
        )
    }
}
