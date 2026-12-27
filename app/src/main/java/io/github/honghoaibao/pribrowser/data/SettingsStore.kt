package io.github.honghoaibao.pribrowser.data

import android.content.Context
import org.json.JSONArray

enum class SearchEngine(val label: String, val queryUrl: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query="),
    GOOGLE("Google", "https://www.google.com/search?q="),
}

data class SavedTabs(val urls: List<String>, val activeIndex: Int)

/** Small persisted preferences, including the normal (never private) open tabs. */
class SettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var searchEngine: SearchEngine
        get() = SearchEngine.entries.firstOrNull { it.name == preferences.getString(KEY_ENGINE, null) }
            ?: SearchEngine.DUCKDUCKGO
        set(value) = preferences.edit().putString(KEY_ENGINE, value.name).apply()

    var adBlockEnabled: Boolean
        get() = preferences.getBoolean(KEY_AD_BLOCK, true)
        set(value) = preferences.edit().putBoolean(KEY_AD_BLOCK, value).apply()

    var httpsOnly: Boolean
        get() = preferences.getBoolean(KEY_HTTPS_ONLY, true)
        set(value) = preferences.edit().putBoolean(KEY_HTTPS_ONLY, value).apply()

    var savedTabs: SavedTabs
        get() {
            val urls = runCatching {
                val array = JSONArray(preferences.getString(KEY_TABS, "[]"))
                List(array.length()) { array.getString(it) }
            }.getOrDefault(emptyList())
            return SavedTabs(urls, preferences.getInt(KEY_ACTIVE_TAB, 0))
        }
        set(value) = preferences.edit()
            .putString(KEY_TABS, JSONArray(value.urls).toString())
            .putInt(KEY_ACTIVE_TAB, value.activeIndex)
            .apply()

    private companion object {
        const val KEY_AD_BLOCK = "ad_block"
        const val KEY_ENGINE = "search_engine"
        const val KEY_HTTPS_ONLY = "https_only"
        const val KEY_TABS = "tabs"
        const val KEY_ACTIVE_TAB = "active_tab"
    }
}
