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
data class KamalHomeHeaderConfig(
    val badgeText: String = "Kamal Live",
    val greetingTemplate: String = "Welcome, {name}",
    val subtitle: String = "Live web layout · updates on restart",
)

@Serializable
data class KamalHomeHeroConfig(
    val visible: Boolean = true,
    val eyebrow: String = "KAMAL LIVE",
    val title: String = "Crafted for Deep Listening",
    val subtitle: String = "Edit cards, navigation tabs, and the player anytime from your laptop Web Studio.",
    val ctaLabel: String = "Open Search",
    val ctaTab: String = "search",
    val accentHex: String = "#A78BFA",
)

@Serializable
data class KamalHomeItemConfig(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val accentHex: String = "#A78BFA",
)

@Serializable
data class KamalHomeSectionConfig(
    val id: String = "",
    val title: String = "",
    val style: String = "CARDS",
    val items: List<KamalHomeItemConfig> = emptyList(),
)

@Serializable
data class KamalMiniPlayerConfig(
    val visible: Boolean = true,
    val idleTitle: String = "Not playing",
    val idleSubtitle: String = "Ready for playback",
    val showProgress: Boolean = true,
    val accentHex: String = "#A78BFA",
)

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
    val header: KamalHomeHeaderConfig = KamalHomeHeaderConfig(),
    val hero: KamalHomeHeroConfig = KamalHomeHeroConfig(),
    val sections: List<KamalHomeSectionConfig> = defaultSections(),
    val miniPlayer: KamalMiniPlayerConfig = KamalMiniPlayerConfig(),
    val navTabs: List<KamalNavTabConfig> = defaultTabs(),
) {
    companion object {
        fun defaultSections(): List<KamalHomeSectionConfig> = listOf(
            KamalHomeSectionConfig(
                id = "quick_picks",
                title = "Quick Picks",
                style = "CARDS",
                items = listOf(
                    KamalHomeItemConfig("qp_1", "Midnight Lavender", "Lo-Fi · Chill Beats", "Mix", "#8B5CF6"),
                    KamalHomeItemConfig("qp_2", "Velvet Echoes", "Ambient · Electronic", "Live", "#A78BFA"),
                    KamalHomeItemConfig("qp_3", "Obsidian Drift", "Late Night Vibes", "Focus", "#6D28D9"),
                ),
            ),
            KamalHomeSectionConfig(
                id = "spotlight",
                title = "Studio Highlights",
                style = "LIST",
                items = listOf(
                    KamalHomeItemConfig("sp_1", "Web Synced Account", "Sign in cleanly across restarts", "Web", "#C4B5FD"),
                    KamalHomeItemConfig("sp_2", "Live Laptop Control", "Changes publish straight to Kamal on restart", "Studio", "#A78BFA"),
                ),
            ),
        )

        fun defaultTabs(): List<KamalNavTabConfig> = listOf(
            KamalNavTabConfig(id = "home", label = "Home", icon = "home", visible = true),
            KamalNavTabConfig(id = "search", label = "Search", icon = "search", visible = true),
            KamalNavTabConfig(id = "library", label = "Library", icon = "library", visible = true),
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
 * Fetches and caches live homepage structure from the Kamal Web Studio backend.
 * Triggered on every app start/restart so edits published from your laptop apply
 * live to the homepage, hero, cards, mini player, and bottom navigation bar.
 */
object KamalRemoteHomeRepository {

    private const val TAG = "KamalRemoteHome"
    private const val PREF_NAME = "kamal_remote_home_cache"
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
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}")
                    }
                    if (rawBody.trimStart().startsWith("<")) {
                        error("Studio backend needs updated Apps Script deployment")
                    }
                    val parsed = json.decodeFromString<KamalRemoteHomeConfig>(rawBody)
                    if (!parsed.ok) {
                        error("Remote config flagged ok=false")
                    }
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
            DebugLog.w(TAG, "Failed to refresh remote homepage config", err)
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
