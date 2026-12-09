package com.sevenmovies.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sevenmovies.app.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class MainTab(val label: String) {
    HOME("Home"),
    MOVIES("Movies"),
    TV("TV"),
    DISCOVER("Discover"),
    MY_LIST("My List")
}

data class AppUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val watchlistKeys: Set<String> = emptySet(),
    val customLists: List<CustomList> = emptyList(),
    val selectedListId: String = "default",
    val continueWatching: List<ContinueWatchingEntry> = emptyList(),
    val episodeProgress: Map<String, Float> = emptyMap(), // key: "tvId_s_e" -> 0..1
    val recentSearches: List<String> = listOf("Spider-Man", "Interstellar", "The Mentalist", "Dune"),
    val discoverFilters: DiscoverFilters = DiscoverFilters(),
    val settings: UserSettings = UserSettings(),
    val session: UserSession? = null,
    val showSearchSheet: Boolean = false,
    val showProfilePopover: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showSignInDialog: Boolean = false,
    val saveMenuItem: MediaItem? = null,
    val toastMessage: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    val repository = CatalogRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private fun initialState(): AppUiState {
        // Seed 2 realistic continue-watching items from the actual catalog so the Continue Watching rail is immediately visible & interactive
        val spiderMan = repository.findItem("movie", 969681) ?: repository.bundle.heroMovies.firstOrNull()
        val mentalist = repository.findItem("tv", 5920) ?: repository.bundle.heroTv.firstOrNull()
        val seededContinue = buildList {
            if (spiderMan != null) add(ContinueWatchingEntry(spiderMan, 0.42f))
            if (mentalist != null) add(ContinueWatchingEntry(mentalist, 0.68f, season = 1, episode = 2))
        }
        val seededWatchlist = listOfNotNull(
            repository.bundle.heroMovies.getOrNull(0)?.key,
            repository.bundle.heroTv.getOrNull(0)?.key,
            repository.bundle.mostWatched.getOrNull(0)?.key
        ).toSet()

        return AppUiState(
            watchlistKeys = seededWatchlist,
            continueWatching = seededContinue,
            episodeProgress = mapOf(
                "5920_1_1" to 0.96f,
                "5920_1_2" to 0.68f
            )
        )
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, showProfilePopover = false) }
    }

    fun toggleWatchlist(item: MediaItem) {
        _uiState.update { state ->
            val exists = item.key in state.watchlistKeys
            val updated = if (exists) state.watchlistKeys - item.key else state.watchlistKeys + item.key
            state.copy(
                watchlistKeys = updated,
                toastMessage = if (exists) "Removed from My List" else "Added to My List"
            )
        }
    }

    fun openSaveMenuOrToggle(item: MediaItem) {
        val state = _uiState.value
        if (state.customLists.isEmpty()) {
            toggleWatchlist(item)
        } else {
            _uiState.update { it.copy(saveMenuItem = item) }
        }
    }

    fun dismissSaveMenu() {
        _uiState.update { it.copy(saveMenuItem = null) }
    }

    fun toggleItemInCustomList(listId: String, itemKey: String) {
        _uiState.update { state ->
            val updated = state.customLists.map { list ->
                if (list.id == listId) {
                    val next = if (itemKey in list.itemKeys) list.itemKeys - itemKey else list.itemKeys + itemKey
                    list.copy(itemKeys = next)
                } else list
            }
            state.copy(customLists = updated)
        }
    }

    fun createCustomList(name: String, initialItemKey: String? = null) {
        val trimmed = name.trim().take(40)
        if (trimmed.isEmpty()) return
        val newList = CustomList(
            id = UUID.randomUUID().toString().take(8),
            name = trimmed,
            itemKeys = if (initialItemKey != null) setOf(initialItemKey) else emptySet()
        )
        _uiState.update {
            it.copy(
                customLists = it.customLists + newList,
                selectedListId = newList.id,
                toastMessage = "Created \"$trimmed\""
            )
        }
    }

    fun renameCustomList(listId: String, newName: String) {
        val trimmed = newName.trim().take(40)
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                customLists = state.customLists.map { if (it.id == listId) it.copy(name = trimmed) else it },
                toastMessage = "Renamed list"
            )
        }
    }

    fun toggleShareCustomList(listId: String) {
        _uiState.update { state ->
            state.copy(
                customLists = state.customLists.map {
                    if (it.id == listId) it.copy(isShared = !it.isShared) else it
                }
            )
        }
    }

    fun deleteCustomList(listId: String) {
        _uiState.update { state ->
            state.copy(
                customLists = state.customLists.filterNot { it.id == listId },
                selectedListId = if (state.selectedListId == listId) "default" else state.selectedListId,
                toastMessage = "List deleted"
            )
        }
    }

    fun selectListTab(listId: String) {
        _uiState.update { it.copy(selectedListId = listId) }
    }

    fun recordPlaybackProgress(item: MediaItem, progress: Float, season: Int? = null, episode: Int? = null) {
        if (!_uiState.value.settings.watchHistory) return
        val clamped = progress.coerceIn(0.05f, 1f)
        _uiState.update { state ->
            val filtered = state.continueWatching.filterNot { it.item.key == item.key }
            val entry = ContinueWatchingEntry(item, clamped, season, episode)
            val nextEpProgress = if (item.isTv && season != null && episode != null) {
                state.episodeProgress + ("${item.id}_${season}_$episode" to clamped)
            } else state.episodeProgress
            state.copy(
                continueWatching = listOf(entry) + filtered,
                episodeProgress = nextEpProgress
            )
        }
    }

    fun removeContinueWatching(itemKey: String) {
        _uiState.update { it.copy(continueWatching = it.continueWatching.filterNot { c -> c.item.key == itemKey }) }
    }

    fun clearContinueWatching() {
        _uiState.update { it.copy(continueWatching = emptyList(), toastMessage = "Watch history cleared") }
    }

    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.length < 2 || !_uiState.value.settings.recentSearches) return
        _uiState.update { state ->
            val next = (listOf(q) + state.recentSearches.filterNot { it.equals(q, ignoreCase = true) }).take(8)
            state.copy(recentSearches = next)
        }
    }

    fun removeRecentSearch(query: String) {
        _uiState.update { it.copy(recentSearches = it.recentSearches.filterNot { s -> s == query }) }
    }

    fun clearRecentSearches() {
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun updateDiscoverFilters(transform: (DiscoverFilters) -> DiscoverFilters) {
        _uiState.update { it.copy(discoverFilters = transform(it.discoverFilters)) }
    }

    fun resetDiscoverFilters() {
        _uiState.update { it.copy(discoverFilters = DiscoverFilters(mediaType = it.discoverFilters.mediaType)) }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _uiState.update { it.copy(settings = transform(it.settings)) }
    }

    fun signInWithEmail(name: String, email: String) {
        val displayName = name.trim().ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
        _uiState.update {
            it.copy(
                session = UserSession(displayName, email.trim(), "email"),
                showSignInDialog = false,
                toastMessage = "Signed in as $displayName"
            )
        }
    }

    fun signInWithSimkl() {
        _uiState.update {
            it.copy(
                session = UserSession("Simkl Member", "member@simkl.local", "simkl"),
                settings = it.settings.copy(simklConnected = true),
                showSignInDialog = false,
                toastMessage = "Connected with Simkl"
            )
        }
    }

    fun signOut() {
        _uiState.update {
            it.copy(
                session = null,
                showProfilePopover = false,
                toastMessage = "Signed out"
            )
        }
    }

    fun setSearchVisible(visible: Boolean) = _uiState.update {
        it.copy(showSearchSheet = visible, showProfilePopover = false)
    }

    fun setProfilePopoverVisible(visible: Boolean) = _uiState.update {
        it.copy(showProfilePopover = visible)
    }

    fun setSettingsVisible(visible: Boolean) = _uiState.update {
        it.copy(showSettingsDialog = visible, showProfilePopover = false)
    }

    fun setSignInVisible(visible: Boolean) = _uiState.update {
        it.copy(showSignInDialog = visible, showProfilePopover = false)
    }

    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
}
