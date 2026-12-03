package com.music.bitchord.ui.onboarding

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.auth.CapturedSession
import com.music.bitchord.auth.WebSessionMode
import com.music.bitchord.auth.YtMusicLoginScreen
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.ic_google_g
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuthFlowStep {
    LAUNCH,
    WARNING,
    AUTH_GATE,
    LOGIN,
    SIGN_UP,
}

private val CinematicResolveEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SmoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Unified Launch, Warning, Auth Gate, Log In, and Sign Up experience:
 * - [LoopingLavenderBackground] stays mounted continuously so ExoPlayer never stutters.
 * - The single `kamal_lavender.png` wordmark forms cleanly on [AuthFlowStep.LAUNCH] and
 *   remains persistent across every step — never fading out, smoothly animating its
 *   position and scale into the top header on [AuthFlowStep.LOGIN]/[AuthFlowStep.SIGN_UP]
 *   and gliding back to center when returning to [AuthFlowStep.AUTH_GATE].
 */
@Composable
fun KamalOnboardingExperience(
    initialName: String,
    onProfileSubmit: (name: String) -> Unit,
    onGoogleSessionCaptured: (CapturedSession, onResult: (Boolean) -> Unit) -> Unit,
    onListenOffline: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableStateOf(AuthFlowStep.LAUNCH) }
    var previousStep by remember { mutableStateOf(AuthFlowStep.LAUNCH) }
    var googleSheetOpen by rememberSaveable { mutableStateOf(false) }

    // Persistent Sony-inspired launch formation values
    val logoAlpha = remember { Animatable(0f) }
    val logoFormationScale = remember { Animatable(1.24f) }
    val logoBlurProgress = remember { Animatable(1f) }
    val logoFormationOffsetY = remember { Animatable(22f) }
    val auraAlpha = remember { Animatable(0f) }
    val auraScale = remember { Animatable(0.6f) }
    var showStartButton by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    fun navigateTo(next: AuthFlowStep) {
        previousStep = step
        step = next
    }

    LaunchedEffect(Unit) {
        delay(180L)
        coroutineScope {
            launch {
                auraAlpha.animateTo(0.65f, animationSpec = tween(750, easing = FastOutSlowInEasing))
                auraAlpha.animateTo(0.28f, animationSpec = tween(900, easing = FastOutSlowInEasing))
            }
            launch {
                auraScale.animateTo(1.15f, animationSpec = tween(1400, easing = CinematicResolveEasing))
            }
            launch {
                logoAlpha.animateTo(1f, animationSpec = tween(1100, easing = FastOutSlowInEasing))
            }
            launch {
                logoFormationScale.animateTo(1f, animationSpec = tween(1450, easing = CinematicResolveEasing))
            }
            launch {
                logoBlurProgress.animateTo(0f, animationSpec = tween(1250, easing = CinematicResolveEasing))
            }
            launch {
                logoFormationOffsetY.animateTo(0f, animationSpec = tween(1300, easing = CinematicResolveEasing))
            }
        }
        delay(220L)
        showStartButton = true
    }

    BackHandler(enabled = step != AuthFlowStep.LAUNCH) {
        if (googleSheetOpen) {
            googleSheetOpen = false
        } else {
            when (step) {
                AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> navigateTo(AuthFlowStep.AUTH_GATE)
                AuthFlowStep.AUTH_GATE -> navigateTo(AuthFlowStep.WARNING)
                AuthFlowStep.WARNING -> navigateTo(AuthFlowStep.LAUNCH)
                AuthFlowStep.LAUNCH -> Unit
            }
        }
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

    // Smooth background darkness & ambient corner glow transitions
    val returningToGateFromAuth =
        step == AuthFlowStep.AUTH_GATE &&
            (previousStep == AuthFlowStep.LOGIN || previousStep == AuthFlowStep.SIGN_UP)

    val blackScrimAlpha by animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH -> 0.20f
            AuthFlowStep.WARNING -> 1.0f
            AuthFlowStep.AUTH_GATE -> 0.24f
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> 0.96f
        },
        animationSpec = when {
            step == AuthFlowStep.WARNING -> tween(durationMillis = 950, easing = FastOutSlowInEasing)
            returningToGateFromAuth -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
            step == AuthFlowStep.AUTH_GATE -> tween(durationMillis = 780, easing = FastOutSlowInEasing)
            else -> tween(durationMillis = 520, easing = FastOutSlowInEasing)
        },
        label = "blackScrimAlpha",
    )

    val cornerGlowAlpha by animateFloatAsState(
        targetValue = if (step == AuthFlowStep.LOGIN || step == AuthFlowStep.SIGN_UP) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (returningToGateFromAuth) 260 else 580,
            easing = FastOutSlowInEasing,
        ),
        label = "cornerGlowAlpha",
    )

    val centerAuraAlpha by animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH, AuthFlowStep.AUTH_GATE -> 1f
            AuthFlowStep.WARNING -> 0.12f
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> 0f
        },
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "centerAuraVisibility",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            },
    ) {
        val screenHeight = maxHeight
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // 1. Continuous looping lavender video backdrop
        LoopingLavenderBackground(modifier = Modifier.fillMaxSize())

        // 2. Smooth darkness veil (fades slowly to black on Warning, returns on Auth Gate, deepens on Login/SignUp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = blackScrimAlpha)),
        )

        // 3. Soft upper-left ambient lavender glow for Login & Sign Up (Image 3 dark obsidian aesthetic)
        if (cornerGlowAlpha > 0.01f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = cornerGlowAlpha },
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x527C5CE0),
                            Color(0x224C2F96),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.06f),
                        radius = size.maxDimension * 0.56f,
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.06f),
                    radius = size.maxDimension * 0.56f,
                )
            }
        }

        // 4. Persistent Kamal Logo (never fades out after formation — smoothly moves & scales)
        val isAuthForm = step == AuthFlowStep.LOGIN || step == AuthFlowStep.SIGN_UP
        val targetLogoOffsetY = when (step) {
            AuthFlowStep.LAUNCH -> 0.dp
            AuthFlowStep.WARNING -> (-52).dp
            AuthFlowStep.AUTH_GATE -> 0.dp
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> -(screenHeight / 2f) + statusBarTop + 34.dp
        }
        val targetLogoScale = if (isAuthForm) 0.38f else 1.0f

        val logoPositionY by animateDpAsState(
            targetValue = targetLogoOffsetY,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 270f),
            label = "persistentLogoY",
        )
        val logoStateScale by animateFloatAsState(
            targetValue = targetLogoScale,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 270f),
            label = "persistentLogoScale",
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            // Luminous emergence halo behind centered logo
            if (centerAuraAlpha > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .size(340.dp)
                        .graphicsLayer {
                            translationY = logoPositionY.toPx()
                            val s = auraScale.value * (if (showStartButton) idleGlow else 1f)
                            scaleX = s
                            scaleY = s
                            alpha = auraAlpha.value * centerAuraAlpha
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
            }

            val blurDp = (logoBlurProgress.value * 16f).dp
            val combinedScale = logoFormationScale.value * logoStateScale
            val logoModifier = Modifier
                .fillMaxWidth(0.68f)
                .widthIn(max = 300.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = combinedScale
                    scaleY = combinedScale
                    translationY = (logoFormationOffsetY.value * density) + logoPositionY.toPx()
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
        }

        // 5. Stage-specific interactive foreground controls
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val quickReturn = targetState == AuthFlowStep.AUTH_GATE &&
                    (initialState == AuthFlowStep.LOGIN || initialState == AuthFlowStep.SIGN_UP)
                if (quickReturn) {
                    fadeIn(tween(340, delayMillis = 100, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(200, easing = FastOutSlowInEasing))
                } else {
                    fadeIn(tween(420, delayMillis = 180, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(240, easing = FastOutSlowInEasing))
                }
            },
            label = "stageControls",
            modifier = Modifier.fillMaxSize(),
        ) { currentStep ->
            when (currentStep) {
                AuthFlowStep.LAUNCH -> LaunchOverlayControls(
                    visible = showStartButton,
                    onStartClick = { navigateTo(AuthFlowStep.WARNING) },
                )

                AuthFlowStep.WARNING -> WarningStepContent(
                    onContinueClick = { navigateTo(AuthFlowStep.AUTH_GATE) },
                )

                AuthFlowStep.AUTH_GATE -> AuthGateContent(
                    onListenOffline = onListenOffline,
                    onSignUpClick = { navigateTo(AuthFlowStep.SIGN_UP) },
                    onLogInClick = { navigateTo(AuthFlowStep.LOGIN) },
                )

                AuthFlowStep.LOGIN -> AuthFormScreen(
                    isSignUp = false,
                    initialName = initialName,
                    onBack = { navigateTo(AuthFlowStep.AUTH_GATE) },
                    onSwitchMode = { navigateTo(AuthFlowStep.SIGN_UP) },
                    onGoogleClick = { googleSheetOpen = true },
                    onFormSubmit = { submittedName ->
                        if (submittedName.isNotBlank()) onProfileSubmit(submittedName)
                        onFinish()
                    },
                )

                AuthFlowStep.SIGN_UP -> AuthFormScreen(
                    isSignUp = true,
                    initialName = initialName,
                    onBack = { navigateTo(AuthFlowStep.AUTH_GATE) },
                    onSwitchMode = { navigateTo(AuthFlowStep.LOGIN) },
                    onGoogleClick = { googleSheetOpen = true },
                    onFormSubmit = { submittedName ->
                        if (submittedName.isNotBlank()) onProfileSubmit(submittedName)
                        onFinish()
                    },
                )
            }
        }

        // 6. Integrated Kamal-themed Google Sign-In overlay
        AnimatedVisibility(
            visible = googleSheetOpen,
            enter = fadeIn(tween(280)) + slideInVertically(tween(360, easing = SmoothEase)) { it / 8 },
            exit = fadeOut(tween(220)) + slideOutVertically(tween(260)) { it / 8 },
            modifier = Modifier.fillMaxSize(),
        ) {
            IntegratedGoogleAuthModal(
                onClose = { googleSheetOpen = false },
                onGoogleSessionCaptured = onGoogleSessionCaptured,
                onFinish = {
                    googleSheetOpen = false
                    onFinish()
                },
            )
        }
    }
}

