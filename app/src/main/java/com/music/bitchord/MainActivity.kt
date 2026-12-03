package com.music.bitchord

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.music.bitchord.auth.KamalLocalAuth
import com.music.bitchord.auth.WebSessionMode
import com.music.bitchord.data.listentogether.JamInviteLink
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.MusicLink
import com.music.bitchord.playback.PlayerDeepLink
import com.music.bitchord.playback.rememberMediaController
import com.music.bitchord.playback.rememberPlayerState
import com.music.bitchord.ui.MainViewModel
import com.music.bitchord.ui.home.KamalHomeShell
import com.music.bitchord.ui.onboarding.KamalOnboardingExperience
import com.music.bitchord.ui.theme.KamalTheme
import com.music.bitchord.ui.theme.SystemBarIcons

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PlayerDeepLink.consume(intent)
        JamInviteLink.consume(intent)
        MusicLink.consume(intent)

        setContent {
            KamalTheme {
                SystemBarIcons(darkIcons = false)
                KamalApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PlayerDeepLink.consume(intent)
        JamInviteLink.consume(intent)
        MusicLink.consume(intent)
    }
}

@Composable
private fun KamalApp(
    viewModel: MainViewModel = viewModel(),
) {
    val controller = rememberMediaController()
    val playerState = rememberPlayerState(controller)
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val onboardingComplete by AppSettings.onboardingComplete.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = onboardingComplete,
        transitionSpec = {
            fadeIn(tween(480)) togetherWith fadeOut(tween(360))
        },
        label = "kamalRootState",
        modifier = Modifier.fillMaxSize(),
    ) { completed ->
        if (!completed) {
            KamalOnboardingExperience(
                initialName = remember {
                    ListenTogether.nickname().ifBlank { account?.name.orEmpty() }
                },
                onProfileSubmit = { chosenName ->
                    ListenTogether.setNickname(chosenName)
                },
                onGoogleSessionCaptured = { session, onResult ->
                    viewModel.onWebSession(session, WebSessionMode.SIGN_IN, onResult)
                },
                onListenOffline = {
                    AppSettings.setOnboardingComplete()
                },
                onFinish = {
                    AppSettings.setOnboardingComplete()
                },
            )
        } else {
            val context = LocalContext.current
            val localAccount = remember(completed) { KamalLocalAuth.activeAccount(context) }
            KamalHomeShell(
                displayName = ListenTogether.nickname()
                    .ifBlank { localAccount?.displayName.orEmpty() }
                    .ifBlank { account?.name.orEmpty() },
                signedIn = signedIn || localAccount != null,
                controller = controller,
                playerState = playerState,
            )
        }
    }
}
