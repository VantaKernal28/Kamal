package com.music.bitchord.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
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
import com.music.bitchord.auth.KamalWebAuth
import com.music.bitchord.auth.KamalWebAuthResult
import com.music.bitchord.auth.KamalWebResetResult
import com.music.bitchord.auth.WebSessionMode
import com.music.bitchord.auth.YtMusicLoginScreen
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.ic_google_g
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
 * - [AuthFlowStep.LAUNCH]: Plays `garden_kamal_grow.mp4` (`0..3364ms`), cuts seamlessly
 *   into looping `garden_kamal_visit.mp4` (butterfly), and reveals the Start button.
 * - [AuthFlowStep.WARNING]: On Start, plays the second half of `garden_kamal_grow.mp4`
 *   (`3364..5997ms`) while fading the background smoothly to black and revealing the
 *   developer notice + Continue underneath the centered Kamal wordmark.
 * - [AuthFlowStep.AUTH_GATE] <-> [AuthFlowStep.LOGIN]/[AuthFlowStep.SIGN_UP]:
 *   The lavender gradient returns with the persistent `kamal_lavender.png` wordmark
 *   which smoothly moves/scales into the top header (alongside a persistent Back button)
 *   and centers back when returning.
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
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableStateOf(AuthFlowStep.LAUNCH) }
    var previousStep by remember { mutableStateOf(AuthFlowStep.LAUNCH) }
    var googleSheetOpen by remember { mutableStateOf(false) }
    var forgotPasswordOpen by remember { mutableStateOf(false) }

    var showStartButton by remember { mutableStateOf(false) }
    var recedeAlmostDone by remember { mutableStateOf(false) }
    var recedeFinished by remember { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }

    // Shared form state
    var formName by rememberSaveable { mutableStateOf(initialName) }
    var formEmail by rememberSaveable { mutableStateOf("") }
    var formPassword by rememberSaveable { mutableStateOf("") }
    var formConfirmPassword by rememberSaveable { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(true) }
    var authError by remember { mutableStateOf<String?>(null) }

    fun navigateTo(next: AuthFlowStep) {
        previousStep = step
        authError = null
        authLoading = false
        if (next == AuthFlowStep.WARNING || next == AuthFlowStep.LAUNCH) {
            recedeAlmostDone = false
            recedeFinished = false
        }
        step = next
    }

    // Safety fallback so Start and Warning notice reveal even on low-end decoders
    LaunchedEffect(step) {
        if (step == AuthFlowStep.LAUNCH && !showStartButton) {
            delay(3600L)
            showStartButton = true
        }
        if (step == AuthFlowStep.WARNING && !recedeAlmostDone) {
            delay(2050L)
            recedeAlmostDone = true
        }
        if (step == AuthFlowStep.WARNING && !recedeFinished) {
            delay(2750L)
            recedeFinished = true
        }
    }

    BackHandler(enabled = step != AuthFlowStep.LAUNCH || googleSheetOpen || forgotPasswordOpen) {
        when {
            googleSheetOpen -> googleSheetOpen = false
            forgotPasswordOpen -> forgotPasswordOpen = false
            step == AuthFlowStep.LOGIN || step == AuthFlowStep.SIGN_UP -> navigateTo(AuthFlowStep.AUTH_GATE)
            step == AuthFlowStep.AUTH_GATE -> navigateTo(AuthFlowStep.WARNING)
            step == AuthFlowStep.WARNING -> navigateTo(AuthFlowStep.LAUNCH)
        }
    }

    val idleTransition = rememberInfiniteTransition(label = "logoIdleBreath")
    val idleGlowState = idleTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idleGlowScale",
    )

    val returningToGateFromAuth =
        step == AuthFlowStep.AUTH_GATE &&
            (previousStep == AuthFlowStep.LOGIN || previousStep == AuthFlowStep.SIGN_UP)

    val gradientLoopAlphaState = animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH -> 0f
            AuthFlowStep.WARNING -> 0f
            AuthFlowStep.AUTH_GATE -> 1f
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> 0.08f
        },
        animationSpec = when {
            returningToGateFromAuth -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
            step == AuthFlowStep.AUTH_GATE -> tween(durationMillis = 760, easing = FastOutSlowInEasing)
            else -> tween(durationMillis = 540, easing = FastOutSlowInEasing)
        },
        label = "gradientLoopAlpha",
    )

    val blackScrimAlphaState = animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH -> 0f
            AuthFlowStep.WARNING -> 1.0f
            AuthFlowStep.AUTH_GATE -> 0.22f
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> 0.96f
        },
        animationSpec = when {
            step == AuthFlowStep.WARNING -> tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            returningToGateFromAuth -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
            step == AuthFlowStep.AUTH_GATE -> tween(durationMillis = 760, easing = FastOutSlowInEasing)
            else -> tween(durationMillis = 500, easing = FastOutSlowInEasing)
        },
        label = "blackScrimAlpha",
    )

    val cornerGlowAlphaState = animateFloatAsState(
        targetValue = if (step == AuthFlowStep.LOGIN || step == AuthFlowStep.SIGN_UP) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (returningToGateFromAuth) 260 else 560,
            easing = FastOutSlowInEasing,
        ),
        label = "cornerGlowAlpha",
    )

    val gardenPlayerAlphaState = animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH -> 1f
            AuthFlowStep.WARNING -> if (recedeFinished) 0f else 1f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
        label = "gardenPlayerAlpha",
    )

    val wordmarkAlphaState = animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.LAUNCH -> 0f
            AuthFlowStep.WARNING -> if (recedeAlmostDone || recedeFinished) 1f else 0f
            AuthFlowStep.AUTH_GATE, AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> 1f
        },
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "wordmarkAlpha",
    )

    val centerAuraAlphaState = animateFloatAsState(
        targetValue = when (step) {
            AuthFlowStep.AUTH_GATE -> 0.34f
            AuthFlowStep.WARNING -> if (recedeAlmostDone || recedeFinished) 0.14f else 0f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "centerAuraVisibility",
    )

    val isAuthForm = step == AuthFlowStep.LOGIN || step == AuthFlowStep.SIGN_UP

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0619))
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            },
    ) {
        val screenHeight = maxHeight
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // 1. Looping lavender gradient video backdrop (mounted once leaving LAUNCH to keep LAUNCH decoders free)
        if (step != AuthFlowStep.LAUNCH || gradientLoopAlphaState.value > 0.01f) {
            LoopingLavenderBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = gradientLoopAlphaState.value },
            )
        }

        // 2. Smooth black veil (pure #000000 fade-out on Warning, deep obsidian on Login/SignUp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black, alpha = blackScrimAlphaState.value)
                },
        )

        // 3. Soft upper-left ambient lavender glow on Login & Sign Up
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = cornerGlowAlphaState.value },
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

        val settleWarningOffsetY = if (step == AuthFlowStep.WARNING && (recedeAlmostDone || recedeFinished)) (-52).dp else 0.dp

        // 4. Two-part Floral Kamal Garden Video Player (LAUNCH -> Start -> WARNING recede)
        if (step == AuthFlowStep.LAUNCH || step == AuthFlowStep.WARNING || gardenPlayerAlphaState.value > 0.01f) {
            val gardenOffsetYState = animateDpAsState(
                targetValue = settleWarningOffsetY,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "gardenOffsetY",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = gardenPlayerAlphaState.value
                        translationY = gardenOffsetYState.value.toPx()
                    },
                contentAlignment = Alignment.Center,
            ) {
                KamalGardenPlayer(
                    phase = if (step == AuthFlowStep.LAUNCH) {
                        GardenVideoPhase.BLOOM_AND_VISIT
                    } else {
                        GardenVideoPhase.RECEDE_AND_END
                    },
                    onBloomReady = { showStartButton = true },
                    onRecedeAlmostDone = { recedeAlmostDone = true },
                    onRecedeComplete = { recedeFinished = true },
                )
            }
        }

        // 5. Persistent Kamal Wordmark (takes over cleanly after garden recede, stays across Auth Gate / Login / Sign Up)
        val targetLogoOffsetY = when (step) {
            AuthFlowStep.LAUNCH -> 0.dp
            AuthFlowStep.WARNING -> settleWarningOffsetY
            AuthFlowStep.AUTH_GATE -> 0.dp
            AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> -(screenHeight / 2f) + statusBarTop + 34.dp
        }
        val targetLogoScale = if (isAuthForm) 0.38f else 1.0f

        val logoPositionYState = animateDpAsState(
            targetValue = targetLogoOffsetY,
            animationSpec = if (step == AuthFlowStep.WARNING) {
                tween(durationMillis = 700, easing = FastOutSlowInEasing)
            } else {
                spring(dampingRatio = 0.86f, stiffness = 280f)
            },
            label = "persistentLogoY",
        )
        val logoStateScaleState = animateFloatAsState(
            targetValue = targetLogoScale,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 280f),
            label = "persistentLogoScale",
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .size(340.dp)
                    .graphicsLayer {
                        translationY = logoPositionYState.value.toPx()
                        val s = idleGlowState.value
                        scaleX = s
                        scaleY = s
                        alpha = centerAuraAlphaState.value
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

            Image(
                painter = painterResource(id = R.drawable.kamal_lavender),
                contentDescription = "Kamal",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .widthIn(max = 300.dp)
                    .graphicsLayer {
                        alpha = wordmarkAlphaState.value
                        scaleX = logoStateScaleState.value
                        scaleY = logoStateScaleState.value
                        translationY = logoPositionYState.value.toPx()
                    },
            )
        }

        // 6. Persistent Top Back Button for Login & Sign Up (never fades out when switching Login <-> Sign Up)
        AnimatedVisibility(
            visible = isAuthForm,
            enter = fadeIn(tween(260, delayMillis = 120)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                IconButton(
                    onClick = { navigateTo(AuthFlowStep.AUTH_GATE) },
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
        }

        // 7. Stage-specific interactive foreground controls
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val quickReturn = targetState == AuthFlowStep.AUTH_GATE &&
                    (initialState == AuthFlowStep.LOGIN || initialState == AuthFlowStep.SIGN_UP)
                val switchAuthMode = (initialState == AuthFlowStep.LOGIN && targetState == AuthFlowStep.SIGN_UP) ||
                    (initialState == AuthFlowStep.SIGN_UP && targetState == AuthFlowStep.LOGIN)
                when {
                    switchAuthMode -> fadeIn(tween(240, delayMillis = 80)) togetherWith fadeOut(tween(160))
                    quickReturn -> fadeIn(tween(340, delayMillis = 100, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(200, easing = FastOutSlowInEasing))
                    else -> fadeIn(tween(420, delayMillis = 180, easing = FastOutSlowInEasing)) togetherWith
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
                    visible = recedeAlmostDone || recedeFinished,
                    onContinueClick = { navigateTo(AuthFlowStep.AUTH_GATE) },
                )

                AuthFlowStep.AUTH_GATE -> AuthGateContent(
                    onListenOffline = onListenOffline,
                    onSignUpClick = { navigateTo(AuthFlowStep.SIGN_UP) },
                    onLogInClick = { navigateTo(AuthFlowStep.LOGIN) },
                )

                AuthFlowStep.LOGIN, AuthFlowStep.SIGN_UP -> {
                    val isSignUp = currentStep == AuthFlowStep.SIGN_UP
                    AuthFormBody(
                        isSignUp = isSignUp,
                        isLoading = authLoading,
                        name = formName,
                        onNameChange = { formName = it; authError = null },
                        email = formEmail,
                        onEmailChange = { formEmail = it; authError = null },
                        password = formPassword,
                        onPasswordChange = { formPassword = it; authError = null },
                        confirmPassword = formConfirmPassword,
                        onConfirmPasswordChange = { formConfirmPassword = it; authError = null },
                        acceptedTerms = acceptedTerms,
                        onToggleTerms = { acceptedTerms = !acceptedTerms; authError = null },
                        rememberMe = rememberMe,
                        onToggleRememberMe = { rememberMe = !rememberMe },
                        errorMessage = authError,
                        onForgotPassword = { forgotPasswordOpen = true },
                        onSwitchMode = {
                            if (!authLoading) {
                                navigateTo(if (isSignUp) AuthFlowStep.LOGIN else AuthFlowStep.SIGN_UP)
                            }
                        },
                        onGoogleClick = {
                            focusManager.clearFocus()
                            googleSheetOpen = true
                        },
                        onSubmit = {
                            if (authLoading) return@AuthFormBody
                            focusManager.clearFocus()
                            if (isSignUp) {
                                if (formPassword != formConfirmPassword) {
                                    authError = "Passwords do not match."
                                    return@AuthFormBody
                                }
                                if (!acceptedTerms) {
                                    authError = "Please accept the Terms of Use & Privacy Policy."
                                    return@AuthFormBody
                                }
                                authError = null
                                authLoading = true
                                scope.launch {
                                    val res = KamalWebAuth.signUp(context, formName, formEmail, formPassword)
                                    authLoading = false
                                    when (res) {
                                        is KamalWebAuthResult.Error -> authError = res.message
                                        is KamalWebAuthResult.Success -> {
                                            authError = null
                                            onProfileSubmit(res.user.displayName)
                                            onFinish()
                                        }
                                    }
                                }
                            } else {
                                authError = null
                                authLoading = true
                                scope.launch {
                                    val res = KamalWebAuth.logIn(context, formEmail, formPassword, rememberMe)
                                    authLoading = false
                                    when (res) {
                                        is KamalWebAuthResult.Error -> authError = res.message
                                        is KamalWebAuthResult.Success -> {
                                            authError = null
                                            onProfileSubmit(res.user.displayName)
                                            onFinish()
                                        }
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        // 8. Reverted smooth fade + vertical slide Google Sign-In modal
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

        // 9. Forgot Password modal wired to KamalLocalAuth
        AnimatedVisibility(
            visible = forgotPasswordOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            ForgotPasswordModal(
                initialEmail = formEmail,
                onDismiss = { forgotPasswordOpen = false },
                onResetSuccess = { updatedEmail ->
                    formEmail = updatedEmail
                    formPassword = ""
                    forgotPasswordOpen = false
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
    visible: Boolean,
    onContinueClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(580, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 12 },
                animationSpec = tween(620, easing = CinematicResolveEasing),
            ),
        exit = fadeOut(tween(240, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 186.dp),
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

@Composable
private fun AuthFormBody(
    isSignUp: Boolean,
    isLoading: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    acceptedTerms: Boolean,
    onToggleTerms: () -> Unit,
    rememberMe: Boolean,
    onToggleRememberMe: () -> Unit,
    errorMessage: String?,
    onForgotPassword: () -> Unit,
    onSwitchMode: () -> Unit,
    onGoogleClick: () -> Unit,
    onSubmit: () -> Unit,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(top = 68.dp, start = 24.dp, end = 24.dp),
    ) {
        val minContentHeight = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minContentHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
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
                            "Create your Kamal profile to save your sessions and get started."
                        } else {
                            "Log in with your Kamal email and password to continue."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = Color(0xFFA298BE),
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    if (isSignUp) {
                        KamalAuthInputField(
                            value = name,
                            onValueChange = { onNameChange(it.take(36)) },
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
                        onValueChange = onEmailChange,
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
                        onValueChange = onPasswordChange,
                        placeholder = "Your Password",
                        leadingIcon = Icons.Rounded.Lock,
                        isPassword = true,
                        passwordVisible = passwordVisible,
                        onTogglePassword = { passwordVisible = !passwordVisible },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isSignUp) ImeAction.Next else ImeAction.Done,
                        ),
                        onDone = { if (!isSignUp) onSubmit() },
                    )

                    if (isSignUp) {
                        Spacer(modifier = Modifier.height(12.dp))
                        KamalAuthInputField(
                            value = confirmPassword,
                            onValueChange = onConfirmPasswordChange,
                            placeholder = "Confirm Password",
                            leadingIcon = Icons.Rounded.Lock,
                            isPassword = true,
                            passwordVisible = confirmPasswordVisible,
                            onTogglePassword = { confirmPasswordVisible = !confirmPasswordVisible },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            onDone = onSubmit,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isSignUp) {
                        KamalCheckboxRow(
                            checked = acceptedTerms,
                            onToggle = onToggleTerms,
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
                                onToggle = onToggleRememberMe,
                                label = buildAnnotatedString { append("Remember Me") },
                            )
                            Text(
                                text = "Forgot Password?",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color(0xFFC4B5FD),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onForgotPassword)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                            color = Color(0xFFFCA5A5),
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onSubmit,
                        enabled = !isLoading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC4B5FD),
                            contentColor = Color(0xFF110A22),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF110A22),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isSignUp) "Creating Account..." else "Signing In...",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        } else {
                            Text(
                                text = if (isSignUp) "Sign Up" else "Log In",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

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

                    Spacer(modifier = Modifier.height(16.dp))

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

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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

                Text(
                    text = "Kamal · Under active development. Bypassing provider restrictions is strictly prohibited.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    ),
                    color = Color(0xFF6B6287),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 14.dp),
                )
            }
        }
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
    var mountWebView by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(180L)
        mountWebView = true
    }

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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (!mountWebView) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = Color(0xFFC4B5FD),
                    )
                } else {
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
private fun ForgotPasswordModal(
    initialEmail: String,
    onDismiss: () -> Unit,
    onResetSuccess: (email: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var code by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var codeSent by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC805030B))
            .imePadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF130D24))
                .border(1.dp, Color(0xFF332854), RoundedCornerShape(24.dp))
                .padding(22.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Reset Password",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFB5ACCF),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (!codeSent) {
                    "Enter your registered Kamal email to receive a 6-digit verification code."
                } else {
                    "Enter the 6-digit code sent to your inbox and pick a new password."
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = Color(0xFFA298BE),
            )

            Spacer(modifier = Modifier.height(18.dp))

            KamalAuthInputField(
                value = email,
                onValueChange = { email = it; error = null },
                placeholder = "Registered Email",
                leadingIcon = Icons.Rounded.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = if (codeSent) ImeAction.Next else ImeAction.Done,
                ),
            )

            if (codeSent) {
                Spacer(modifier = Modifier.height(12.dp))

                KamalAuthInputField(
                    value = code,
                    onValueChange = { code = it.take(8); error = null },
                    placeholder = "6-Digit Code",
                    leadingIcon = Icons.Rounded.Shield,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                )

                Spacer(modifier = Modifier.height(12.dp))

                KamalAuthInputField(
                    value = newPassword,
                    onValueChange = { newPassword = it; error = null },
                    placeholder = "New Password (6+ chars)",
                    leadingIcon = Icons.Rounded.Lock,
                    isPassword = true,
                    passwordVisible = showPassword,
                    onTogglePassword = { showPassword = !showPassword },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                )
            }

            if (infoMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = infoMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = Color(0xFF86EFAC),
                )
            }

            if (error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = Color(0xFFFCA5A5),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (loading) return@Button
                    error = null
                    loading = true
                    scope.launch {
                        if (!codeSent) {
                            val res = KamalWebAuth.requestPasswordReset(context, email)
                            loading = false
                            when (res) {
                                is KamalWebResetResult.Error -> error = res.message
                                is KamalWebResetResult.Success -> {
                                    infoMessage = res.message
                                    codeSent = true
                                }
                            }
                        } else {
                            val res = KamalWebAuth.confirmPasswordReset(context, email, code, newPassword)
                            loading = false
                            when (res) {
                                is KamalWebResetResult.Error -> error = res.message
                                is KamalWebResetResult.Success -> {
                                    onResetSuccess(email.trim().lowercase())
                                }
                            }
                        }
                    }
                },
                enabled = !loading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC4B5FD),
                    contentColor = Color(0xFF110A22),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF110A22),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (!codeSent) "Sending Code..." else "Updating...")
                } else {
                    Text(
                        text = if (!codeSent) "Send Reset Code" else "Verify & Update Password",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }

            if (!codeSent) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Already have a reset code?",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color(0xFFC4B5FD),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { codeSent = true; error = null }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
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
    label: AnnotatedString,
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
private fun StartPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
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
                scaleX = pressScaleState.value
                scaleY = pressScaleState.value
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
