package com.peek.search.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "peek_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class PeekPrefs(
    val engine: SearchEngine = Engines.default,
    val openLinksExternally: Boolean = true,
    val showSuggestions: Boolean = true,
    val suggestEngineId: String? = null,
    val autoKeyboard: Boolean = true,
    val noAi: Boolean = false,
    val preloadResults: Boolean = false,
    val rememberSearches: Boolean = true,
    val clearWebDataOnExit: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val region: Region? = null,
    val regionPerSession: Boolean = false,
    val recents: List<String> = emptyList(),
)

class PrefsRepository(private val context: Context) {

    private object Keys {
        val ENGINE = stringPreferencesKey("engine_id")
        val OPEN_EXTERNAL = booleanPreferencesKey("open_links_externally")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        val SUGGEST_ENGINE = stringPreferencesKey("suggest_engine_id")
        val AUTO_KEYBOARD = booleanPreferencesKey("auto_keyboard")
        val NO_AI = booleanPreferencesKey("no_ai")
        val PRELOAD_RESULTS = booleanPreferencesKey("preload_results")
        val REMEMBER_SEARCHES = booleanPreferencesKey("remember_searches")
        val CLEAR_WEB_DATA = booleanPreferencesKey("clear_web_data")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REGION = stringPreferencesKey("region_id")
        val REGION_PER_SESSION = booleanPreferencesKey("region_per_session")
        val RECENTS = stringPreferencesKey("recent_searches")
    }

    val prefs: Flow<PeekPrefs> = context.dataStore.data.map { p ->
        PeekPrefs(
            engine = Engines.byId(p[Keys.ENGINE] ?: Engines.default.id),
            openLinksExternally = p[Keys.OPEN_EXTERNAL] ?: true,
            showSuggestions = p[Keys.SHOW_SUGGESTIONS] ?: true,
            suggestEngineId = p[Keys.SUGGEST_ENGINE]?.takeIf { id ->
                Engines.all.any { it.id == id }
            },
            autoKeyboard = p[Keys.AUTO_KEYBOARD] ?: true,
            noAi = p[Keys.NO_AI] ?: false,
            preloadResults = p[Keys.PRELOAD_RESULTS] ?: false,
            rememberSearches = p[Keys.REMEMBER_SEARCHES] ?: true,
            clearWebDataOnExit = p[Keys.CLEAR_WEB_DATA] ?: true,
            themeMode = p[Keys.THEME_MODE]?.let { mode ->
                runCatching { ThemeMode.valueOf(mode) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            region = Regions.byId(p[Keys.REGION]),
            regionPerSession = p[Keys.REGION_PER_SESSION] ?: false,
            recents = (p[Keys.RECENTS] ?: "").split('\u0001').filter { it.isNotBlank() },
        )
    }

    suspend fun setEngine(id: String) = context.dataStore.edit { it[Keys.ENGINE] = id }

    suspend fun setOpenLinksExternally(value: Boolean) =
        context.dataStore.edit { it[Keys.OPEN_EXTERNAL] = value }

    suspend fun setShowSuggestions(value: Boolean) =
        context.dataStore.edit { it[Keys.SHOW_SUGGESTIONS] = value }

    /** null = suggestions follow the selected search engine. */
    suspend fun setSuggestEngine(id: String?) = context.dataStore.edit {
        if (id == null) it.remove(Keys.SUGGEST_ENGINE) else it[Keys.SUGGEST_ENGINE] = id
    }

    /** Auto-raise the keyboard on the home screen (launch / after going home). */
    suspend fun setAutoKeyboard(value: Boolean) =
        context.dataStore.edit { it[Keys.AUTO_KEYBOARD] = value }

    /** Hide AI features where the engine supports a URL switch (DDG, Google). */
    suspend fun setNoAi(value: Boolean) =
        context.dataStore.edit { it[Keys.NO_AI] = value }

    /** Preload the results page while typing (opt-in; off = load on search only). */
    suspend fun setPreloadResults(value: Boolean) =
        context.dataStore.edit { it[Keys.PRELOAD_RESULTS] = value }

    suspend fun setRememberSearches(value: Boolean) =
        context.dataStore.edit { it[Keys.REMEMBER_SEARCHES] = value }

    suspend fun setClearWebData(value: Boolean) =
        context.dataStore.edit { it[Keys.CLEAR_WEB_DATA] = value }

    suspend fun setThemeMode(mode: ThemeMode) =
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }

    /** null = no region override (system default). */
    suspend fun setRegion(id: String?) = context.dataStore.edit {
        if (id == null) it.remove(Keys.REGION) else it[Keys.REGION] = id
    }

    /** When true, the region override reverts to default when the app is closed. */
    suspend fun setRegionPerSession(value: Boolean) =
        context.dataStore.edit { it[Keys.REGION_PER_SESSION] = value }

    suspend fun addRecent(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.dataStore.edit { p ->
            val current = (p[Keys.RECENTS] ?: "").split('\u0001').filter { it.isNotBlank() }
            val next = (
                listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) }
                ).take(12)
            p[Keys.RECENTS] = next.joinToString("\u0001")
        }
    }

    suspend fun clearRecents() = context.dataStore.edit { it.remove(Keys.RECENTS) }

    companion object {
        @Volatile
        private var instance: PrefsRepository? = null

        fun get(context: Context): PrefsRepository = instance ?: synchronized(this) {
            instance ?: PrefsRepository(context.applicationContext).also { instance = it }
        }
    }
}
