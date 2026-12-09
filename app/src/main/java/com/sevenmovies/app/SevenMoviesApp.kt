package com.sevenmovies.app

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.components.FloatingBottomNavPill
import com.sevenmovies.app.ui.components.MobileTopOverlayBar
import com.sevenmovies.app.ui.overlays.*
import com.sevenmovies.app.ui.screens.*
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SevenEase
import com.sevenmovies.app.ui.theme.SevenMotion
import com.sevenmovies.app.viewmodel.AppViewModel
import com.sevenmovies.app.viewmodel.MainTab
import java.net.URLDecoder
import java.net.URLEncoder

@Composable
fun SevenMoviesApp(viewModel: AppViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            viewModel.showToast("Could not open link")
        }
    }

    fun openDetail(mediaType: String, id: Int) {
        navController.navigate("detail/$mediaType/$id")
    }

    fun openWatch(mediaType: String, id: Int, season: Int? = null, episode: Int? = null) {
        val s = season ?: 0
        val e = episode ?: 0
        navController.navigate("watch/$mediaType/$id/$s/$e")
    }

    fun openPerson(id: Int) {
        navController.navigate("person/$id")
    }

    fun openGenre(mediaType: String, genreName: String) {
        val enc = URLEncoder.encode(genreName, "UTF-8")
        navController.navigate("genre/$mediaType/$enc")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        NavHost(
            navController = navController,
            startDestination = "main",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(tween(SevenMotion.NavMs, easing = SevenEase)) +
                    slideInHorizontally(tween(SevenMotion.NavMs, easing = SevenEase)) { it / 16 }
            },
            exitTransition = {
                fadeOut(tween(SevenMotion.FastMs, easing = SevenEase))
            },
            popEnterTransition = {
                fadeIn(tween(SevenMotion.NavMs, easing = SevenEase)) +
                    slideInHorizontally(tween(SevenMotion.NavMs, easing = SevenEase)) { -it / 20 }
            },
            popExitTransition = {
                fadeOut(tween(SevenMotion.FastMs, easing = SevenEase)) +
                    slideOutHorizontally(tween(SevenMotion.FastMs, easing = SevenEase)) { it / 16 }
            }
        ) {
            composable("main") {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            (fadeIn(tween(260, easing = SevenEase)) +
                                slideInVertically(tween(SevenMotion.NavMs, easing = SevenEase)) { it / 32 })
                                .togetherWith(fadeOut(tween(170, easing = SevenEase)))
                        },
                        label = "mainTabContent"
                    ) { activeTab ->
                        when (activeTab) {
                            MainTab.HOME, MainTab.MOVIES, MainTab.TV -> {
                                CatalogFeedScreen(
                                    tab = activeTab,
                                    bundle = viewModel.repository.bundle,
                                    uiState = uiState,
                                    onPlay = { item, s, e -> openWatch(item.mediaType, item.id, s, e) },
                                    onPlayNewEpisode = { ep -> openWatch("tv", ep.tmdbId, ep.season, ep.episode) },
                                    onOpenDetail = { item -> openDetail(item.mediaType, item.id) },
                                    onWatchlistClick = { item -> viewModel.openSaveMenuOrToggle(item) },
                                    onRemoveContinue = { viewModel.removeContinueWatching(it) },
                                    onClearContinue = { viewModel.clearContinueWatching() },
                                    onOpenGenre = { mt, g -> openGenre(mt, g) },
                                    onLoadMoreRails = { viewModel.loadMoreCatalogRails() },
                                    onFooterLink = { label -> viewModel.showToast("Grim · $label") }
                                )
                            }

                            MainTab.DISCOVER -> {
                                DiscoverScreen(
                                    filters = uiState.discoverFilters,
                                    items = uiState.discoverItems,
                                    totalResults = uiState.discoverTotalResults,
                                    loading = uiState.discoverLoading,
                                    loadingMore = uiState.discoverLoadingMore,
                                    hasMore = uiState.discoverPage < uiState.discoverTotalPages,
                                    watchlistKeys = uiState.watchlistKeys,
                                    onUpdateFilters = { viewModel.updateDiscoverFilters(it) },
                                    onResetFilters = { viewModel.resetDiscoverFilters() },
                                    onLoadMore = { viewModel.loadNextDiscoverPage() },
                                    onItemClick = { item -> openDetail(item.mediaType, item.id) },
                                    onWatchlistClick = { item -> viewModel.openSaveMenuOrToggle(item) }
                                )
                            }

                            MainTab.MY_LIST -> {
                                MyListScreen(
                                    allItems = viewModel.repository.allItems,
                                    savedItemsMap = uiState.savedItemsMap,
                                    watchlistKeys = uiState.watchlistKeys,
                                    customLists = uiState.customLists,
                                    selectedListId = uiState.selectedListId,
                                    onSelectList = { viewModel.selectListTab(it) },
                                    onCreateList = { viewModel.createCustomList(it) },
                                    onRenameList = { id, name -> viewModel.renameCustomList(id, name) },
                                    onToggleShareList = { viewModel.toggleShareCustomList(it) },
                                    onDeleteList = { viewModel.deleteCustomList(it) },
                                    onItemClick = { item -> openDetail(item.mediaType, item.id) },
                                    onRemoveFromCurrentList = { item ->
                                        if (uiState.selectedListId == "default") {
                                            viewModel.toggleWatchlist(item)
                                        } else {
                                            viewModel.toggleItemInCustomList(uiState.selectedListId, item)
                                        }
                                    },
                                    onExploreClick = { viewModel.selectTab(MainTab.DISCOVER) }
                                )
                            }
                        }
                    }

                    MobileTopOverlayBar(
                        onBrandClick = { viewModel.selectTab(MainTab.HOME) },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )

                    FloatingBottomNavPill(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = { viewModel.selectTab(it) },
                        onSearchClick = { viewModel.setSearchVisible(true) },
                        onSettingsClick = { viewModel.setProfilePopoverVisible(true) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            composable(
                route = "detail/{mediaType}/{id}",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType }
                )
            ) { entry ->
                val mediaType = entry.arguments?.getString("mediaType") ?: "movie"
                val id = entry.arguments?.getInt("id") ?: 0
                val initialDetail = remember(mediaType, id) { viewModel.repository.getDetailSync(mediaType, id) }
                val resumeEntry = remember(uiState.continueWatching, mediaType, id) {
                    uiState.continueWatching.firstOrNull { it.item.mediaType == mediaType && it.item.id == id }
                }

                MediaDetailScreen(
                    initialDetail = initialDetail,
                    watchlistKeys = uiState.watchlistKeys,
                    episodeProgress = uiState.episodeProgress,
                    resumeEntry = resumeEntry,
                    onLoadDetailLive = { viewModel.repository.loadDetailLive(mediaType, id) },
                    onLoadSeasonEpisodes = { tvId, seasonNum -> viewModel.repository.loadSeasonEpisodesLive(tvId, seasonNum) },
                    onFetchDownloads = { mt, mid, s, e -> viewModel.apiClient.fetchDownloads(mt, mid, s, e) },
                    onResolveDownloadUrl = { tok -> viewModel.apiClient.resolveDownloadUrl(tok) },
                    onBack = { navController.popBackStack() },
                    onPlay = { s, e -> openWatch(mediaType, id, s, e) },
                    onWatchTrailer = { ytKey -> openExternalUrl("https://www.youtube.com/watch?v=$ytKey") },
                    onToggleWatchlist = { d ->
                        val item = viewModel.repository.findItem(d.mediaType, d.id) ?: MediaItem(
                            id = d.id,
                            title = d.title,
                            year = d.year,
                            rating = d.rating,
                            backdrop = d.backdrop,
                            poster = d.poster,
                            mediaType = d.mediaType
                        )
                        viewModel.openSaveMenuOrToggle(item)
                    },
                    onShare = { d ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, "Watch ${d.title} (${d.year}) on Grim")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share ${d.title}"))
                    },
                    onGenreClick = { genre -> openGenre(mediaType, genre) },
                    onCastClick = { personId -> openPerson(personId) },
                    onRecommendationClick = { rec -> openDetail(rec.mediaType, rec.id) },
                    onRecommendationWatchlist = { rec -> viewModel.openSaveMenuOrToggle(rec) },
                    onOpenDownloadUrl = { url -> openExternalUrl(url) },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            composable(
                route = "watch/{mediaType}/{id}/{season}/{episode}",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("id") { type = NavType.IntType },
                    navArgument("season") { type = NavType.IntType },
                    navArgument("episode") { type = NavType.IntType }
                )
            ) { entry ->
                val mediaType = entry.arguments?.getString("mediaType") ?: "movie"
                val id = entry.arguments?.getInt("id") ?: 0
                val seasonArg = entry.arguments?.getInt("season") ?: 0
                val episodeArg = entry.arguments?.getInt("episode") ?: 0
                val season = if (mediaType == "tv") (if (seasonArg > 0) seasonArg else 1) else null
                val episode = if (mediaType == "tv") (if (episodeArg > 0) episodeArg else 1) else null

                var detail by remember(mediaType, id) { mutableStateOf(viewModel.repository.getDetailSync(mediaType, id)) }
                LaunchedEffect(mediaType, id) {
                    detail = viewModel.repository.loadDetailLive(mediaType, id)
                }

                val mediaItem = remember(detail) {
                    viewModel.repository.findItem(mediaType, id) ?: MediaItem(
                        id = detail.id,
                        title = detail.title,
                        year = detail.year,
                        rating = detail.rating,
                        backdrop = detail.backdrop,
                        poster = detail.poster,
                        mediaType = detail.mediaType
                    )
                }
                val resumeSec = remember(mediaType, id, season, episode) {
                    val found = uiState.continueWatching.firstOrNull {
                        it.item.key == mediaItem.key &&
                            (mediaType != "tv" || (it.season == season && it.episode == episode))
                    }
                    found?.currentTimeSec ?: 0.0
                }

                WatchPlayerScreen(
                    detail = detail,
                    season = season,
                    episode = episode,
                    resumeSec = resumeSec,
                    settings = uiState.settings,
                    preferredProvider = uiState.preferredProvider,
                    episodeProgress = uiState.episodeProgress,
                    onFetchPlaybackToken = { mt, mid, s, e -> viewModel.apiClient.fetchPlaybackToken(mt, mid, s, e) },
                    onLoadSeasonEpisodes = { tvId, sNum -> viewModel.repository.loadSeasonEpisodesLive(tvId, sNum) },
                    onFetchDownloads = { mt, mid, s, e -> viewModel.apiClient.fetchDownloads(mt, mid, s, e) },
                    onResolveDownloadUrl = { tok -> viewModel.apiClient.resolveDownloadUrl(tok) },
                    onProviderSelected = { prov -> viewModel.setPreferredProvider(prov) },
                    onBack = { navController.popBackStack() },
                    onSelectEpisode = { nextS, nextE ->
                        navController.navigate("watch/tv/$id/$nextS/$nextE") {
                            popUpTo("watch/$mediaType/$id/$seasonArg/$episodeArg") { inclusive = true }
                        }
                    },
                    onProgressChange = { prog, curSec, durSec ->
                        viewModel.recordPlaybackProgress(mediaItem, prog, curSec, durSec, season, episode)
                    },
                    onOpenDownloadUrl = { url -> openExternalUrl(url) },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            composable(
                route = "person/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                val initialPerson = remember(id) { viewModel.repository.getPersonSync(id) }
                PersonDetailScreen(
                    initialPerson = initialPerson,
                    onLoadPersonLive = { viewModel.repository.loadPersonLive(id) },
                    onBack = { navController.popBackStack() },
                    onCreditClick = { mt, mid -> openDetail(mt, mid) }
                )
            }

            composable(
                route = "genre/{mediaType}/{genreName}",
                arguments = listOf(
                    navArgument("mediaType") { type = NavType.StringType },
                    navArgument("genreName") { type = NavType.StringType }
                )
            ) { entry ->
                val mediaType = entry.arguments?.getString("mediaType") ?: "movie"
                val rawGenre = entry.arguments?.getString("genreName") ?: "Action"
                val genreName = URLDecoder.decode(rawGenre, "UTF-8")
                val initialItems = remember(mediaType, genreName) {
                    viewModel.repository.getItemsForGenreLocal(mediaType, genreName)
                }
                GenreHubScreen(
                    mediaType = mediaType,
                    genreName = genreName,
                    initialItems = initialItems,
                    watchlistKeys = uiState.watchlistKeys,
                    onLoadGenrePage = { page -> viewModel.repository.loadGenreItemsLive(mediaType, genreName, page) },
                    onBack = { navController.popBackStack() },
                    onItemClick = { item -> openDetail(item.mediaType, item.id) },
                    onWatchlistClick = { item -> viewModel.openSaveMenuOrToggle(item) },
                    onSelectOtherGenre = { mt, g -> openGenre(mt, g) }
                )
            }
        }

        // Global Overlays (Search, Profile Popover, Settings, Sign In, Save to List)
        if (uiState.showSearchSheet) {
            val trending = remember {
                (viewModel.repository.bundle.featuredMovies.take(8) + viewModel.repository.bundle.featuredTv.take(4)).distinctBy { it.key }
            }
            SearchOverlayDialog(
                recentSearches = uiState.recentSearches,
                trendingItems = trending,
                watchlistKeys = uiState.watchlistKeys,
                onSearch = { q -> viewModel.repository.searchLive(q) },
                onSaveRecent = { viewModel.addRecentSearch(it) },
                onRemoveRecent = { viewModel.removeRecentSearch(it) },
                onClearRecent = { viewModel.clearRecentSearches() },
                onItemClick = { item -> openDetail(item.mediaType, item.id) },
                onWatchlistClick = { item -> viewModel.openSaveMenuOrToggle(item) },
                onPersonClick = { pid -> openPerson(pid) },
                onDismiss = { viewModel.setSearchVisible(false) }
            )
        }

        if (uiState.showProfilePopover) {
            ProfilePopoverSheet(
                session = uiState.session,
                onSignInClick = { viewModel.setSignInVisible(true) },
                onSettingsClick = { viewModel.setSettingsVisible(true) },
                onSignOutClick = { viewModel.signOut() },
                onCommunityClick = { name -> viewModel.showToast("Grim $name community") },
                onDismiss = { viewModel.setProfilePopoverVisible(false) }
            )
        }

        if (uiState.showSettingsDialog) {
            SettingsDialog(
                settings = uiState.settings,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onConnectSimkl = {
                    viewModel.setSettingsVisible(false)
                    viewModel.setSignInVisible(true)
                },
                onImportSimkl = { viewModel.importFromSimkl() },
                onDismiss = { viewModel.setSettingsVisible(false) }
            )
        }

        if (uiState.showSignInDialog) {
            SignInDialog(
                authBusy = uiState.authBusy,
                authError = uiState.authError,
                simklPin = uiState.simklPin,
                onSignInEmail = { email, password -> viewModel.signInWithEmail(email, password) },
                onSignUpEmail = { name, email, password -> viewModel.signUpWithEmail(name, email, password) },
                onStartSimklPin = { viewModel.startSimklPinFlow() },
                onCancelSimklPin = { viewModel.cancelSimklPinFlow() },
                onOpenUrl = { url -> openExternalUrl(url) },
                onDismiss = { viewModel.setSignInVisible(false) }
            )
        }

        uiState.saveMenuItem?.let { item ->
            SaveToListSheet(
                item = item,
                inDefaultWatchlist = item.key in uiState.watchlistKeys,
                customLists = uiState.customLists,
                onToggleDefault = { viewModel.toggleWatchlist(item) },
                onToggleCustomList = { listId -> viewModel.toggleItemInCustomList(listId, item) },
                onCreateListWithItem = { name -> viewModel.createCustomList(name, item) },
                onDismiss = { viewModel.dismissSaveMenu() }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 78.dp, start = 20.dp, end = 20.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(999.dp),
                containerColor = SevenColors.Paper,
                contentColor = SevenColors.OnPaper
            ) {
                Text(data.visuals.message, fontFamily = ManropeFont)
            }
        }
    }
}
