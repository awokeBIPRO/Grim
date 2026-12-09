package com.sevenmovies.app.data

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("grim_store_v1", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun loadSettings(): UserSettings {
        val raw = prefs.getString("settings", null) ?: return UserSettings()
        return runCatching { json.decodeFromString(UserSettings.serializer(), raw) }.getOrDefault(UserSettings())
    }

    fun saveSettings(settings: UserSettings) {
        prefs.edit().putString("settings", json.encodeToString(UserSettings.serializer(), settings)).apply()
    }

    fun loadSavedItems(): Map<String, MediaItem> {
        val raw = prefs.getString("saved_items", null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString(MapSerializer(String.serializer(), MediaItem.serializer()), raw)
        }.getOrDefault(emptyMap())
    }

    fun saveSavedItems(items: Map<String, MediaItem>) {
        prefs.edit().putString(
            "saved_items",
            json.encodeToString(MapSerializer(String.serializer(), MediaItem.serializer()), items)
        ).apply()
    }

    fun loadWatchlistKeys(): Set<String>? {
        val raw = prefs.getString("watchlist_keys", null) ?: return null
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), raw).toSet()
        }.getOrNull()
    }

    fun saveWatchlistKeys(keys: Set<String>) {
        prefs.edit().putString(
            "watchlist_keys",
            json.encodeToString(ListSerializer(String.serializer()), keys.toList())
        ).apply()
    }

    fun loadCustomLists(): List<CustomList> {
        val raw = prefs.getString("custom_lists", null) ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(CustomList.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun saveCustomLists(lists: List<CustomList>) {
        prefs.edit().putString(
            "custom_lists",
            json.encodeToString(ListSerializer(CustomList.serializer()), lists)
        ).apply()
    }

    fun loadContinueWatching(): List<ContinueWatchingEntry>? {
        val raw = prefs.getString("continue_watching", null) ?: return null
        return runCatching {
            json.decodeFromString(ListSerializer(ContinueWatchingEntry.serializer()), raw)
        }.getOrNull()
    }

    fun saveContinueWatching(entries: List<ContinueWatchingEntry>) {
        prefs.edit().putString(
            "continue_watching",
            json.encodeToString(ListSerializer(ContinueWatchingEntry.serializer()), entries.take(40))
        ).apply()
    }

    fun loadEpisodeProgress(): Map<String, Float>? {
        val raw = prefs.getString("episode_progress", null) ?: return null
        return runCatching {
            json.decodeFromString(MapSerializer(String.serializer(), Float.serializer()), raw)
        }.getOrNull()
    }

    fun saveEpisodeProgress(progress: Map<String, Float>) {
        prefs.edit().putString(
            "episode_progress",
            json.encodeToString(MapSerializer(String.serializer(), Float.serializer()), progress)
        ).apply()
    }

    fun loadRecentSearches(): List<String>? {
        val raw = prefs.getString("recent_searches", null) ?: return null
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), raw)
        }.getOrNull()
    }

    fun saveRecentSearches(searches: List<String>) {
        prefs.edit().putString(
            "recent_searches",
            json.encodeToString(ListSerializer(String.serializer()), searches.take(8))
        ).apply()
    }

    fun loadCookies(): Map<String, List<String>> {
        val raw = prefs.getString("auth_cookies", null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString(
                MapSerializer(String.serializer(), ListSerializer(String.serializer())),
                raw
            )
        }.getOrDefault(emptyMap())
    }

    fun saveCookies(cookies: Map<String, List<String>>) {
        prefs.edit().putString(
            "auth_cookies",
            json.encodeToString(
                MapSerializer(String.serializer(), ListSerializer(String.serializer())),
                cookies
            )
        ).apply()
    }

    fun loadPreferredProvider(): String =
        prefs.getString("preferred_provider", "earth") ?: "earth"

    fun savePreferredProvider(provider: String) {
        prefs.edit().putString("preferred_provider", provider).apply()
    }
}
