package com.music.bitchord.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.music.bitchord.data.remote.KamalNavBarConfig
import com.music.bitchord.data.remote.KamalNavTabConfig
import com.music.bitchord.data.remote.KamalRemoteHomeRepository
import com.music.bitchord.data.remote.KamalRemoteHomeState
import com.music.bitchord.playback.PlayerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DefaultBgTop = Color(0xFF160F29)
private val DefaultBgBottom = Color(0xFF05030A)
private val DefaultSurface = Color(0xFF171128)
private val DefaultNavSurface = Color(0xFF0D0818)
private val DefaultLavender = Color(0xFFA78BFA)
private val DefaultLavenderSoft = Color(0xFFC4B5FD)
private val ShellMuted = Color(0xFF9F96B8)

private fun shapeForRadius(radiusDp: Int): Shape =
    if (radiusDp >= 900) CircleShape else RoundedCornerShape(radiusDp.coerceAtLeast(0).dp)

private fun optionalBorder(widthDp: Float, color: Color): BorderStroke? =
    if (widthDp > 0.05f) BorderStroke(widthDp.dp, color) else null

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

    val bgTop = KamalRemoteHomeRepository.parseHexColor(config.theme.bgTopHex, DefaultBgTop)
    val bgBottom = KamalRemoteHomeRepository.parseHexColor(config.theme.bgBottomHex, DefaultBgBottom)
    val themeAccent = KamalRemoteHomeRepository.parseHexColor(config.theme.accentHex, DefaultLavender)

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
                Brush.verticalGradient(colors = listOf(bgTop, bgBottom)),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            KamalHomeHeader(
                showLogo = config.header.showLogo,
                logoHeightDp = config.header.logoHeightDp,
                badgeText = config.header.badgeText.ifBlank { "Kamal" },
                badgeCornerDp = config.header.badgeCornerDp,
                showSyncDot = config.header.showSyncDot,
                version = config.version,
                accentColor = themeAccent,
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
                                accentColor = themeAccent,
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
                                version = config.version,
                            )
                        }
                    }
                }
            }

            if (config.miniPlayer.visible) {
                KamalMotionBox(
                    key = "${config.version}_player_${config.miniPlayer.entranceAnim}_${config.miniPlayer.idleAnim}",
                    entranceAnim = config.miniPlayer.entranceAnim,
                    idleAnim = config.miniPlayer.idleAnim,
                    durationMs = config.miniPlayer.animDurationMs,
                    delayMs = 80,
                ) { pulseAlpha ->
                    KamalLiveMiniPlayer(
                        config = config.miniPlayer,
                        playerState = playerState,
                        pulseAlpha = pulseAlpha,
                        onTogglePlayPause = {
                            controller?.let { mediaController ->
                                if (playerState.isPlaying) mediaController.pause() else mediaController.play()
                            }
                        },
                        onSkipNext = { controller?.seekToNextMediaItem() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (config.miniPlayer.floating) config.miniPlayer.horizontalMarginDp.dp else 0.dp,
                                end = if (config.miniPlayer.floating) config.miniPlayer.horizontalMarginDp.dp else 0.dp,
                                top = 6.dp,
                                bottom = config.miniPlayer.bottomMarginDp.dp,
                            ),
                    )
                }
            }

            KamalMotionBox(
                key = "${config.version}_nav_${config.navBar.entranceAnim}_${config.navBar.idleAnim}",
                entranceAnim = config.navBar.entranceAnim,
                idleAnim = config.navBar.idleAnim,
                durationMs = config.navBar.animDurationMs,
                delayMs = 110,
            ) { pulseAlpha ->
                KamalDynamicBottomNav(
                    navBar = config.navBar,
                    tabs = visibleTabs,
                    selectedTabId = selectedTabId,
                    pulseAlpha = pulseAlpha,
                    onSelectTab = { selectedTabId = it },
                )
            }
        }
    }
}