@Composable
private fun LaunchOverlayControls(
    visible: Boolean,
    onStartClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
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
    }
}

@Composable
private fun WarningStepContent(
    onContinueClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
    ) {
        // Positioned neatly under the centered Kamal logo
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 176.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF161026))
                    .border(1.dp, Color(0xFF332854), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = Color(0xFFC4B5FD),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "DEVELOPER NOTICE",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFC4B5FD),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "This app is currently under development, and any attempt to modify this app to bypass provider restrictions is strictly prohibited.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                ),
                color = Color(0xFFB5ACCF),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 310.dp),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                onClick = onContinueClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFEDE9FE),
                    contentColor = Color(0xFF130B24),
                ),
                contentPadding = PaddingValues(horizontal = 42.dp, vertical = 15.dp),
                modifier = Modifier.height(52.dp),
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AuthGateContent(
    onListenOffline: () -> Unit,
    onSignUpClick: () -> Unit,
    onLogInClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        // Small "Listen offline" pill at the top
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp)
                .clip(CircleShape)
                .background(Color(0xB818112B))
                .border(1.dp, Color(0x66C4B5FD), CircleShape)
                .clickable(onClick = onListenOffline)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = Color(0xFFC4B5FD),
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Listen offline",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color(0xFFEDE9FE),
            )
        }

        // Log In & Sign Up buttons anchored cleanly at the bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onSignUpClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC4B5FD),
                    contentColor = Color(0xFF110A22),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = "Sign Up",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }

            Button(
                onClick = onLogInClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xB818112B),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .border(1.dp, Color(0x55C4B5FD), CircleShape),
            ) {
                Text(
                    text = "Log In",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

/**
 * Login & Sign Up screen styled after the dark obsidian aesthetic (Image 3)
 * adapted to Kamal's lavender palette. The persistent top-center Kamal logo
 * sits in the header row next to the back button.
 */
@Composable
private fun AuthFormScreen(
    isSignUp: Boolean,
    initialName: String,
    onBack: () -> Unit,
    onSwitchMode: () -> Unit,
    onGoogleClick: () -> Unit,
    onFormSubmit: (name: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current

    fun attemptSubmit() {
        focusManager.clearFocus()
        if (isSignUp) {
            when {
                name.isBlank() -> errorMessage = "Please enter your name."
                email.isBlank() -> errorMessage = "Please enter your email."
                password.length < 6 -> errorMessage = "Password must be at least 6 characters."
                password != confirmPassword -> errorMessage = "Passwords do not match."
                !acceptedTerms -> errorMessage = "Please accept the Terms of Use & Privacy Policy."
                else -> {
                    errorMessage = null
                    onFormSubmit(name.trim())
                }
            }
        } else {
            when {
                email.isBlank() -> errorMessage = "Please enter your email."
                password.isBlank() -> errorMessage = "Please enter your password."
                else -> {
                    errorMessage = null
                    val derivedName = name.ifBlank { email.substringBefore("@").trim() }
                    onFormSubmit(derivedName)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp),
    ) {
        // Top row: Back button aligned horizontally with the persistent top-center logo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF151024))
                    .border(1.dp, Color(0xFF2D2448), RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isSignUp) "Create Your Account" else "Welcome Back!",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isSignUp) {
                    "Set up your Kamal profile and tune your listening space."
                } else {
                    "Log back in to continue listening on Kamal."
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = Color(0xFFA298BE),
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (isSignUp) {
                KamalAuthInputField(
                    value = name,
                    onValueChange = {
                        name = it.take(36)
                        errorMessage = null
                    },
                    placeholder = "Your Name",
                    leadingIcon = Icons.Rounded.Person,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            KamalAuthInputField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                placeholder = "Your Email",
                leadingIcon = Icons.Rounded.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            )

            Spacer(modifier = Modifier.height(12.dp))

            KamalAuthInputField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                placeholder = "Your Password",
                leadingIcon = Icons.Rounded.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onTogglePassword = { passwordVisible = !passwordVisible },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isSignUp) ImeAction.Next else ImeAction.Done,
                ),
                onDone = { if (!isSignUp) attemptSubmit() },
            )

            if (isSignUp) {
                Spacer(modifier = Modifier.height(12.dp))
                KamalAuthInputField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    placeholder = "Confirm Password",
                    leadingIcon = Icons.Rounded.Lock,
                    isPassword = true,
                    passwordVisible = confirmPasswordVisible,
                    onTogglePassword = { confirmPasswordVisible = !confirmPasswordVisible },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    onDone = { attemptSubmit() },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isSignUp) {
                KamalCheckboxRow(
                    checked = acceptedTerms,
                    onToggle = {
                        acceptedTerms = !acceptedTerms
                        errorMessage = null
                    },
                    label = buildAnnotatedString {
                        append("I accept the ")
                        withStyle(SpanStyle(color = Color(0xFFC4B5FD), fontWeight = FontWeight.Medium)) {
                            append("Terms of Use")
                        }
                        append(" & ")
                        withStyle(SpanStyle(color = Color(0xFFC4B5FD), fontWeight = FontWeight.Medium)) {
                            append("Privacy Policy")
                        }
                    },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    KamalCheckboxRow(
                        checked = rememberMe,
                        onToggle = { rememberMe = !rememberMe },
                        label = buildAnnotatedString { append("Remember Me") },
                    )
                    Text(
                        text = "Use Google instead",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color(0xFFC4B5FD),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onGoogleClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = Color(0xFFFCA5A5),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = { attemptSubmit() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC4B5FD),
                    contentColor = Color(0xFF110A22),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = if (isSignUp) "Sign Up" else "Log In",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Clean "or" divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF282040))
                Text(
                    text = "or",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = Color(0xFF8C82A8),
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF282040))
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Minimal circular Google Sign-In action (Image 3 style, wired to YouTube Music auth)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF151024))
                        .border(1.dp, Color(0xFF332854), CircleShape)
                        .clickable(onClick = onGoogleClick)
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.ic_google_g),
                        contentDescription = "Google Sign-In",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Continue with Google",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom mode switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isSignUp) "Already have an account? " else "Don't have an account yet? ",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = Color(0xFF9F96B8),
                )
                Text(
                    text = if (isSignUp) "Log In" else "Sign Up",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFC4B5FD),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onSwitchMode)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun KamalAuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDone: () -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) Color(0xFFC4B5FD) else Color(0xFF282040),
        animationSpec = tween(200),
        label = "authInputBorder",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF151024))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = if (focused || value.isNotEmpty()) Color(0xFFC4B5FD) else Color(0xFF7D7498),
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = Color(0xFF756C90),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(Color(0xFFC4B5FD)),
                visualTransformation = if (isPassword && !passwordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = keyboardOptions,
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (isPassword && onTogglePassword != null) {
            IconButton(
                onClick = onTogglePassword,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Toggle password",
                    tint = Color(0xFF9F96B8),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun KamalCheckboxRow(
    checked: Boolean,
    onToggle: () -> Unit,
    label: androidx.compose.ui.text.AnnotatedString,
) {
    val boxBg by animateColorAsState(
        targetValue = if (checked) Color(0xFFC4B5FD) else Color.Transparent,
        animationSpec = tween(180),
        label = "checkboxBg",
    )
    val boxBorder by animateColorAsState(
        targetValue = if (checked) Color(0xFFC4B5FD) else Color(0xFF564B7A),
        animationSpec = tween(180),
        label = "checkboxBorder",
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(boxBg)
                .border(1.5.dp, boxBorder, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF110A22),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = Color(0xFFA298BE),
        )
    }
}

@Composable
private fun IntegratedGoogleAuthModal(
    onClose: () -> Unit,
    onGoogleSessionCaptured: (CapturedSession, onResult: (Boolean) -> Unit) -> Unit,
    onFinish: () -> Unit,
) {
    var captureRequest by remember { mutableIntStateOf(0) }
    var pageReady by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var captureFailed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC06040C))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0E091B))
                .border(1.dp, Color(0xFF332854), RoundedCornerShape(24.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF140E26))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF231942)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFFC4B5FD),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Google Sign-In",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = if (pageReady) "Account ready — tap Confirm to finish" else "Link your YouTube Music account",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = if (pageReady) Color(0xFFC4B5FD) else Color(0xFF9F96B8),
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFD5CEE8),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            HorizontalDivider(color = Color(0x28C4B5FD))

            Box(modifier = Modifier.weight(1f)) {
                YtMusicLoginScreen(
                    mode = WebSessionMode.SIGN_IN,
                    captureRequest = captureRequest,
                    onPageReady = { ready ->
                        pageReady = ready
                        if (ready) captureFailed = false
                    },
                    onCaptureUnavailable = {
                        verifying = false
                        captureFailed = true
                    },
                    onCaptured = { session ->
                        onGoogleSessionCaptured(session) { accepted ->
                            verifying = false
                            if (accepted) {
                                onFinish()
                            } else {
                                captureFailed = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            AnimatedVisibility(
                visible = pageReady || captureFailed || verifying,
                enter = fadeIn(tween(240)) + slideInVertically(tween(260, easing = SmoothEase)) { it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF140E26))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (captureFailed) {
                        Text(
                            text = "Finish selecting your YouTube Music account above, then tap Confirm.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = {
                            if (!verifying) {
                                captureFailed = false
                                verifying = true
                                captureRequest++
                            }
                        },
                        enabled = !verifying,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEDE9FE),
                            contentColor = Color(0xFF130B24),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF130B24),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Connecting account...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Confirm & Finish",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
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
