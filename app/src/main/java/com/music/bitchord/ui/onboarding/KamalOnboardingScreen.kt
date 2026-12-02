package com.music.bitchord.ui.onboarding

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CinematicResolveEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Kamal Launch & Onboarding Screen:
 * - Plays `lavender_gradient_loop.mp4` continuously via [LoopingLavenderBackground].
 * - Animates `kamal_lavender.png` into sharp focus in the center of the screen
 *   with a Sony-inspired luminous emergence.
 * - Reveals the **Start** button smoothly once the formation settles.
 */
@Composable
fun KamalOnboardingScreen(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(1.24f) }
    val logoBlurProgress = remember { Animatable(1f) }
    val logoOffsetY = remember { Animatable(22f) }
    val auraAlpha = remember { Animatable(0f) }
    val auraScale = remember { Animatable(0.6f) }

    var showStartButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(180L)
        coroutineScope {
            // Luminous aura blooms out of the lavender motion backdrop
            launch {
                auraAlpha.animateTo(0.65f, animationSpec = tween(750, easing = FastOutSlowInEasing))
                auraAlpha.animateTo(0.28f, animationSpec = tween(900, easing = FastOutSlowInEasing))
            }
            launch {
                auraScale.animateTo(1.15f, animationSpec = tween(1400, easing = CinematicResolveEasing))
            }
            // Wordmark emerges into crisp center focus
            launch {
                logoAlpha.animateTo(1f, animationSpec = tween(1100, easing = FastOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(1f, animationSpec = tween(1450, easing = CinematicResolveEasing))
            }
            launch {
                logoBlurProgress.animateTo(0f, animationSpec = tween(1250, easing = CinematicResolveEasing))
            }
            launch {
                logoOffsetY.animateTo(0f, animationSpec = tween(1300, easing = CinematicResolveEasing))
            }
        }
        delay(220L)
        showStartButton = true
    }

    val idleTransition = rememberInfiniteTransition(label = "logoIdleBreath")
    val idleGlow by idleTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idleGlowScale",
    )

    Box(modifier = modifier.fillMaxSize()) {
        LoopingLavenderBackground(modifier = Modifier.fillMaxSize())

        // Soft radial vignette so center wordmark and Start CTA stay legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x33090612),
                            Color(0x99090612),
                        ),
                    ),
                ),
        )

        // Centered logo formation + post-animation Start CTA anchored underneath
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Luminous emergence halo behind kamal_lavender.png
            Canvas(
                modifier = Modifier
                    .size(340.dp)
                    .graphicsLayer {
                        val s = auraScale.value * (if (showStartButton) idleGlow else 1f)
                        scaleX = s
                        scaleY = s
                        alpha = auraAlpha.value
                    },
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x88C4B5FD),
                            Color(0x338B5CF6),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension / 2f,
                    ),
                )
            }

            // Logo remains centered vertically
            val blurDp = (logoBlurProgress.value * 16f).dp
            val logoModifier = Modifier
                .fillMaxWidth(0.68f)
                .widthIn(max = 300.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    translationY = logoOffsetY.value * density
                }
                .let { base ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.1.dp) {
                        base.blur(blurDp)
                    } else {
                        base
                    }
                }

            Image(
                painter = painterResource(id = R.drawable.kamal_lavender),
                contentDescription = "Kamal",
                contentScale = ContentScale.FillWidth,
                modifier = logoModifier,
            )

            // Start button appears smoothly below the centered logo once settled
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                AnimatedVisibility(
                    visible = showStartButton,
                    enter = fadeIn(tween(650, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = tween(700, easing = CinematicResolveEasing),
                        ) +
                        scaleIn(
                            initialScale = 0.92f,
                            animationSpec = tween(700, easing = CinematicResolveEasing),
                        ),
                ) {
                    StartPillButton(onClick = onStartClick)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun StartPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "startButtonScale",
    )

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 44.dp, vertical = 16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFEDE9FE),
            contentColor = Color(0xFF130B24),
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 2.dp,
        ),
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .border(
                width = 1.dp,
                color = Color(0x55FFFFFF),
                shape = CircleShape,
            ),
    ) {
        Text(
            text = "Start",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            ),
        )
    }
}