@Composable
private fun KamalMotionBox(
    key: Any,
    entranceAnim: String,
    idleAnim: String,
    durationMs: Int,
    delayMs: Int = 0,
    content: @Composable (pulseAlpha: Float) -> Unit,
) {
    val entranceProgress = remember(key) {
        Animatable(if (entranceAnim == "none") 1f else 0f)
    }

    LaunchedEffect(key) {
        if (entranceAnim != "none") {
            if (delayMs > 0) delay(delayMs.toLong())
            if (entranceAnim == "spring_slide" || entranceAnim == "scale_pop") {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                )
            } else {
                entranceProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMs = durationMs.coerceIn(120, 1600), easing = FastOutSlowInEasing),
                )
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "kamalIdleMotion")
    val breatheScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (idleAnim == "breathe") 1.022f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breatheScale",
    )
    val floatOffsetDp by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (idleAnim == "float") -4.5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatOffset",
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = if (idleAnim == "pulse_glow" || idleAnim == "shimmer") 1f else 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseGlow",
    )

    val p = entranceProgress.value
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = if (entranceAnim == "none") 1f else p.coerceIn(0f, 1f)
            when (entranceAnim) {
                "fade_up" -> translationY = (1f - p) * 26.dp.toPx()
                "spring_slide" -> translationX = (1f - p) * 32.dp.toPx()
                "scale_pop" -> {
                    val s = 0.88f + (0.12f * p)
                    scaleX = s * breatheScale
                    scaleY = s * breatheScale
                }
            }
            if (entranceAnim != "scale_pop" && idleAnim == "breathe") {
                scaleX = breatheScale
                scaleY = breatheScale
            }
            if (idleAnim == "float") {
                translationY += floatOffsetDp.dp.toPx()
            }
        },
    ) {
        content(if (idleAnim == "pulse_glow" || idleAnim == "shimmer") pulseGlow else 0.78f)
    }
}

