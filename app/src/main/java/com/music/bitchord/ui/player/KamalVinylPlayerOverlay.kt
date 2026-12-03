package com.music.bitchord.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.music.bitchord.R
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen Vinyl Turntable Player modeled after the editorial red vinyl screen:
 * rotating matte-black record with album-art label, animated silver tonearm,
 * T / Download row, bold transport controls, crisp linear seekbar, and repeat/shuffle.
 */
@Composable
fun KamalVinylPlayerOverlay(
    title: String,
    artist: String,
    thumbnailUrl: String?,
    accentHex: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    durationTextFallback: String,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    bgColor: Color,
    inkColor: Color,
    kamalAccent: Color,
    vinylRpmSpeed: Float,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekRatio: (Float) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    var showLyricsInfo by remember { mutableStateOf(false) }
    var downloadTapped by remember { mutableStateOf(false) }
    var seekPreviewOverride by remember { mutableFloatStateOf(-1f) }

    val progressRatio = when {
        seekPreviewOverride >= 0f -> seekPreviewOverride
        durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0.42f
    }

    val spinTransition = rememberInfiniteTransition(label = "vinylSpin")
    val spinDegrees by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (9000f / vinylRpmSpeed.coerceIn(0.25f, 3.0f)).roundToInt(),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vinylRotation",
    )

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 0f else -20f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "tonearmAngle",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Top Navigation & Subtle Kamal Mark
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = inkColor,
                    modifier = Modifier.size(24.dp),
                )
            }

            Image(
                painter = painterResource(id = R.drawable.kamal_lavender),
                contentDescription = "Kamal",
                colorFilter = ColorFilter.tint(inkColor.copy(alpha = 0.48f)),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(17.dp)
                    .width(64.dp),
            )

            IconButton(onClick = { showLyricsInfo = !showLyricsInfo }) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Track options",
                    tint = inkColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // 2. Spinning Vinyl Turntable + Metallic Silver Tonearm
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(312.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Matte black record + concentric grooves
            Box(
                modifier = Modifier
                    .size(274.dp)
                    .graphicsLayer {
                        if (isPlaying) rotationZ = spinDegrees
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1F1D24), Color(0xFF0A090C)),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                    // Specular diagonal vinyl sheen
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to Color.White.copy(alpha = 0.04f),
                            0.18f to Color.White.copy(alpha = 0.13f),
                            0.36f to Color.Transparent,
                            0.65f to Color.White.copy(alpha = 0.10f),
                            0.85f to Color.Transparent,
                            1.0f to Color.White.copy(alpha = 0.04f),
                        ),
                        radius = radius * 0.96f,
                        center = center,
                    )
                    // Subtle concentric grooves
                    for (rFactor in listOf(0.56f, 0.64f, 0.72f, 0.80f, 0.88f, 0.94f)) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = radius * rFactor,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }

                // Album artwork center label
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF28173F))
                        .border(2.dp, kamalAccent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = thumbnailUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            bgColor.copy(alpha = 0.85f),
                                            Color(0xFF1A102B),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title.take(2).uppercase(),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    // Center spindle hole
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(1.5.dp, Color.Black.copy(alpha = 0.45f), CircleShape),
                    )
                }
            }

            // Realistic brushed metallic Tonearm pivoting from top-right onto the record
            Canvas(
                modifier = Modifier
                    .size(292.dp)
                    .align(Alignment.Center),
            ) {
                val pivot = Offset(size.width * 0.89f, size.height * 0.34f)
                rotate(degrees = tonearmAngle, pivot = pivot) {
                    // Counterweight & mount base
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE4E4E7), Color(0xFF71717A)),
                            center = pivot,
                            radius = 18.dp.toPx(),
                        ),
                        radius = 15.dp.toPx(),
                        center = pivot,
                    )
                    drawCircle(
                        color = Color(0xFF18181B),
                        radius = 6.dp.toPx(),
                        center = pivot,
                    )

                    val armPath = Path().apply {
                        moveTo(pivot.x, pivot.y + 6.dp.toPx())
                        lineTo(pivot.x - 4.dp.toPx(), size.height * 0.57f)
                        quadraticTo(
                            pivot.x - 10.dp.toPx(),
                            size.height * 0.67f,
                            size.width * 0.68f,
                            size.height * 0.72f,
                        )
                    }
                    // Arm shadow
                    drawPath(
                        path = armPath,
                        color = Color.Black.copy(alpha = 0.28f),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Metallic silver arm
                    drawPath(
                        path = armPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFF4F4F5), Color(0xFFA1A1AA), Color(0xFFE4E4E7)),
                        ),
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Headshell cartridge
                    drawLine(
                        color = Color(0xFFE4E4E7),
                        start = Offset(size.width * 0.71f, size.height * 0.705f),
                        end = Offset(size.width * 0.64f, size.height * 0.735f),
                        strokeWidth = 9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = kamalAccent,
                        radius = 2.6.dp.toPx(),
                        center = Offset(size.width * 0.64f, size.height * 0.735f),
                    )
                }
            }

            // Optional sleek Lyrics / Info overlay toggled via "T"
            AnimatedVisibility(
                visible = showLyricsInfo,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180)),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xEC110C1E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { showLyricsInfo = false },
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "KAMAL NOW PLAYING",
                            fontSize = 10.5.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = kamalAccent,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$title\n$artist",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap anywhere to return to vinyl view",
                            color = Color(0xFFA298BE),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // 3. T / Artist + Song Title / Download row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { showLyricsInfo = !showLyricsInfo },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "T",
                    color = if (showLyricsInfo) kamalAccent else inkColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = artist.ifBlank { "Kamal Artist" },
                    color = inkColor.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title.ifBlank { "Select a track" },
                    color = inkColor,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = { downloadTapped = !downloadTapped },
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    imageVector = if (downloadTapped) Icons.Rounded.Check else Icons.Rounded.Download,
                    contentDescription = "Download",
                    tint = if (downloadTapped) kamalAccent else inkColor,
                    modifier = Modifier.size(23.dp),
                )
            }
        }

        // 4. Bold Geometric Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous",
                    tint = inkColor,
                    modifier = Modifier.size(40.dp),
                )
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(72.dp),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = inkColor,
                    modifier = Modifier.size(54.dp),
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next",
                    tint = inkColor,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        // 5. Crisp Linear Seekbar + Timestamps
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            seekPreviewOverride = ratio
                            onSeekRatio(ratio)
                            seekPreviewOverride = -1f
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                // Background track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(inkColor.copy(alpha = 0.24f)),
                )
                // Active track
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressRatio)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(inkColor),
                )
                // Vertical chunky playhead knob matching the red mockup
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressRatio.coerceAtLeast(0.01f)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(3, 0) }
                            .width(5.dp)
                            .height(15.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(inkColor),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (durationMs > 0L) formatTimeMs(positionMs) else "0:00",
                    color = inkColor.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (durationMs > 0L) formatTimeMs(durationMs) else durationTextFallback,
                    color = inkColor.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // 6. Repeat & Shuffle Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleRepeat) {
                val active = repeatMode != Player.REPEAT_MODE_OFF
                Icon(
                    imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = "Repeat",
                    tint = if (active) inkColor else inkColor.copy(alpha = 0.58f),
                    modifier = Modifier.size(23.dp),
                )
            }

            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (shuffleEnabled) inkColor else inkColor.copy(alpha = 0.58f),
                    modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
