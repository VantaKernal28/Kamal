package com.music.bitchord.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import com.music.bitchord.R
import com.music.bitchord.data.remote.KamalHomeHeroConfig
import com.music.bitchord.data.remote.KamalHomeItemConfig
import com.music.bitchord.data.remote.KamalHomeSectionConfig
import com.music.bitchord.data.remote.KamalMiniPlayerConfig
import com.music.bitchord.data.remote.KamalNavTabConfig
import com.music.bitchord.data.remote.KamalRemoteHomeRepository
import com.music.bitchord.data.remote.KamalRemoteHomeState
import com.music.bitchord.playback.PlayerState
import kotlinx.coroutines.launch

private val ShellTopGlow = Color(0xFF160F29)
private val ShellObsidian = Color(0xFF090612)
private val ShellDeep = Color(0xFF05030A)
private val ShellSurface = Color(0xFF171128)
private val ShellCard = Color(0xFF140F24)
private val ShellNavSurface = Color(0xFF0D0818)
private val ShellLavender = Color(0xFFA78BFA)
private val ShellLavenderSoft = Color(0xFFC4B5FD)
private val ShellMuted = Color(0xFF9F96B8)

@Composable
fun KamalHomeShell(
    displayName: String,
    accountEmail: String,
    signedIn: Boolean,
    controller: MediaController?,
    playerState: PlayerState,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val remoteState by KamalRemoteHomeRepository.state.collectAsStateWithLifecycle()
    val config = remoteState.config
    val visibleTabs = remember(config.navTabs) {
        config.navTabs.filter { it.visible }.ifEmpty {
            listOf(KamalNavTabConfig(id = "home", label = "Home", icon = "home", visible = true))
        }
    }

    var selectedTabId by rememberSaveable { mutableStateOf(visibleTabs.first().id) }

    LaunchedEffect(visibleTabs) {
        if (visibleTabs.none { it.id == selectedTabId }) {
            selectedTabId = visibleTabs.first().id
        }
    }

    LaunchedEffect(Unit) {
        KamalRemoteHomeRepository.refreshFromWeb(context)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ShellTopGlow, ShellObsidian, ShellDeep),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            KamalHomeHeader(
                badgeText = config.header.badgeText.ifBlank { "Kamal" },
                version = config.version,
                isRefreshing = remoteState.isRefreshing,
                isLiveFromWeb = remoteState.isLiveFromWeb,
                onRefresh = {
                    scope.launch { KamalRemoteHomeRepository.refreshFromWeb(context) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = selectedTabId,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(170))
                    },
                    label = "kamalDynamicTabContent",
                ) { activeTabId ->
                    when (activeTabId) {
                        visibleTabs.first().id -> {
                            LiveHomeFeed(
                                displayName = displayName,
                                remoteState = remoteState,
                                onNavigateTab = { targetTab ->
                                    if (visibleTabs.any { it.id == targetTab }) {
                                        selectedTabId = targetTab
                                    }
                                },
                            )
                        }

                        "library", "person", "settings" -> {
                            AccountAndStudioTab(
                                tabTitle = visibleTabs.firstOrNull { it.id == activeTabId }?.label ?: "Library",
                                displayName = displayName,
                                accountEmail = accountEmail,
                                signedIn = signedIn,
                                remoteState = remoteState,
                                onRefreshConfig = {
                                    scope.launch { KamalRemoteHomeRepository.refreshFromWeb(context) }
                                },
                                onSignOut = onSignOut,
                            )
                        }

                        else -> {
                            SecondaryTabOverview(
                                tab = visibleTabs.firstOrNull { it.id == activeTabId },
                                sections = config.sections,
                            )
                        }
                    }
                }
            }

            if (config.miniPlayer.visible) {
                KamalLiveMiniPlayer(
                    config = config.miniPlayer,
                    playerState = playerState,
                    onTogglePlayPause = {
                        controller?.let { mediaController ->
                            if (playerState.isPlaying) {
                                mediaController.pause()
                            } else {
                                mediaController.play()
                            }
                        }
                    },
                    onSkipNext = {
                        controller?.seekToNextMediaItem()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            KamalDynamicBottomNav(
                tabs = visibleTabs,
                selectedTabId = selectedTabId,
                onSelectTab = { selectedTabId = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun KamalHomeHeader(
    badgeText: String,
    version: Int,
    isRefreshing: Boolean,
    isLiveFromWeb: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Image(
            painter = painterResource(id = R.drawable.kamal_lavender),
            contentDescription = "Kamal",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(28.dp)
                .width(96.dp),
        )

        Surface(
            shape = CircleShape,
            color = ShellLavender.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, ShellLavender.copy(alpha = 0.28f)),
            modifier = Modifier.clickable(onClick = onRefresh),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.6.dp,
                        color = ShellLavenderSoft,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isLiveFromWeb) Color(0xFF86EFAC) else ShellLavenderSoft),
                    )
                }
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "$badgeText · v$version",
                    color = ShellLavenderSoft,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun LiveHomeFeed(
    displayName: String,
    remoteState: KamalRemoteHomeState,
    onNavigateTab: (String) -> Unit,
) {
    val config = remoteState.config
    val cleanName = displayName.ifBlank { "Listener" }
    val greeting = config.header.greetingTemplate.replace("{name}", cleanName)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                if (config.header.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = config.header.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShellMuted,
                    )
                }
            }
        }

        if (config.hero.visible) {
            item {
                LiveHeroBannerCard(
                    hero = config.hero,
                    onCtaClick = { onNavigateTab(config.hero.ctaTab) },
                )
            }
        }

        items(
            items = config.sections,
            key = { "${it.id}_${it.title}" },
        ) { section ->
            LiveHomeSectionBlock(section = section)
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun LiveHeroBannerCard(
    hero: KamalHomeHeroConfig,
    onCtaClick: () -> Unit,
) {
    val accent = KamalRemoteHomeRepository.parseHexColor(hero.accentHex, ShellLavender)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ShellSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.28f),
                            ShellCard,
                            Color(0xFF100B1E),
                        ),
                    ),
                )
                .padding(20.dp),
        ) {
            Column {
                if (hero.eyebrow.isNotBlank()) {
                    Text(
                        text = hero.eyebrow.uppercase(),
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShellLavenderSoft,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = hero.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                if (hero.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hero.subtitle,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFC8C0DF),
                    )
                }
                if (hero.ctaLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onCtaClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShellLavenderSoft,
                            contentColor = Color(0xFF120A24),
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = hero.ctaLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHomeSectionBlock(section: KamalHomeSectionConfig) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = section.title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        when (section.style.uppercase()) {
            "CARDS" -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(section.items) { item ->
                        LiveCarouselCard(item = item)
                    }
                }
            }

            "CHIPS" -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(section.items) { item ->
                        val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, ShellLavender)
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
                        ) {
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    section.items.forEach { item ->
                        LiveListRow(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCarouselCard(item: KamalHomeItemConfig) {
    val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, ShellLavender)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ShellCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        modifier = Modifier.width(156.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.42f),
                                Color(0xFF22173D),
                            ),
                        ),
                    )
                    .padding(10.dp),
            ) {
                if (item.badge.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA0D0818),
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Text(
                            text = item.badge,
                            color = ShellLavenderSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.BottomEnd),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    color = ShellMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LiveListRow(item: KamalHomeItemConfig) {
    val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, ShellLavender)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ShellCard,
        border = BorderStroke(1.dp, Color(0xFF281F44)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = ShellLavenderSoft,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        color = ShellMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.badge.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = item.badge,
                        color = ShellLavenderSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountAndStudioTab(
    tabTitle: String,
    displayName: String,
    accountEmail: String,
    signedIn: Boolean,
    remoteState: KamalRemoteHomeState,
    onRefreshConfig: () -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = tabTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ShellCard,
                border = BorderStroke(1.dp, ShellLavender.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (signedIn) "WEB ACCOUNT" else "OFFLINE MODE",
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShellLavenderSoft,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = displayName.ifBlank { "Listener" },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    if (accountEmail.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = accountEmail,
                            fontSize = 13.sp,
                            color = ShellMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRefreshConfig,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShellLavender.copy(alpha = 0.2f),
                                contentColor = ShellLavenderSoft,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Studio (v${remoteState.config.version})", fontSize = 12.5.sp)
                        }

                        if (signedIn) {
                            Button(
                                onClick = onSignOut,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0x33F87171),
                                    contentColor = Color(0xFFFCA5A5),
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Out", fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryTabOverview(
    tab: KamalNavTabConfig?,
    sections: List<KamalHomeSectionConfig>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = tab?.label ?: "Explore",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Synced live from Kamal Web Studio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShellMuted,
                )
            }
        }
        items(sections) { section ->
            LiveHomeSectionBlock(section = section)
        }
    }
}