@Composable
private fun KamalHomeHeader(
    showLogo: Boolean,
    logoHeightDp: Int,
    badgeText: String,
    badgeCornerDp: Int,
    showSyncDot: Boolean,
    version: Int,
    accentColor: Color,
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
        if (showLogo) {
            Image(
                painter = painterResource(id = R.drawable.kamal_lavender),
                contentDescription = "Kamal",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(logoHeightDp.coerceIn(16, 48).dp)
                    .width((logoHeightDp * 3.4f).dp),
            )
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            shape = shapeForRadius(badgeCornerDp),
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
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
                        color = DefaultLavenderSoft,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                } else if (showSyncDot) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isLiveFromWeb) Color(0xFF86EFAC) else DefaultLavenderSoft),
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = "$badgeText · v$version",
                    color = DefaultLavenderSoft,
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
            item(key = "hero_${config.version}") {
                KamalMotionBox(
                    key = "${config.version}_hero_${config.hero.entranceAnim}_${config.hero.idleAnim}",
                    entranceAnim = config.hero.entranceAnim,
                    idleAnim = config.hero.idleAnim,
                    durationMs = config.hero.animDurationMs,
                    delayMs = 20,
                ) { pulseAlpha ->
                    LiveHeroBannerCard(
                        hero = config.hero,
                        pulseAlpha = pulseAlpha,
                        onCtaClick = { onNavigateTab(config.hero.ctaTab) },
                    )
                }
            }
        }

        itemsIndexed(
            items = config.sections,
            key = { index, sec -> "${config.version}_${index}_${sec.id}_${sec.title}" },
        ) { secIndex, section ->
            LiveHomeSectionBlock(
                version = config.version,
                sectionIndex = secIndex,
                section = section,
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun LiveHeroBannerCard(
    hero: KamalHomeHeroConfig,
    pulseAlpha: Float,
    onCtaClick: () -> Unit,
) {
    val accent = KamalRemoteHomeRepository.parseHexColor(hero.accentHex, DefaultLavender)
    val gradEnd = KamalRemoteHomeRepository.parseHexColor(hero.gradientEndHex, Color(0xFF100B1E))
    val borderCol = KamalRemoteHomeRepository.parseHexColor(hero.borderHex, accent)
    val shape = shapeForRadius(hero.cornerRadiusDp)
    val centered = hero.alignment.equals("center", ignoreCase = true)

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = optionalBorder(hero.borderWidthDp, borderCol.copy(alpha = (0.42f * pulseAlpha).coerceIn(0.15f, 1f))),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = hero.minHeightDp.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f * hero.surfaceAlpha),
                            DefaultSurface.copy(alpha = hero.surfaceAlpha),
                            gradEnd.copy(alpha = hero.surfaceAlpha),
                        ),
                    ),
                )
                .padding(hero.paddingDp.dp),
            contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
        ) {
            Column(
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                if (hero.eyebrow.isNotBlank()) {
                    Text(
                        text = hero.eyebrow.uppercase(),
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = DefaultLavenderSoft,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = hero.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
                if (hero.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hero.subtitle,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFC8C0DF),
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    )
                }
                if (hero.ctaLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onCtaClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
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
private fun LiveHomeSectionBlock(
    version: Int,
    sectionIndex: Int,
    section: KamalHomeSectionConfig,
) {
    val gap = section.spacingDp.coerceIn(4, 32).dp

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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    itemsIndexed(section.items) { idx, item ->
                        KamalMotionBox(
                            key = "${version}_${sectionIndex}_${idx}_${section.entranceAnim}_${section.idleAnim}",
                            entranceAnim = section.entranceAnim,
                            idleAnim = section.idleAnim,
                            durationMs = section.animDurationMs,
                            delayMs = idx * section.staggerMs,
                        ) { pulseAlpha ->
                            LiveStyledCard(item = item, section = section, pulseAlpha = pulseAlpha, fullWidth = false)
                        }
                    }
                }
            }

            "SPOTLIGHT" -> {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    section.items.forEachIndexed { idx, item ->
                        KamalMotionBox(
                            key = "${version}_${sectionIndex}_${idx}_${section.entranceAnim}_${section.idleAnim}",
                            entranceAnim = section.entranceAnim,
                            idleAnim = section.idleAnim,
                            durationMs = section.animDurationMs,
                            delayMs = idx * section.staggerMs,
                        ) { pulseAlpha ->
                            LiveStyledCard(item = item, section = section, pulseAlpha = pulseAlpha, fullWidth = true)
                        }
                    }
                }
            }

            "GRID" -> {
                val rows = section.items.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    rows.forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            pair.forEachIndexed { colIdx, item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    KamalMotionBox(
                                        key = "${version}_${sectionIndex}_${rowIdx}_${colIdx}_${section.entranceAnim}",
                                        entranceAnim = section.entranceAnim,
                                        idleAnim = section.idleAnim,
                                        durationMs = section.animDurationMs,
                                        delayMs = (rowIdx * 2 + colIdx) * section.staggerMs,
                                    ) { pulseAlpha ->
                                        LiveStyledCard(item = item, section = section, pulseAlpha = pulseAlpha, fullWidth = true)
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            "CHIPS" -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    itemsIndexed(section.items) { idx, item ->
                        val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, DefaultLavender)
                        val chipShape = shapeForRadius(section.cornerRadiusDp)
                        KamalMotionBox(
                            key = "${version}_${sectionIndex}_${idx}_${section.entranceAnim}_${section.idleAnim}",
                            entranceAnim = section.entranceAnim,
                            idleAnim = section.idleAnim,
                            durationMs = section.animDurationMs,
                            delayMs = idx * section.staggerMs,
                        ) { pulseAlpha ->
                            Surface(
                                shape = chipShape,
                                color = accent.copy(alpha = 0.18f * section.surfaceAlpha),
                                border = optionalBorder(section.borderWidthDp, accent.copy(alpha = 0.40f * pulseAlpha)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = resolveIcon(item.icon),
                                        contentDescription = null,
                                        tint = DefaultLavenderSoft,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    section.items.forEachIndexed { idx, item ->
                        KamalMotionBox(
                            key = "${version}_${sectionIndex}_${idx}_${section.entranceAnim}_${section.idleAnim}",
                            entranceAnim = section.entranceAnim,
                            idleAnim = section.idleAnim,
                            durationMs = section.animDurationMs,
                            delayMs = idx * section.staggerMs,
                        ) { pulseAlpha ->
                            LiveListRow(item = item, section = section, pulseAlpha = pulseAlpha)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStyledCard(
    item: KamalHomeItemConfig,
    section: KamalHomeSectionConfig,
    pulseAlpha: Float,
    fullWidth: Boolean,
) {
    val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, DefaultLavender)
    val cardShape = shapeForRadius(section.cornerRadiusDp)
    val innerArtShape = shapeForRadius((section.cornerRadiusDp - 6).coerceAtLeast(4))
    val widthModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(section.cardWidthDp.dp)

    Surface(
        shape = cardShape,
        color = Color(0xFF140F24).copy(alpha = section.surfaceAlpha),
        border = optionalBorder(section.borderWidthDp, accent.copy(alpha = (0.34f * pulseAlpha).coerceIn(0.12f, 1f))),
        modifier = widthModifier.heightIn(min = section.cardHeightDp.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((section.cardHeightDp * 0.54f).coerceIn(48f, 120f).dp)
                    .clip(innerArtShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.45f),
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
                            color = DefaultLavenderSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Icon(
                    imageVector = resolveIcon(item.icon),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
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
private fun LiveListRow(
    item: KamalHomeItemConfig,
    section: KamalHomeSectionConfig,
    pulseAlpha: Float,
) {
    val accent = KamalRemoteHomeRepository.parseHexColor(item.accentHex, DefaultLavender)
    val rowShape = shapeForRadius(section.cornerRadiusDp)
    val iconShape = shapeForRadius((section.cornerRadiusDp * 0.6f).toInt().coerceIn(4, 24))

    Surface(
        shape = rowShape,
        color = Color(0xFF140F24).copy(alpha = section.surfaceAlpha),
        border = optionalBorder(section.borderWidthDp, accent.copy(alpha = (0.30f * pulseAlpha).coerceIn(0.10f, 1f))),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = section.cardHeightDp.coerceIn(56, 120).dp),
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
                    .clip(iconShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = resolveIcon(item.icon),
                    contentDescription = null,
                    tint = DefaultLavenderSoft,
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
                        color = DefaultLavenderSoft,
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
    accentColor: Color,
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
                color = Color(0xFF140F24),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (signedIn) "WEB ACCOUNT" else "OFFLINE MODE",
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = DefaultLavenderSoft,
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
                                containerColor = accentColor.copy(alpha = 0.2f),
                                contentColor = DefaultLavenderSoft,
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
    version: Int,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
        itemsIndexed(sections) { idx, section ->
            LiveHomeSectionBlock(version = version, sectionIndex = idx, section = section)
        }
    }
}

@Composable
private fun KamalLiveMiniPlayer(
    config: KamalMiniPlayerConfig,
    playerState: PlayerState,
    pulseAlpha: Float,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playerState.song
    val accent = KamalRemoteHomeRepository.parseHexColor(config.accentHex, DefaultLavender)
    val surfaceColor = KamalRemoteHomeRepository.parseHexColor(config.surfaceHex, DefaultSurface)
    val borderColor = KamalRemoteHomeRepository.parseHexColor(config.borderHex, accent)
    val playerShape = if (config.floating) shapeForRadius(config.cornerRadiusDp) else RoundedCornerShape(0.dp)
    val artShape = shapeForRadius(config.artCornerDp)

    val progress = if (playerState.durationMs > 0L) {
        (playerState.position.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier,
        shape = playerShape,
        color = surfaceColor.copy(alpha = config.surfaceAlpha),
        border = optionalBorder(
            config.borderWidthDp,
            borderColor.copy(alpha = (0.34f * pulseAlpha).coerceIn(0.12f, 1f)),
        ),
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
                        .clip(artShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.36f),
                                    Color(0xFF281D45),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = DefaultLavenderSoft,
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
                val barHeight = config.progressHeightDp.coerceIn(1, 8).dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .background(accent.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(if (song != null) 0.04f else 0f))
                            .height(barHeight)
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun KamalDynamicBottomNav(
    navBar: KamalNavBarConfig,
    tabs: List<KamalNavTabConfig>,
    selectedTabId: String,
    pulseAlpha: Float,
    onSelectTab: (String) -> Unit,
) {
    val surfaceColor = KamalRemoteHomeRepository.parseHexColor(navBar.surfaceHex, DefaultNavSurface)
    val accent = KamalRemoteHomeRepository.parseHexColor(navBar.accentHex, DefaultLavender)
    val borderColor = KamalRemoteHomeRepository.parseHexColor(navBar.borderHex, accent)
    val navShape = if (navBar.floating) shapeForRadius(navBar.cornerRadiusDp.coerceAtLeast(16)) else RoundedCornerShape(0.dp)
    val pillShape = shapeForRadius(navBar.indicatorCornerDp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = if (navBar.floating) navBar.horizontalMarginDp.dp else 0.dp,
                end = if (navBar.floating) navBar.horizontalMarginDp.dp else 0.dp,
                bottom = if (navBar.floating) navBar.bottomMarginDp.dp else 0.dp,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = navShape,
            color = surfaceColor.copy(alpha = 0.96f),
            border = if (navBar.floating) {
                optionalBorder(navBar.borderWidthDp, borderColor.copy(alpha = 0.28f * pulseAlpha))
            } else {
                null
            },
        ) {
            Column {
                if (!navBar.floating && navBar.borderWidthDp > 0f) {
                    HorizontalDivider(
                        thickness = navBar.borderWidthDp.dp,
                        color = borderColor.copy(alpha = 0.16f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(navBar.heightDp.coerceIn(48, 88).dp)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.id == selectedTabId
                        val tint by animateColorAsState(
                            targetValue = if (selected) accent else ShellMuted,
                            animationSpec = tween(180),
                            label = "navTint",
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) accent.copy(alpha = 0.20f) else Color.Transparent,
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
                                    .clip(pillShape)
                                    .background(pillColor)
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resolveIcon(tab.icon),
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            if (navBar.showLabels) {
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
    }
}

private fun resolveIcon(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "home" -> Icons.Rounded.Home
    "search" -> Icons.Rounded.Search
    "library" -> Icons.Rounded.LibraryMusic
    "explore" -> Icons.Rounded.Explore
    "radio" -> Icons.Rounded.Radio
    "favorite" -> Icons.Rounded.Favorite
    "person" -> Icons.Rounded.Person
    "settings" -> Icons.Rounded.Settings
    "album" -> Icons.Rounded.Album
    "queue" -> Icons.Rounded.QueueMusic
    "headphones" -> Icons.Rounded.Headphones
    else -> Icons.Rounded.MusicNote
}
