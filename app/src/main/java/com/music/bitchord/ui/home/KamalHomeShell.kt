package com.music.bitchord.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.remote.KamalAppearanceConfig
import com.music.bitchord.data.remote.KamalEditorialArtist
import com.music.bitchord.data.remote.KamalEditorialTrack
import com.music.bitchord.data.remote.KamalEventConfig
import com.music.bitchord.data.remote.KamalGenreTab
import com.music.bitchord.data.remote.KamalNavTabConfig
import com.music.bitchord.data.remote.KamalNewSongCard
import com.music.bitchord.data.remote.KamalRemoteHomeRepository
import com.music.bitchord.playback.PlayerState
import com.music.bitchord.playback.playSongs
import com.music.bitchord.playback.toggleShuffle
import com.music.bitchord.ui.MainViewModel
import com.music.bitchord.ui.player.KamalVinylPlayerOverlay
import com.music.bitchord.ui.theme.SystemBarIcons
import kotlinx.coroutines.launch

private enum class EditorialMode(val label: String) {
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    NEW_SONGS("New songs"),
}

@Composable
fun KamalHomeShell(
    viewModel: MainViewModel,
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
    val ap = config.appearance

    val homeState by viewModel.home.collectAsStateWithLifecycle()
    val libraryState by viewModel.library.collectAsStateWithLifecycle()
    val searchQuery by viewModel.query.collectAsStateWithLifecycle()
    val searchResults by viewModel.results.collectAsStateWithLifecycle()

    val visibleTabs = remember(config.navTabs) {
        val base = config.navTabs.filter { it.visible }.toMutableList()
        if (base.none { it.id == "home" }) base.add(0, KamalNavTabConfig("home", "Home", "home", true))
        if (base.none { it.id == "search" }) base.add(KamalNavTabConfig("search", "Search", "search", true))
        if (base.none { it.id == "library" }) base.add(KamalNavTabConfig("library", "Your Library", "library", true))
        if (base.none { it.id == "kamal" }) base.add(KamalNavTabConfig("kamal", "Kamal", "kamal", true))
        if (base.none { it.id == "create" }) base.add(KamalNavTabConfig("create", "Create", "add", true))
        base
    }

    var selectedBottomTab by rememberSaveable { mutableStateOf("home") }
    var editorialMode by rememberSaveable { mutableStateOf(EditorialMode.ARTISTS) }
    var selectedGenreId by rememberSaveable { mutableStateOf("for_you") }
    var deckIndex by rememberSaveable { mutableIntStateOf(0) }
    var fullPlayerOpen by rememberSaveable { mutableStateOf(false) }
    var eventModalOpen by remember { mutableStateOf(false) }
    var likedLocal by remember { mutableStateOf(false) }

    // Fallback track state for offline/editorial showcase before YT Music plays a track
    val defaultHeroTrack = remember(config.editorial.tracks) {
        config.editorial.tracks.firstOrNull { it.title.equals("Go Ghost", ignoreCase = true) }
            ?: config.editorial.tracks.firstOrNull()
            ?: KamalEditorialTrack("t_4", "Go Ghost", "Jackson Wang", "k_pop", "02:20", "#E60C18")
    }
    var activePreviewTrack by remember(defaultHeroTrack) { mutableStateOf(defaultHeroTrack) }
    var previewPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        KamalRemoteHomeRepository.refreshFromWeb(context)
    }

    val homeBgColor = KamalRemoteHomeRepository.parseHexColor(ap.homeBgHex, Color(0xFFF2CA27))
    val homeInkColor = KamalRemoteHomeRepository.parseHexColor(ap.homeInkHex, Color(0xFF110D16))
    val newSongsBgColor = KamalRemoteHomeRepository.parseHexColor(ap.newSongsBgHex, Color(0xFFFAFAFA))
    val newSongsInkColor = KamalRemoteHomeRepository.parseHexColor(ap.newSongsInkHex, Color(0xFF110D16))
    val playerBgColor = KamalRemoteHomeRepository.parseHexColor(ap.playerBgHex, Color(0xFFE60C18))
    val playerInkColor = KamalRemoteHomeRepository.parseHexColor(ap.playerInkHex, Color(0xFF110D16))
    val kamalAccent = KamalRemoteHomeRepository.parseHexColor(ap.kamalAccentHex, Color(0xFFA78BFA))
    val miniPlayerBg = KamalRemoteHomeRepository.parseHexColor(ap.miniPlayerBgHex, Color(0xFF2A2632))
    val navBarBg = KamalRemoteHomeRepository.parseHexColor(ap.navBarBgHex, Color(0xFF121016))

    val targetCanvasBg = when {
        fullPlayerOpen -> playerBgColor
        selectedBottomTab == "home" && editorialMode == EditorialMode.NEW_SONGS -> newSongsBgColor
        selectedBottomTab == "home" -> homeBgColor
        else -> Color(0xFF0E0B16)
    }
    val targetCanvasInk = when {
        fullPlayerOpen -> playerInkColor
        selectedBottomTab == "home" && editorialMode == EditorialMode.NEW_SONGS -> newSongsInkColor
        selectedBottomTab == "home" -> homeInkColor
        else -> Color.White
    }

    val animatedBg by animateColorAsState(
        targetValue = targetCanvasBg,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "canvasBg",
    )
    val animatedInk by animateColorAsState(
        targetValue = targetCanvasInk,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "canvasInk",
    )

    // Keep system status bar icons legible against Gold, White, Crimson, or Dark backgrounds
    SystemBarIcons(darkIcons = animatedBg.luminance() > 0.45f)

    // Build real + editorial hybrid data
    val liveShelves: List<HomeShelf> = (homeState as? UiState.Success)?.data.orEmpty()
    val liveSongs: List<KamalEditorialTrack> = remember(liveShelves) {
        liveShelves.flatMap { shelf ->
            shelf.items.mapNotNull { item ->
                val vid = item.videoId ?: return@mapNotNull null
                KamalEditorialTrack(
                    id = vid,
                    title = item.title,
                    artist = item.subtitle.substringBefore(" · ").ifBlank { shelf.title },
                    genre = "for_you",
                    durationText = "3:15",
                    accentHex = ap.kamalAccentHex,
                    thumbnailUrl = item.thumbnailUrl.orEmpty(),
                    videoId = vid,
                )
            }
        }
    }

    val liveArtists: List<KamalEditorialArtist> = remember(liveShelves, config.editorial.artists) {
        val fromHome = liveShelves.flatMap { it.items }
            .filter { it.browseId != null && !it.thumbnailUrl.isNullOrBlank() }
            .distinctBy { it.title }
            .take(8)
            .map {
                KamalEditorialArtist(
                    name = it.title,
                    subtitle = it.subtitle.ifBlank { "Artist" },
                    imageUrl = it.thumbnailUrl.orEmpty(),
                    accentHex = ap.kamalAccentHex,
                    query = it.title,
                )
            }
        if (fromHome.size >= 2) fromHome else config.editorial.artists
    }

    val displayTracks = remember(liveSongs, config.editorial.tracks, selectedGenreId) {
        val base = if (liveSongs.isNotEmpty() && selectedGenreId == "for_you") {
            (liveSongs.take(4) + config.editorial.tracks).distinctBy { it.title }
        } else {
            config.editorial.tracks
        }
        val filtered = base.filter {
            selectedGenreId == "for_you" || it.genre.equals(selectedGenreId, ignoreCase = true)
        }
        filtered.ifEmpty { base }
    }

    val currentSong = playerState.song
    val activeTitle = currentSong?.title ?: activePreviewTrack.title
    val activeArtist = currentSong?.artist ?: activePreviewTrack.artist
    val activeThumb = currentSong?.thumbnailUrl ?: activePreviewTrack.thumbnailUrl.ifBlank { null }
    val activePlaying = if (currentSong != null) playerState.isPlaying else previewPlaying

    fun playEditorialTrack(track: KamalEditorialTrack, queueTracks: List<KamalEditorialTrack>) {
        activePreviewTrack = track
        if (track.videoId.isNotBlank() && controller != null) {
            val playable = queueTracks.filter { it.videoId.isNotBlank() }.map {
                Song(
                    videoId = it.videoId,
                    title = it.title,
                    artist = it.artist,
                    thumbnailUrl = it.thumbnailUrl.ifBlank { null },
                    durationText = it.durationText,
                )
            }
            val startIdx = playable.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
            if (playable.isNotEmpty()) {
                scope.launch { controller.playSongs(playable, startIdx) }
            }
        } else {
            previewPlaying = true
            // Try resolving online via YT Music search silently or keep interactive vinyl preview ready
            if (signedIn && controller != null) {
                viewModel.searchFor("${track.title} ${track.artist}")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animatedBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Subtle top Kamal strip + Web-controlled Live Event chip
            TopKamalEditorialBar(
                inkColor = animatedInk,
                kamalAccent = kamalAccent,
                event = config.event,
                isRefreshing = remoteState.isRefreshing,
                version = config.version,
                onEventClick = {
                    when (config.event.ctaTarget) {
                        "player" -> fullPlayerOpen = true
                        "new_songs" -> {
                            selectedBottomTab = "home"
                            editorialMode = EditorialMode.NEW_SONGS
                        }
                        "search" -> selectedBottomTab = "search"
                        else -> eventModalOpen = true
                    }
                },
                onRefresh = { scope.launch { KamalRemoteHomeRepository.refreshFromWeb(context) } },
            )

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = selectedBottomTab,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "bottomTabSwitch",
                ) { tabId ->
                    when (tabId) {
                        "home" -> {
                            EditorialHomeContent(
                                mode = editorialMode,
                                onSelectMode = { editorialMode = it },
                                inkColor = animatedInk,
                                kamalAccent = kamalAccent,
                                appearance = ap,
                                artists = liveArtists,
                                genres = config.editorial.genres,
                                selectedGenreId = selectedGenreId,
                                onSelectGenre = { selectedGenreId = it },
                                tracks = displayTracks,
                                activeTrackTitle = activeTitle,
                                activePlaying = activePlaying,
                                onTrackClick = { tr ->
                                    playEditorialTrack(tr, displayTracks)
                                },
                                onArtistClick = { art ->
                                    selectedBottomTab = "search"
                                    viewModel.searchFor(art.query.ifBlank { art.name })
                                },
                                deckCards = config.editorial.newSongsDeck,
                                deckIndex = deckIndex,
                                onNextDeckCard = {
                                    if (config.editorial.newSongsDeck.isNotEmpty()) {
                                        deckIndex = (deckIndex + 1) % config.editorial.newSongsDeck.size
                                    }
                                },
                                onPrevDeckCard = {
                                    if (config.editorial.newSongsDeck.isNotEmpty()) {
                                        deckIndex = (deckIndex - 1 + config.editorial.newSongsDeck.size) % config.editorial.newSongsDeck.size
                                    }
                                },
                                onPlayDeckCard = { card ->
                                    val mapped = KamalEditorialTrack(
                                        id = card.videoId.ifBlank { card.title },
                                        title = card.title,
                                        artist = card.artist,
                                        genre = "for_you",
                                        durationText = "03:18",
                                        accentHex = card.cardHex,
                                        thumbnailUrl = card.thumbnailUrl,
                                        videoId = card.videoId,
                                    )
                                    playEditorialTrack(mapped, listOf(mapped))
                                    fullPlayerOpen = true
                                },
                            )
                        }

                        "search" -> {
                            EditorialSearchTab(
                                query = searchQuery,
                                onQueryChange = viewModel::onQueryChange,
                                onSubmit = viewModel::submitSearch,
                                results = searchResults,
                                kamalAccent = kamalAccent,
                                onPlaySong = { song, list ->
                                    if (controller != null) {
                                        val idx = list.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
                                        scope.launch { controller.playSongs(list, idx) }
                                    }
                                },
                            )
                        }

                        "library" -> {
                            val libraryPage = (libraryState as? UiState.Success)?.data
                            EditorialLibraryTab(
                                songs = libraryPage?.likedSongs.orEmpty().ifEmpty { libraryPage?.librarySongs.orEmpty() },
                                fallbackTracks = config.editorial.tracks,
                                kamalAccent = kamalAccent,
                                onPlaySong = { song, list ->
                                    if (controller != null) {
                                        val idx = list.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
                                        scope.launch { controller.playSongs(list, idx) }
                                    }
                                },
                                onPlayFallback = { tr ->
                                    playEditorialTrack(tr, config.editorial.tracks)
                                },
                            )
                        }

                        "kamal" -> {
                            KamalEventsAndAccountTab(
                                displayName = displayName,
                                accountEmail = accountEmail,
                                signedIn = signedIn,
                                event = config.event,
                                version = config.version,
                                kamalAccent = kamalAccent,
                                onSyncNow = { scope.launch { KamalRemoteHomeRepository.refreshFromWeb(context) } },
                                onEventAction = {
                                    when (config.event.ctaTarget) {
                                        "player" -> fullPlayerOpen = true
                                        "new_songs" -> {
                                            selectedBottomTab = "home"
                                            editorialMode = EditorialMode.NEW_SONGS
                                        }
                                        "search" -> selectedBottomTab = "search"
                                        else -> eventModalOpen = true
                                    }
                                },
                                onSignOut = onSignOut,
                            )
                        }

                        else -> {
                            KamalCreateQuickTab(
                                kamalAccent = kamalAccent,
                                onOpenVinylPlayer = { fullPlayerOpen = true },
                                onOpenNewSongs = {
                                    selectedBottomTab = "home"
                                    editorialMode = EditorialMode.NEW_SONGS
                                },
                                onSyncStudio = { scope.launch { KamalRemoteHomeRepository.refreshFromWeb(context) } },
                            )
                        }
                    }
                }
            }

            // Image 2 Exact Bottom Docked Chrome (Frosted Rounded Mini-Player + 5-Tab Bottom Bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, navBarBg.copy(alpha = 0.96f), navBarBg),
                        ),
                    )
                    .navigationBarsPadding(),
            ) {
                KamalMockupMiniPlayer(
                    title = activeTitle,
                    artist = activeArtist,
                    thumbnailUrl = activeThumb,
                    isPlaying = activePlaying,
                    liked = likedLocal,
                    progress = if (playerState.durationMs > 0L) {
                        (playerState.position.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else if (activePlaying) {
                        0.42f
                    } else {
                        0.18f
                    },
                    bgColor = miniPlayerBg,
                    kamalAccent = kamalAccent,
                    onClick = { fullPlayerOpen = true },
                    onToggleLike = {
                        likedLocal = !likedLocal
                        currentSong?.videoId?.let { viewModel.toggleLike(it) }
                    },
                    onTogglePlayPause = {
                        if (controller != null && currentSong != null) {
                            if (playerState.isPlaying) controller.pause() else controller.play()
                        } else {
                            previewPlaying = !previewPlaying
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )

                KamalMockupBottomNav(
                    tabs = visibleTabs,
                    selectedId = selectedBottomTab,
                    kamalAccent = kamalAccent,
                    onSelectTab = { selectedBottomTab = it },
                )
            }
        }

        // Full-Screen Vinyl Turntable Music Player Overlay (Image 1 Left Phone)
        AnimatedVisibility(
            visible = fullPlayerOpen,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 320f),
            ) + fadeIn(tween(240)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(260, easing = FastOutSlowInEasing),
            ) + fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize(),
        ) {
            KamalVinylPlayerOverlay(
                title = activeTitle,
                artist = activeArtist,
                thumbnailUrl = activeThumb,
                accentHex = ap.kamalAccentHex,
                isPlaying = activePlaying,
                positionMs = playerState.position.positionMs,
                durationMs = playerState.durationMs,
                durationTextFallback = activePreviewTrack.durationText,
                repeatMode = playerState.repeatMode,
                shuffleEnabled = false,
                bgColor = playerBgColor,
                inkColor = playerInkColor,
                kamalAccent = kamalAccent,
                vinylRpmSpeed = ap.vinylRpmSpeed,
                onClose = { fullPlayerOpen = false },
                onTogglePlayPause = {
                    if (controller != null && currentSong != null) {
                        if (playerState.isPlaying) controller.pause() else controller.play()
                    } else {
                        previewPlaying = !previewPlaying
                    }
                },
                onPrevious = {
                    if (controller != null && playerState.hasPrevious) {
                        controller.seekToPreviousMediaItem()
                    } else if (config.editorial.tracks.isNotEmpty()) {
                        val idx = config.editorial.tracks.indexOfFirst { it.title == activePreviewTrack.title }.coerceAtLeast(0)
                        val prev = (idx - 1 + config.editorial.tracks.size) % config.editorial.tracks.size
                        activePreviewTrack = config.editorial.tracks[prev]
                    }
                },
                onNext = {
                    if (controller != null && playerState.hasNext) {
                        controller.seekToNextMediaItem()
                    } else if (config.editorial.tracks.isNotEmpty()) {
                        val idx = config.editorial.tracks.indexOfFirst { it.title == activePreviewTrack.title }.coerceAtLeast(0)
                        val next = (idx + 1) % config.editorial.tracks.size
                        activePreviewTrack = config.editorial.tracks[next]
                    }
                },
                onSeekRatio = { ratio ->
                    if (controller != null && playerState.durationMs > 0L) {
                        controller.seekTo((playerState.durationMs * ratio).toLong())
                    }
                },
                onToggleRepeat = {
                    controller?.let { c ->
                        c.repeatMode = when (c.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                },
                onToggleShuffle = { controller?.toggleShuffle() },
            )
        }

        // Event Popup Modal
        AnimatedVisibility(
            visible = eventModalOpen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            KamalEventPopupModal(
                event = config.event,
                kamalAccent = kamalAccent,
                onDismiss = { eventModalOpen = false },
                onOpenPlayer = {
                    eventModalOpen = false
                    fullPlayerOpen = true
                },
            )
        }
    }
}

@Composable
private fun TopKamalEditorialBar(
    inkColor: Color,
    kamalAccent: Color,
    event: KamalEventConfig,
    isRefreshing: Boolean,
    version: Int,
    onEventClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Image(
            painter = painterResource(id = R.drawable.kamal_lavender),
            contentDescription = "Kamal",
            colorFilter = ColorFilter.tint(inkColor.copy(alpha = 0.88f)),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(20.dp)
                .width(72.dp)
                .clickable(onClick = onRefresh),
        )

        if (event.enabled) {
            Surface(
                shape = CircleShape,
                color = KamalRemoteHomeRepository.parseHexColor(event.bannerHex, Color(0xFF19122E)),
                border = BorderStroke(1.dp, kamalAccent.copy(alpha = 0.45f)),
                modifier = Modifier.clickable(onClick = onEventClick),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(10.dp),
                            strokeWidth = 1.5.dp,
                            color = kamalAccent,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(kamalAccent),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${event.badge} · v$version",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialHomeContent(
    mode: EditorialMode,
    onSelectMode: (EditorialMode) -> Unit,
    inkColor: Color,
    kamalAccent: Color,
    appearance: KamalAppearanceConfig,
    artists: List<KamalEditorialArtist>,
    genres: List<KamalGenreTab>,
    selectedGenreId: String,
    onSelectGenre: (String) -> Unit,
    tracks: List<KamalEditorialTrack>,
    activeTrackTitle: String,
    activePlaying: Boolean,
    onTrackClick: (KamalEditorialTrack) -> Unit,
    onArtistClick: (KamalEditorialArtist) -> Unit,
    deckCards: List<KamalNewSongCard>,
    deckIndex: Int,
    onNextDeckCard: () -> Unit,
    onPrevDeckCard: () -> Unit,
    onPlayDeckCard: (KamalNewSongCard) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Giant Bold Editorial Mode Header: Artists  Playlists  New songs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            EditorialMode.entries.forEach { tab ->
                val active = tab == mode
                Text(
                    text = tab.label,
                    color = if (active) inkColor else inkColor.copy(alpha = 0.34f),
                    fontSize = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode(tab) },
                    ),
                )
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "editorialModeBody",
            modifier = Modifier.weight(1f),
        ) { activeMode ->
            if (activeMode == EditorialMode.NEW_SONGS) {
                NewSongsStackedDeck(
                    cards = deckCards,
                    currentIndex = deckIndex,
                    inkColor = inkColor,
                    kamalAccent = kamalAccent,
                    spotlightOverrideHex = appearance.newSongsSpotlightHex,
                    onNext = onNextDeckCard,
                    onPrev = onPrevDeckCard,
                    onPlayCard = onPlayDeckCard,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 14.dp),
                ) {
                    // Horizontal square Artist / Playlist cards matching Middle Phone
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(artists) { _, artist ->
                                EditorialSquareArtistCard(
                                    artist = artist,
                                    onClick = { onArtistClick(artist) },
                                )
                            }
                        }
                    }

                    // Editorial Genre tabs with superscript track counts: For you²¹⁹ Rock²⁴⁰ Hip-hop⁵⁸⁹ K-Pop⁷¹⁹
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            genres.forEach { genre ->
                                val active = genre.id == selectedGenreId
                                val textColor = if (active) inkColor else inkColor.copy(alpha = 0.42f)
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 15.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                        ) {
                                            append(genre.label)
                                        }
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 10.sp,
                                                baselineShift = BaselineShift.Superscript,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                        ) {
                                            append(genre.count.toString())
                                        }
                                    },
                                    color = textColor,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectGenre(genre.id) },
                                    ),
                                )
                            }
                        }
                    }

                    // Clean Track List matching Middle Phone
                    itemsIndexed(tracks) { _, track ->
                        val isCurrent = track.title.equals(activeTrackTitle, ignoreCase = true)
                        EditorialTrackRow(
                            track = track,
                            inkColor = inkColor,
                            kamalAccent = kamalAccent,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && activePlaying,
                            onClick = { onTrackClick(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSquareArtistCard(
    artist: KamalEditorialArtist,
    onClick: () -> Unit,
) {
    val accent = KamalRemoteHomeRepository.parseHexColor(artist.accentHex, Color(0xFFA78BFA))
    Box(
        modifier = Modifier
            .size(148.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF171128))
            .clickable(onClick = onClick),
    ) {
        if (artist.imageUrl.isNotBlank()) {
            AsyncImage(
                model = artist.imageUrl,
                contentDescription = artist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accent.copy(alpha = 0.72f), Color(0xFF140E24)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = artist.name.take(2).uppercase(),
                    color = Color.White.copy(alpha = 0.28f),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        Text(
            text = artist.name,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        )
    }
}

@Composable
private fun EditorialTrackRow(
    track: KamalEditorialTrack,
    inkColor: Color,
    kamalAccent: Color,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val cardAccent = KamalRemoteHomeRepository.parseHexColor(track.accentHex, kamalAccent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF171128)),
            contentAlignment = Alignment.Center,
        ) {
            if (track.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(cardAccent.copy(alpha = 0.8f), Color(0xFF1A142B)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = inkColor,
                fontSize = 14.5.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                color = inkColor.copy(alpha = 0.64f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isCurrent) {
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(kamalAccent),
            )
        }

        Text(
            text = track.durationText,
            color = inkColor.copy(alpha = 0.8f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun NewSongsStackedDeck(
    cards: List<KamalNewSongCard>,
    currentIndex: Int,
    inkColor: Color,
    kamalAccent: Color,
    spotlightOverrideHex: String,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onPlayCard: (KamalNewSongCard) -> Unit,
) {
    if (cards.isEmpty()) return
    val idx = currentIndex.coerceIn(0, cards.lastIndex)
    val hero = cards[idx]
    val nextCard = cards[(idx + 1) % cards.size]
    val thirdCard = cards[(idx + 2) % cards.size]

    val heroBg = if (idx == 0 && spotlightOverrideHex.isNotBlank()) {
        KamalRemoteHomeRepository.parseHexColor(spotlightOverrideHex, Color(0xFF8BD400))
    } else {
        KamalRemoteHomeRepository.parseHexColor(hero.cardHex, Color(0xFF8BD400))
    }
    val heroText = KamalRemoteHomeRepository.parseHexColor(hero.textHex, Color(0xFF110D16))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Back top-right tilted card
            Box(
                modifier = Modifier
                    .offset(x = 46.dp, y = (-72).dp)
                    .size(164.dp)
                    .graphicsLayer { rotationZ = 7f }
                    .clip(RoundedCornerShape(4.dp))
                    .background(KamalRemoteHomeRepository.parseHexColor(nextCard.cardHex, Color(0xFF18181B)))
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                if (nextCard.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = nextCard.thumbnailUrl,
                        contentDescription = nextCard.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = nextCard.coverLabel,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Bottom tilted cards peeking underneath
            Box(
                modifier = Modifier
                    .offset(x = (-18).dp, y = 112.dp)
                    .size(144.dp)
                    .graphicsLayer { rotationZ = -6f }
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF7F1D1D))
                    .clickable(onClick = onPrev),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = thirdCard.artist.uppercase(),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Box(
                modifier = Modifier
                    .offset(x = 24.dp, y = 122.dp)
                    .size(152.dp)
                    .graphicsLayer { rotationZ = 5f }
                    .clip(RoundedCornerShape(4.dp))
                    .background(kamalAccent.copy(alpha = 0.85f))
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp),
                )
            }

            // Front Hero Spotlight Card (exact Image 1 right phone centerpiece!)
            Box(
                modifier = Modifier
                    .offset(x = (-18).dp, y = (-12).dp)
                    .size(198.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(heroBg)
                    .clickable { onPlayCard(hero) },
                contentAlignment = Alignment.Center,
            ) {
                if (hero.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = hero.thumbnailUrl,
                        contentDescription = hero.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = hero.coverLabel.ifBlank { hero.title.lowercase() },
                        color = heroText,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${hero.artist} - ${hero.title}",
            color = inkColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { onPlayCard(hero) },
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tap card to spin vinyl · Tap peeked cards to flip",
            color = inkColor.copy(alpha = 0.48f),
            fontSize = 11.5.sp,
        )
    }
}

@Composable
private fun KamalMockupMiniPlayer(
    title: String,
    artist: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    liked: Boolean,
    progress: Float,
    bgColor: Color,
    kamalAccent: Color,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor.copy(alpha = 0.92f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF3E384B)),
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
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Not playing" },
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist.ifBlank { "Kamal" },
                        color = Color(0xFFD4D0DE),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = onClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = "Open player",
                        tint = Color(0xFFE5E2EC),
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                        contentDescription = "Save",
                        tint = if (liked) kamalAccent else Color(0xFFE5E2EC),
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }

            // Bottom progress strip inside mini-player matching Image 2
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                        .height(2.5.dp)
                        .background(kamalAccent),
                )
            }
        }
    }
}

@Composable
private fun KamalMockupBottomNav(
    tabs: List<KamalNavTabConfig>,
    selectedId: String,
    kamalAccent: Color,
    onSelectTab: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = tab.id == selectedId
            val tint = if (selected) Color.White else Color(0xFFA09AA8)
            val icon = navIconFor(tab.icon)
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
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected && tab.id == "kamal") kamalAccent else tint,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun EditorialSearchTab(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    results: UiState<List<SearchResult>>?,
    kamalAccent: Color,
    onPlaySong: (Song, List<Song>) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(
            text = "Search",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1A1528))
                .border(1.dp, kamalAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = kamalAccent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text("Search songs, artists, albums...", color = Color(0xFF8E85AD), fontSize = 14.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(kamalAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color(0xFFB5ACCF), modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (results) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = kamalAccent)
                }
            }

            is UiState.Success -> {
                val songs = results.data.mapNotNull {
                    when (it) {
                        is SearchResult.TopTrack -> it.song
                        is SearchResult.Track -> it.song
                        is SearchResult.Browse -> null
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(songs) { _, song ->
                        val mapped = KamalEditorialTrack(
                            id = song.videoId,
                            title = song.title,
                            artist = song.artist,
                            durationText = song.durationText ?: "3:10",
                            thumbnailUrl = song.thumbnailUrl.orEmpty(),
                            videoId = song.videoId,
                        )
                        EditorialTrackRow(
                            track = mapped,
                            inkColor = Color.White,
                            kamalAccent = kamalAccent,
                            isCurrent = false,
                            isPlaying = false,
                            onClick = { onPlaySong(song, songs) },
                        )
                    }
                }
            }

            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Search YouTube Music tracks or browse Artists on Home.",
                        color = Color(0xFF8E85AD),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialLibraryTab(
    songs: List<Song>,
    fallbackTracks: List<KamalEditorialTrack>,
    kamalAccent: Color,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayFallback: (KamalEditorialTrack) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = "Your Library",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (songs.isNotEmpty()) {
            itemsIndexed(songs) { _, song ->
                val mapped = KamalEditorialTrack(
                    id = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    durationText = song.durationText ?: "3:12",
                    thumbnailUrl = song.thumbnailUrl.orEmpty(),
                    videoId = song.videoId,
                )
                EditorialTrackRow(
                    track = mapped,
                    inkColor = Color.White,
                    kamalAccent = kamalAccent,
                    isCurrent = false,
                    isPlaying = false,
                    onClick = { onPlaySong(song, songs) },
                )
            }
        } else {
            itemsIndexed(fallbackTracks) { _, tr ->
                EditorialTrackRow(
                    track = tr,
                    inkColor = Color.White,
                    kamalAccent = kamalAccent,
                    isCurrent = false,
                    isPlaying = false,
                    onClick = { onPlayFallback(tr) },
                )
            }
        }
    }
}

@Composable
private fun KamalEventsAndAccountTab(
    displayName: String,
    accountEmail: String,
    signedIn: Boolean,
    event: KamalEventConfig,
    version: Int,
    kamalAccent: Color,
    onSyncNow: () -> Unit,
    onEventAction: () -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Kamal Live",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (event.enabled) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KamalRemoteHomeRepository.parseHexColor(event.bannerHex, Color(0xFF19122E)),
                    border = BorderStroke(1.dp, kamalAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = event.badge,
                            color = kamalAccent,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = event.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = event.details.ifBlank { event.subtitle },
                            color = Color(0xFFC8C0DF),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onEventAction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = kamalAccent, contentColor = Color(0xFF120A24)),
                        ) {
                            Text(event.ctaLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF161124),
                border = BorderStroke(1.dp, Color(0xFF2D234D)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (signedIn) "WEB ACCOUNT" else "OFFLINE MODE",
                        color = kamalAccent,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = displayName.ifBlank { "Listener" },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (accountEmail.isNotBlank()) {
                        Text(text = accountEmail, color = Color(0xFF9F96B8), fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onSyncNow,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = kamalAccent.copy(alpha = 0.2f), contentColor = Color.White),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Theme (v$version)", fontSize = 12.5.sp)
                        }

                        if (signedIn) {
                            Button(
                                onClick = onSignOut,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x33F87171), contentColor = Color(0xFFFCA5A5)),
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
private fun KamalCreateQuickTab(
    kamalAccent: Color,
    onOpenVinylPlayer: () -> Unit,
    onOpenNewSongs: () -> Unit,
    onSyncStudio: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "Create & Quick Actions", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onOpenVinylPlayer,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = kamalAccent, contentColor = Color(0xFF120A24)),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Open Vinyl Turntable Player", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onOpenNewSongs,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1733), contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Browse New Songs Deck", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onSyncStudio,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1733), contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Refresh Background & Events from Studio", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun KamalEventPopupModal(
    event: KamalEventConfig,
    kamalAccent: Color,
    onDismiss: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB05030A))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF151026),
            border = BorderStroke(1.dp, kamalAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(event.badge, color = kamalAccent, fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(event.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(event.details.ifBlank { event.subtitle }, color = Color(0xFFC8C0DF), fontSize = 13.5.sp, lineHeight = 20.sp)
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenPlayer,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = kamalAccent, contentColor = Color(0xFF120A24)),
                    ) {
                        Text(event.ctaLabel)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF241D3B), contentColor = Color.White),
                    ) {
                        Text("Close")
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
    "kamal", "events", "sparkle" -> Icons.Rounded.AutoAwesome
    "add", "create" -> Icons.Rounded.Add
    else -> Icons.Rounded.Home
}
