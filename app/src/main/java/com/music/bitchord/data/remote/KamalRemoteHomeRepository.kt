package com.music.bitchord.data.remote

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.music.bitchord.auth.KamalWebAuth
import com.music.bitchord.data.DebugLog
import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Request

@Serializable
data class KamalAppearanceConfig(
    val presetId: String = "editorial_classic",
    val homeBgHex: String = "#F2CA27",
    val homeInkHex: String = "#110D16",
    val newSongsBgHex: String = "#FAFAFA",
    val newSongsInkHex: String = "#110D16",
    val newSongsSpotlightHex: String = "#8BD400",
    val playerBgHex: String = "#E60C18",
    val playerInkHex: String = "#110D16",
    val kamalAccentHex: String = "#A78BFA",
    val miniPlayerBgHex: String = "#2A2632",
    val navBarBgHex: String = "#121016",
    val vinylRpmSpeed: Float = 1.0f,
    val motionStyle: String = "fluid",
)

@Serializable
data class KamalEventConfig(
    val enabled: Boolean = true,
    val badge: String = "KAMAL LIVE",
    val title: String = "Kamal Editorial Release",
    val subtitle: String = "Live theme backgrounds & drops controlled from your laptop",
    val details: String = "Switch backgrounds for festivals, moods, or listening sessions anytime in Kamal Studio — every app restart syncs cleanly.",
    val bannerHex: String = "#19122E",
    val accentHex: String = "#C4B5FD",
    val ctaLabel: String = "Open Player",
    val ctaTarget: String = "player",
)

@Serializable
data class KamalEditorialArtist(
    val name: String = "",
    val subtitle: String = "Artist",
    val imageUrl: String = "",
    val accentHex: String = "#A78BFA",
    val query: String = "",
)

@Serializable
data class KamalGenreTab(
    val id: String = "for_you",
    val label: String = "For you",
    val count: Int = 219,
)

@Serializable
data class KamalEditorialTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "for_you",
    val durationText: String = "03:00",
    val accentHex: String = "#A78BFA",
    val thumbnailUrl: String = "",
    val videoId: String = "",
)

@Serializable
data class KamalNewSongCard(
    val title: String = "",
    val artist: String = "",
    val coverLabel: String = "",
    val cardHex: String = "#8BD400",
    val textHex: String = "#110D16",
    val thumbnailUrl: String = "",
    val videoId: String = "",
)

@Serializable
data class KamalEditorialContent(
    val artists: List<KamalEditorialArtist> = defaultArtists(),
    val genres: List<KamalGenreTab> = defaultGenres(),
    val tracks: List<KamalEditorialTrack> = defaultTracks(),
    val newSongsDeck: List<KamalNewSongCard> = defaultNewSongsDeck(),
) {
    companion object {
        fun defaultArtists(): List<KamalEditorialArtist> = listOf(
            KamalEditorialArtist("Kendrick Lamar", "Artist", "", "#7C3AED", "Kendrick Lamar"),
            KamalEditorialArtist("Billie Eilish", "Artist", "", "#A78BFA", "Billie Eilish"),
            KamalEditorialArtist("The Weeknd", "Artist", "", "#E60C18", "The Weeknd"),
            KamalEditorialArtist("Charli xcx", "Artist", "", "#8BD400", "Charli xcx"),
        )

        fun defaultGenres(): List<KamalGenreTab> = listOf(
            KamalGenreTab("for_you", "For you", 219),
            KamalGenreTab("rock", "Rock", 240),
            KamalGenreTab("hip_hop", "Hip-hop", 589),
            KamalGenreTab("k_pop", "K-Pop", 719),
        )

        fun defaultTracks(): List<KamalEditorialTrack> = listOf(
            KamalEditorialTrack("t_1", "Less than Zero", "The Weeknd", "for_you", "03:31", "#38BDF8"),
            KamalEditorialTrack("t_2", "Was ich liebe", "Rammstein", "rock", "04:20", "#E5E7EB"),
            KamalEditorialTrack("t_3", "Save Your Tears", "The Weeknd", "for_you", "03:17", "#E60C18"),
            KamalEditorialTrack("t_4", "Go Ghost", "Jackson Wang", "k_pop", "02:20", "#E60C18"),
            KamalEditorialTrack("t_5", "Homay", "AY YOLA", "hip_hop", "03:12", "#7C3AED"),
            KamalEditorialTrack("t_6", "meant to be", "bbno$", "hip_hop", "02:46", "#A78BFA"),
        )

        fun defaultNewSongsDeck(): List<KamalNewSongCard> = listOf(
            KamalNewSongCard("360", "Charli xcx", "brat", "#8BD400", "#110D16"),
            KamalNewSongCard("Go Ghost", "Jackson Wang", "MAGIC MAN", "#E60C18", "#FFFFFF"),
            KamalNewSongCard("Will of the People", "Muse", "MUSE", "#312E81", "#FFFFFF"),
            KamalNewSongCard("Save Your Tears", "The Weeknd", "AFTER HOURS", "#18181B", "#F5F3FF"),
        )
    }
}

