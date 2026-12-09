package com.sevenmovies.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sevenmovies.app.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
    val savedItemsMap: Map<String, MediaItem> = emptyMap(),
    val customLists: List<CustomList> = emptyList(),
    val selectedListId: String = "default",
    val continueWatching: List<ContinueWatchingEntry> = emptyList(),
    val newEpisodes: List<NewEpisodeItem> = emptyList(),
    val episodeProgress: Map<String, Float> = emptyMap(), // key: "tvId_s_e" -> 0..1
    val extraCatalogRails: List<GenreRail> = emptyList(),
    val catalogHasMore: Boolean = true,
    val catalogLoadingMore: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val discoverFilters: DiscoverFilters = DiscoverFilters(),
    val discoverItems: List<MediaItem> = emptyList(),
    val discoverPage: Int = 1,
    val discoverTotalPages: Int = 1,
    val discoverTotalResults: Int = 0,
    val discoverLoading: Boolean = false,
    val discoverLoadingMore: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val preferredProvider: String = "earth",
    val session: UserSession? = null,
    val authBusy: Boolean = false,
    val authError: String = "",
    val simklPin: SimklPinState = SimklPinState(),
    val showSearchSheet: Boolean = false,
    val showProfilePopover: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showSignInDialog: Boolean = false,
    val saveMenuItem: MediaItem? = null,
    val toastMessage: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    val localStore = LocalStore(application.applicationContext)
    val apiClient = GrimApiClient(localStore)
    val repository = CatalogRepository(application.applicationContext, localStore, apiClient)

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var discoverJob: Job? = null
    private var simklPollJob: Job? = null
    private var lastProgressSyncMs = 0L

    init {
        refreshSessionAndRemoteData()
        loadDiscoverPage(page = 1, reset = true)
    }

    private fun initialState(): AppUiState {
        val settings = localStore.loadSettings()
        apiClient.baseUrl = settings.backendBaseUrl.trimEnd('/').ifBlank { "https://7movies.mn" }

        val storedWatchlist = localStore.loadWatchlistKeys()
        val savedItems = localStore.loadSavedItems().toMutableMap()
        val watchlistKeys = storedWatchlist ?: listOfNotNull(
            repository.bundle.heroMovies.getOrNull(0),
            repository.bundle.heroTv.getOrNull(0),
            repository.bundle.mostWatched.getOrNull(0)
        ).onEach { savedItems[it.key] = it }.map { it.key }.toSet()

        val continueWatching = localStore.loadContinueWatching() ?: emptyList()
        val episodeProgress = localStore.loadEpisodeProgress() ?: emptyMap()
        val recentSearches = localStore.loadRecentSearches()
            ?: listOf("Spider-Man", "Interstellar", "The Mentalist", "Dune")
        val customLists = localStore.loadCustomLists()

        return AppUiState(
            watchlistKeys = watchlistKeys,
            savedItemsMap = savedItems,
            customLists = customLists,
            continueWatching = continueWatching,
            episodeProgress = episodeProgress,
            recentSearches = recentSearches,
            discoverItems = repository.filterDiscoverLocal(DiscoverFilters()),
            settings = settings,
            preferredProvider = localStore.loadPreferredProvider()
        )
    }

    private fun refreshSessionAndRemoteData() {
        viewModelScope.launch {
            val session = apiClient.getSession()
            if (session != null) {
                _uiState.update {
                    it.copy(
                        session = session,
                        settings = if (session.provider == "simkl") it.settings.copy(simklConnected = true) else it.settings
                    )
                }
                syncFromRemoteAccount()
            }
            refreshNewEpisodes()
        }
    }

    private suspend fun syncFromRemoteAccount() {
        val remoteWatchlist = apiClient.fetchRemoteWatchlist()
        if (remoteWatchlist != null) {
            repository.rememberItems(remoteWatchlist)
            _uiState.update { state ->
                val mergedItems = state.savedItemsMap.toMutableMap()
                remoteWatchlist.forEach { mergedItems[it.key] = it }
                val mergedKeys = state.watchlistKeys + remoteWatchlist.map { it.key }
                localStore.saveSavedItems(mergedItems)
                localStore.saveWatchlistKeys(mergedKeys)
                state.copy(savedItemsMap = mergedItems, watchlistKeys = mergedKeys)
            }
        }
        val remoteLists = apiClient.fetchRemoteLists()
        if (remoteLists != null) {
            localStore.saveCustomLists(remoteLists)
            _uiState.update { it.copy(customLists = remoteLists) }
        }
    }

    private fun refreshNewEpisodes() {
        viewModelScope.launch {
            val tvIds = buildList {
                _uiState.value.continueWatching.filter { it.item.isTv }.forEach { add(it.item.id) }
                _uiState.value.watchlistKeys.filter { it.startsWith("tv_") }
                    .mapNotNull { it.removePrefix("tv_").toIntOrNull() }
                    .forEach { add(it) }
            }.distinct().take(15)

            if (tvIds.isNotEmpty()) {
                val items = apiClient.fetchNewEpisodes(tvIds)
                if (items.isNotEmpty()) {
                    _uiState.update { it.copy(newEpisodes = items) }
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, showProfilePopover = false) }
        if (tab == MainTab.DISCOVER && _uiState.value.discoverTotalResults == 0) {
            loadDiscoverPage(page = 1, reset = true)
        }
    }

    // =========================================================================
    // Infinite Catalog More Rails (/api/catalog-more)
    // =========================================================================
    fun loadMoreCatalogRails() {
        val st = _uiState.value
        if (st.catalogLoadingMore || !st.catalogHasMore) return
        _uiState.update { it.copy(catalogLoadingMore = true) }

        viewModelScope.launch {
            val existingTitles = (repository.bundle.genreRails.map { it.title } + st.extraCatalogRails.map { it.title }).distinct()
            val offset = st.extraCatalogRails.size
            val res = apiClient.fetchCatalogMore(offset, existingTitles)
            if (res != null) {
                val (rows, hasMore) = res
                rows.forEach { repository.rememberItems(it.items) }
                _uiState.update { cur ->
                    val seen = (repository.bundle.genreRails.map { it.title } + cur.extraCatalogRails.map { it.title }).toSet()
                    val fresh = rows.filterNot { it.title in seen }
                    cur.copy(
                        extraCatalogRails = cur.extraCatalogRails + fresh,
                        catalogHasMore = hasMore && fresh.isNotEmpty(),
                        catalogLoadingMore = false
                    )
                }
            } else {
                _uiState.update { it.copy(catalogLoadingMore = false, catalogHasMore = false) }
            }
        }
    }

    // =========================================================================
    // Live Discover & Pagination (/api/discover)
    // =========================================================================
    fun updateDiscoverFilters(transform: (DiscoverFilters) -> DiscoverFilters) {
        _uiState.update { it.copy(discoverFilters = transform(it.discoverFilters)) }
        loadDiscoverPage(page = 1, reset = true)
    }

    fun resetDiscoverFilters() {
        _uiState.update { it.copy(discoverFilters = DiscoverFilters(mediaType = it.discoverFilters.mediaType)) }
        loadDiscoverPage(page = 1, reset = true)
    }

    fun loadNextDiscoverPage() {
        val st = _uiState.value
        if (st.discoverLoading || st.discoverLoadingMore || st.discoverPage >= st.discoverTotalPages) return
        loadDiscoverPage(page = st.discoverPage + 1, reset = false)
    }

    private fun loadDiscoverPage(page: Int, reset: Boolean) {
        discoverJob?.cancel()
        val filters = _uiState.value.discoverFilters
        _uiState.update {
            if (reset) it.copy(discoverLoading = true) else it.copy(discoverLoadingMore = true)
        }
        discoverJob = viewModelScope.launch {
            val res = repository.discoverLive(filters, page)
            _uiState.update { cur ->
                val merged = if (reset) res.items else (cur.discoverItems + res.items).distinctBy { it.key }
                cur.copy(
                    discoverItems = merged,
                    discoverPage = res.page,
                    discoverTotalPages = res.totalPages,
                    discoverTotalResults = res.totalResults,
                    discoverLoading = false,
                    discoverLoadingMore = false
                )
            }
        }
    }

    // =========================================================================
    // Watchlist & Custom Lists (Local + Live Sync)
    // =========================================================================
    fun toggleWatchlist(item: MediaItem) {
        repository.rememberItem(item)
        val exists = item.key in _uiState.value.watchlistKeys
        _uiState.update { state ->
            val updatedKeys = if (exists) state.watchlistKeys - item.key else state.watchlistKeys + item.key
            val updatedItems = state.savedItemsMap + (item.key to item)
            localStore.saveWatchlistKeys(updatedKeys)
            localStore.saveSavedItems(updatedItems)
            state.copy(
                watchlistKeys = updatedKeys,
                savedItemsMap = updatedItems,
                toastMessage = if (exists) "Removed from My List" else "Added to My List"
            )
        }
        if (_uiState.value.session != null) {
            viewModelScope.launch { apiClient.syncWatchlistItem(item, add = !exists) }
        }
    }

    fun openSaveMenuOrToggle(item: MediaItem) {
        repository.rememberItem(item)
        if (_uiState.value.customLists.isEmpty()) {
            toggleWatchlist(item)
        } else {
            _uiState.update { it.copy(saveMenuItem = item) }
        }
    }

    fun dismissSaveMenu() = _uiState.update { it.copy(saveMenuItem = null) }

    fun toggleItemInCustomList(listId: String, item: MediaItem) {
        repository.rememberItem(item)
        var added = false
        _uiState.update { state ->
            val updatedItems = state.savedItemsMap + (item.key to item)
            val updatedLists = state.customLists.map { list ->
                if (list.id == listId) {
                    added = item.key !in list.itemKeys
                    val next = if (added) list.itemKeys + item.key else list.itemKeys - item.key
                    list.copy(itemKeys = next)
                } else list
            }
            localStore.saveSavedItems(updatedItems)
            localStore.saveCustomLists(updatedLists)
            state.copy(savedItemsMap = updatedItems, customLists = updatedLists)
        }
        if (_uiState.value.session != null) {
            viewModelScope.launch { apiClient.syncRemoteListItem(listId, item, added) }
        }
    }

    fun createCustomList(name: String, initialItem: MediaItem? = null) {
        val trimmed = name.trim().take(40)
        if (trimmed.isEmpty()) return
        initialItem?.let { repository.rememberItem(it) }

        val localList = CustomList(
            id = UUID.randomUUID().toString().take(8),
            name = trimmed,
            itemKeys = if (initialItem != null) setOf(initialItem.key) else emptySet()
        )
        _uiState.update { state ->
            val updatedItems = if (initialItem != null) state.savedItemsMap + (initialItem.key to initialItem) else state.savedItemsMap
            val updatedLists = state.customLists + localList
            localStore.saveSavedItems(updatedItems)
            localStore.saveCustomLists(updatedLists)
            state.copy(
                savedItemsMap = updatedItems,
                customLists = updatedLists,
                selectedListId = localList.id,
                toastMessage = "Created \"$trimmed\""
            )
        }
        if (_uiState.value.session != null) {
            viewModelScope.launch {
                val remote = apiClient.createRemoteList(trimmed)
                if (remote != null) {
                    initialItem?.let { apiClient.syncRemoteListItem(remote.id, it, true) }
                    _uiState.update { st ->
                        val replaced = st.customLists.map {
                            if (it.id == localList.id) it.copy(id = remote.id) else it
                        }
                        localStore.saveCustomLists(replaced)
                        st.copy(
                            customLists = replaced,
                            selectedListId = if (st.selectedListId == localList.id) remote.id else st.selectedListId
                        )
                    }
                }
            }
        }
    }

    fun renameCustomList(listId: String, newName: String) {
        val trimmed = newName.trim().take(40)
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updated = state.customLists.map { if (it.id == listId) it.copy(name = trimmed) else it }
            localStore.saveCustomLists(updated)
            state.copy(customLists = updated, toastMessage = "Renamed list")
        }
    }

    fun toggleShareCustomList(listId: String) {
        _uiState.update { state ->
            val updated = state.customLists.map {
                if (it.id == listId) it.copy(isShared = !it.isShared) else it
            }
            localStore.saveCustomLists(updated)
            state.copy(customLists = updated)
        }
    }

    fun deleteCustomList(listId: String) {
        _uiState.update { state ->
            val updated = state.customLists.filterNot { it.id == listId }
            localStore.saveCustomLists(updated)
            state.copy(
                customLists = updated,
                selectedListId = if (state.selectedListId == listId) "default" else state.selectedListId,
                toastMessage = "List deleted"
            )
        }
    }

    fun selectListTab(listId: String) = _uiState.update { it.copy(selectedListId = listId) }

    // =========================================================================
    // Playback Progress & Provider Preference
    // =========================================================================
    fun recordPlaybackProgress(
        item: MediaItem,
        progress: Float,
        currentTimeSec: Double = 0.0,
        durationSec: Double = 0.0,
        season: Int? = null,
        episode: Int? = null
    ) {
        if (!_uiState.value.settings.watchHistory) return
        repository.rememberItem(item)
        val clamped = progress.coerceIn(0.02f, 1f)
        _uiState.update { state ->
            val filtered = state.continueWatching.filterNot { it.item.key == item.key }
            val entry = ContinueWatchingEntry(
                item = item,
                progress = clamped,
                currentTimeSec = currentTimeSec,
                durationSec = durationSec,
                season = season,
                episode = episode,
                updatedAt = System.currentTimeMillis()
            )
            val nextList = (listOf(entry) + filtered).take(40)
            val nextEpProgress = if (item.isTv && season != null && episode != null) {
                state.episodeProgress + ("${item.id}_${season}_$episode" to clamped)
            } else state.episodeProgress
            localStore.saveContinueWatching(nextList)
            localStore.saveEpisodeProgress(nextEpProgress)
            state.copy(continueWatching = nextList, episodeProgress = nextEpProgress)
        }

        val now = System.currentTimeMillis()
        if (_uiState.value.session != null && durationSec > 0 && now - lastProgressSyncMs > 20_000L) {
            lastProgressSyncMs = now
            viewModelScope.launch {
                apiClient.syncProgress(item, currentTimeSec, durationSec, season, episode)
            }
        }
    }

    fun removeContinueWatching(itemKey: String) {
        _uiState.update { state ->
            val updated = state.continueWatching.filterNot { c -> c.item.key == itemKey }
            localStore.saveContinueWatching(updated)
            state.copy(continueWatching = updated)
        }
    }

    fun clearContinueWatching() {
        localStore.saveContinueWatching(emptyList())
        _uiState.update { it.copy(continueWatching = emptyList(), toastMessage = "Watch history cleared") }
    }

    fun setPreferredProvider(provider: String) {
        localStore.savePreferredProvider(provider)
        _uiState.update { it.copy(preferredProvider = provider) }
    }

    // =========================================================================
    // Recent Searches & Settings
    // =========================================================================
    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.length < 2 || !_uiState.value.settings.recentSearches) return
        _uiState.update { state ->
            val next = (listOf(q) + state.recentSearches.filterNot { it.equals(q, ignoreCase = true) }).take(8)
            localStore.saveRecentSearches(next)
            state.copy(recentSearches = next)
        }
    }

    fun removeRecentSearch(query: String) {
        _uiState.update { state ->
            val next = state.recentSearches.filterNot { s -> s == query }
            localStore.saveRecentSearches(next)
            state.copy(recentSearches = next)
        }
    }

    fun clearRecentSearches() {
        localStore.saveRecentSearches(emptyList())
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            localStore.saveSettings(updated)
            val normalizedUrl = updated.backendBaseUrl.trim().trimEnd('/').ifBlank { "https://7movies.mn" }
            apiClient.baseUrl = normalizedUrl
            state.copy(settings = updated.copy(backendBaseUrl = normalizedUrl))
        }
    }

    // =========================================================================
    // Live Auth (Email + Simkl PIN)
    // =========================================================================
    fun signInWithEmail(email: String, password: String) {
        _uiState.update { it.copy(authBusy = true, authError = "") }
        viewModelScope.launch {
            val result = apiClient.signInEmail(email, password)
            result.onSuccess { session ->
                _uiState.update {
                    it.copy(
                        session = session,
                        authBusy = false,
                        authError = "",
                        showSignInDialog = false,
                        toastMessage = "Signed in as ${session.name}"
                    )
                }
                syncFromRemoteAccount()
            }.onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = err.message ?: "Sign in failed") }
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        _uiState.update { it.copy(authBusy = true, authError = "") }
        viewModelScope.launch {
            val result = apiClient.signUpEmail(name, email, password)
            result.onSuccess { session ->
                _uiState.update {
                    it.copy(
                        session = session,
                        authBusy = false,
                        authError = "",
                        showSignInDialog = false,
                        toastMessage = "Welcome, ${session.name}"
                    )
                }
                syncFromRemoteAccount()
            }.onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = err.message ?: "Sign up failed") }
            }
        }
    }

    fun startSimklPinFlow() {
        simklPollJob?.cancel()
        _uiState.update { it.copy(simklPin = SimklPinState(loading = true)) }
        simklPollJob = viewModelScope.launch {
            val startRes = apiClient.startSimklPin()
            startRes.onFailure { err ->
                _uiState.update { it.copy(simklPin = SimklPinState(error = err.message ?: "Simkl PIN unavailable")) }
                return@launch
            }.onSuccess { pin ->
                _uiState.update { it.copy(simklPin = pin) }
                // Poll every 5 seconds for up to 3 minutes
                repeat(36) {
                    if (!isActive) return@launch
                    delay(5000L)
                    val status = apiClient.pollSimklPin()
                    if (status == "signed-in" || status == "approved" || status == "ok") {
                        val session = apiClient.getSession() ?: UserSession("Simkl Member", "member@simkl.local", "simkl")
                        _uiState.update {
                            val updatedSettings = it.settings.copy(simklConnected = true)
                            localStore.saveSettings(updatedSettings)
                            it.copy(
                                session = session,
                                settings = updatedSettings,
                                showSignInDialog = false,
                                simklPin = SimklPinState(),
                                toastMessage = "Connected with Simkl"
                            )
                        }
                        syncFromRemoteAccount()
                        return@launch
                    } else if (status == "expired") {
                        _uiState.update { it.copy(simklPin = pin.copy(error = "Code expired. Tap Retry.")) }
                        return@launch
                    }
                }
            }
        }
    }

    fun cancelSimklPinFlow() {
        simklPollJob?.cancel()
        _uiState.update { it.copy(simklPin = SimklPinState()) }
    }

    fun importFromSimkl() {
        viewModelScope.launch {
            val res = apiClient.importFromSimkl()
            res.onSuccess { msg ->
                syncFromRemoteAccount()
                showToast(msg)
            }.onFailure { err ->
                showToast(err.message ?: "Simkl import failed")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            apiClient.signOut()
            _uiState.update {
                it.copy(
                    session = null,
                    showProfilePopover = false,
                    toastMessage = "Signed out"
                )
            }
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

    fun setSignInVisible(visible: Boolean) {
        if (!visible) cancelSimklPinFlow()
        _uiState.update { it.copy(showSignInDialog = visible, showProfilePopover = false, authError = "") }
    }

    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
    fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
}