@Composable
private fun KamalLiveMiniPlayer(
    config: KamalMiniPlayerConfig,
    playerState: PlayerState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playerState.song
    val accent = KamalRemoteHomeRepository.parseHexColor(config.accentHex, ShellLavender)
    val progress = if (playerState.durationMs > 0L) {
        (playerState.position.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = ShellSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.34f),
                                    Color(0xFF281D45),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = ShellLavenderSoft,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: config.idleTitle.ifBlank { "Not playing" },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song?.artist?.ifBlank { null } ?: config.idleSubtitle.ifBlank { "Ready" },
                        color = ShellMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    enabled = playerState.hasNext,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = if (playerState.hasNext) Color.White else ShellMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (config.showProgress) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(accent.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(if (song != null) 0.04f else 0f))
                            .height(2.dp)
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun KamalDynamicBottomNav(
    tabs: List<KamalNavTabConfig>,
    selectedTabId: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = ShellNavSurface.copy(alpha = 0.98f),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = ShellLavender.copy(alpha = 0.14f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab.id == selectedTabId
                    val tint by animateColorAsState(
                        targetValue = if (selected) ShellLavenderSoft else ShellMuted,
                        animationSpec = tween(180),
                        label = "navTint",
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) ShellLavender.copy(alpha = 0.18f) else Color.Transparent,
                        animationSpec = tween(180),
                        label = "navPill",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(tab.id) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillColor)
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = navIconFor(tab.icon),
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

private fun navIconFor(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "home" -> Icons.Rounded.Home
    "search" -> Icons.Rounded.Search
    "library" -> Icons.Rounded.LibraryMusic
    "explore" -> Icons.Rounded.Explore
    "radio" -> Icons.Rounded.Radio
    "favorite" -> Icons.Rounded.Favorite
    "person" -> Icons.Rounded.Person
    "settings" -> Icons.Rounded.Settings
    else -> Icons.Rounded.Home
}