@Serializable
data class KamalNavTabConfig(
    val id: String = "home",
    val label: String = "Home",
    val icon: String = "home",
    val visible: Boolean = true,
)

@Serializable
data class KamalRemoteHomeConfig(
    val ok: Boolean = true,
    val version: Int = 1,
    val updatedAtMs: Long = 0L,
    val appearance: KamalAppearanceConfig = KamalAppearanceConfig(),
    val event: KamalEventConfig = KamalEventConfig(),
    val editorial: KamalEditorialContent = KamalEditorialContent(),
    val navTabs: List<KamalNavTabConfig> = defaultTabs(),
) {
    companion object {
        fun defaultTabs(): List<KamalNavTabConfig> = listOf(
            KamalNavTabConfig("home", "Home", "home", true),
            KamalNavTabConfig("search", "Search", "search", true),
            KamalNavTabConfig("library", "Your Library", "library", true),
            KamalNavTabConfig("kamal", "Kamal", "kamal", true),
            KamalNavTabConfig("create", "Create", "add", true),
        )
    }
}

data class KamalRemoteHomeState(
    val config: KamalRemoteHomeConfig = KamalRemoteHomeConfig(),
    val isRefreshing: Boolean = false,
    val isLiveFromWeb: Boolean = false,
    val lastSyncedMs: Long = 0L,
    val error: String? = null,
)

/**
 * Fetches and caches live background theme, event banner/drop, and editorial
 * content from Kamal Studio on every app start/restart while locking the
 * final editorial + vinyl design structure.
 */
object KamalRemoteHomeRepository {

    private const val TAG = "KamalRemoteHome"
    private const val PREF_NAME = "kamal_remote_home_cache_v2"
    private const val KEY_CONFIG_JSON = "home_config_json"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(KamalRemoteHomeState())
    val state: StateFlow<KamalRemoteHomeState> = _state.asStateFlow()

    @Volatile
    private var cacheHydrated = false

    fun hydrateCache(context: Context) {
        if (cacheHydrated) return
        cacheHydrated = true
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG_JSON, null) ?: return
        val lastSync = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
        runCatching { json.decodeFromString<KamalRemoteHomeConfig>(raw) }
            .onSuccess { cached ->
                _state.value = _state.value.copy(
                    config = cached,
                    lastSyncedMs = lastSync,
                )
            }
    }

    suspend fun refreshFromWeb(context: Context) {
        hydrateCache(context)
        val base = KamalWebAuth.baseUrl(context)
        if (base.isEmpty()) {
            _state.value = _state.value.copy(
                isRefreshing = false,
                error = "Web studio URL not configured.",
            )
            return
        }

        _state.value = _state.value.copy(isRefreshing = true, error = null)
        val sep = if ('?' in base) '&' else '?'
        val url = "${base}${sep}action=home&t=${System.currentTimeMillis()}"

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("Cache-Control", "no-cache")
                    .get()
                    .build()

                Http.transportClient.newCall(req).execute().use { resp ->
                    val rawBody = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    if (rawBody.trimStart().startsWith("<")) error("Studio backend needs updated deployment")
                    val parsed = json.decodeFromString<KamalRemoteHomeConfig>(rawBody)
                    if (!parsed.ok) error("Remote config flagged ok=false")
                    parsed
                }
            }
        }

        result.onSuccess { remoteConfig ->
            val now = System.currentTimeMillis()
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_CONFIG_JSON, json.encodeToString(remoteConfig))
                .putLong(KEY_LAST_SYNC_MS, now)
                .apply()

            _state.value = KamalRemoteHomeState(
                config = remoteConfig,
                isRefreshing = false,
                isLiveFromWeb = true,
                lastSyncedMs = now,
                error = null,
            )
        }.onFailure { err ->
            DebugLog.w(TAG, "Failed to refresh remote config", err)
            _state.value = _state.value.copy(
                isRefreshing = false,
                error = err.message,
            )
        }
    }

    fun parseHexColor(hex: String?, fallback: Color): Color {
        if (hex.isNullOrBlank()) return fallback
        return runCatching {
            val clean = hex.trim().removePrefix("#")
            val parsed = when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> return fallback
            }
            Color(parsed.toInt())
        }.getOrDefault(fallback)
    }
}
