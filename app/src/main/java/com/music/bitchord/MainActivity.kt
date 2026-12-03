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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
            KamalShellPlaceholder(
                displayName = ListenTogether.nickname()
                    .ifBlank { localAccount?.displayName.orEmpty() }
                    .ifBlank { account?.name.orEmpty() },
                signedIn = signedIn || localAccount != null,
                isPlaying = playerState.isPlaying,
            )
        }
    }
}

@Composable
private fun KamalShellPlaceholder(
    displayName: String,
    signedIn: Boolean,
    isPlaying: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = if (displayName.isNotBlank()) "Welcome, $displayName" else "Kamal",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (signedIn) "Google synced" else "Offline / local mode",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (isPlaying) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Media3 playback active",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
