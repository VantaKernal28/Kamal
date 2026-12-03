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
data class KamalHomeThemeConfig(
    val bgTopHex: String = "#160F29",
    val bgBottomHex: String = "#05030A",
    val accentHex: String = "#A78BFA",
    val surfaceHex: String = "#171128",
)

@Serializable
data class KamalHomeHeaderConfig(
    val showLogo: Boolean = true,
    val logoHeightDp: Int = 28,
    val badgeText: String = "Kamal Live",
    val badgeCornerDp: Int = 999,
    val greetingTemplate: String = "Welcome, {name}",
    val subtitle: String = "Live web layout · updates on restart",
    val showSyncDot: Boolean = true,
)

@Serializable
data class KamalHomeHeroConfig(
    val visible: Boolean = true,
    val eyebrow: String = "KAMAL LIVE",
    val title: String = "Crafted for Deep Listening",
    val subtitle: String = "Reshape cards, adjust curves, and tune live animations right from your laptop.",
    val ctaLabel: String = "Open Search",
    val ctaTab: String = "search",
    val accentHex: String = "#A78BFA",
    val gradientEndHex: String = "#100B1E",
    val borderHex: String = "#A78BFA",
    val cornerRadiusDp: Int = 22,
    val borderWidthDp: Float = 1f,
    val surfaceAlpha: Float = 0.96f,
    val paddingDp: Int = 20,
    val minHeightDp: Int = 140,
    val alignment: String = "start",
    val entranceAnim: String = "fade_up",
    val idleAnim: String = "pulse_glow",
    val animDurationMs: Int = 520,
)

@Serializable
data class KamalHomeItemConfig(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val accentHex: String = "#A78BFA",
    val icon: String = "music",
)

@Serializable
data class KamalHomeSectionConfig(
    val id: String = "",
    val title: String = "",
    val style: String = "CARDS",
    val cardWidthDp: Int = 158,
    val cardHeightDp: Int = 146,
    val cornerRadiusDp: Int = 20,
    val spacingDp: Int = 12,
    val borderWidthDp: Float = 1f,
    val surfaceAlpha: Float = 0.94f,
    val entranceAnim: String = "fade_up",
    val idleAnim: String = "none",
    val animDurationMs: Int = 460,
    val staggerMs: Int = 65,
    val items: List<KamalHomeItemConfig> = emptyList(),
)

@Serializable
data class KamalMiniPlayerConfig(
    val visible: Boolean = true,
    val floating: Boolean = true,
    val cornerRadiusDp: Int = 24,
    val artCornerDp: Int = 14,
    val horizontalMarginDp: Int = 14,
    val bottomMarginDp: Int = 8,
    val borderWidthDp: Float = 1f,
    val surfaceHex: String = "#171128",
    val borderHex: String = "#A78BFA",
    val surfaceAlpha: Float = 0.94f,
    val idleTitle: String = "Not playing",
    val idleSubtitle: String = "Pick a track to begin listening",
    val showProgress: Boolean = true,
    val progressHeightDp: Int = 3,
    val accentHex: String = "#A78BFA",
    val entranceAnim: String = "fade_up",
    val idleAnim: String = "breathe",
    val animDurationMs: Int = 480,
)

@Serializable
data class KamalNavBarConfig(
    val floating: Boolean = false,
    val cornerRadiusDp: Int = 0,
    val horizontalMarginDp: Int = 0,
    val bottomMarginDp: Int = 0,
    val heightDp: Int = 66,
    val surfaceHex: String = "#0D0818",
    val borderHex: String = "#A78BFA",
    val borderWidthDp: Float = 1f,
    val indicatorCornerDp: Int = 14,
    val accentHex: String = "#A78BFA",
    val showLabels: Boolean = true,
    val entranceAnim: String = "fade",
    val idleAnim: String = "none",
    val animDurationMs: Int = 420,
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
    val theme: KamalHomeThemeConfig = KamalHomeThemeConfig(),
    val header: KamalHomeHeaderConfig = KamalHomeHeaderConfig(),
    val hero: KamalHomeHeroConfig = KamalHomeHeroConfig(),
    val sections: List<KamalHomeSectionConfig> = defaultSections(),
    val miniPlayer: KamalMiniPlayerConfig = KamalMiniPlayerConfig(),
    val navBar: KamalNavBarConfig = KamalNavBarConfig(),
    val navTabs: List<KamalNavTabConfig> = defaultTabs(),
) {
    companion object {
        fun defaultSections(): List<KamalHomeSectionConfig> = listOf(
            KamalHomeSectionConfig(
                id = "quick_picks",
                title = "Quick Picks",
                style = "CARDS",
                items = listOf(
                    KamalHomeItemConfig("qp_1", "Midnight Lavender", "Lo-Fi · Chill Beats", "Mix", "#8B5CF6", "music"),
                    KamalHomeItemConfig("qp_2", "Velvet Echoes", "Ambient · Electronic", "Live", "#A78BFA", "radio"),
                    KamalHomeItemConfig("qp_3", "Obsidian Drift", "Late Night Vibes", "Focus", "#6D28D9", "explore"),
                ),
            ),
            KamalHomeSectionConfig(
                id = "spotlight",
                title = "Studio Highlights",
                style = "LIST",
                cardHeightDp = 72,
                cornerRadiusDp = 18,
                entranceAnim = "spring_slide",
                items = listOf(
                    KamalHomeItemConfig("sp_1", "Web Synced Account", "Sign in cleanly across restarts", "Web", "#C4B5FD", "person"),
                    KamalHomeItemConfig("sp_2", "Live Laptop Control", "Changes publish straight to Kamal on restart", "Studio", "#A78BFA", "settings"),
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
 * Fetches and caches live homepage geometry, curve, color, and animation settings
 * from the Kamal Web Studio backend on every app start/restart.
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
