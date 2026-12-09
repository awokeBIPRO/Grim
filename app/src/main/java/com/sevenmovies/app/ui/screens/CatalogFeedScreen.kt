package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.sevenmovies.app.data.CatalogBundle
import com.sevenmovies.app.data.ContinueWatchingEntry
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.components.ContinueWatchingRail
import com.sevenmovies.app.ui.components.HeroCarousel
import com.sevenmovies.app.ui.components.MediaRail
import com.sevenmovies.app.ui.components.SevenFooter
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.viewmodel.AppUiState
import com.sevenmovies.app.viewmodel.MainTab

@Composable
fun CatalogFeedScreen(
    tab: MainTab,
    bundle: CatalogBundle,
    uiState: AppUiState,
    onPlay: (MediaItem, Int?, Int?) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onRemoveContinue: (String) -> Unit,
    onClearContinue: () -> Unit,
    onOpenGenre: (String, String) -> Unit,
    onFooterLink: (String) -> Unit
) {
    val heroItems = remember(tab, bundle) {
        when (tab) {
            MainTab.MOVIES -> bundle.heroMovies
            MainTab.TV -> bundle.heroTv
            else -> (bundle.heroMovies.take(3) + bundle.heroTv.take(2)).take(5)
        }
    }

    val genreRails = remember(tab, bundle) {
        when (tab) {
            MainTab.MOVIES -> bundle.genreRails.filter { it.mediaType == "movie" }
            MainTab.TV -> bundle.genreRails.filter { it.mediaType == "tv" }
            else -> bundle.genreRails
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        item(key = "hero_${tab.name}") {
            HeroCarousel(
                items = heroItems,
                onPlay = { item -> onPlay(item, if (item.isTv) 1 else null, if (item.isTv) 1 else null) },
                onMoreInfo = onOpenDetail
            )
        }

        if (tab == MainTab.HOME && uiState.settings.showContinueWatching && uiState.continueWatching.isNotEmpty()) {
            item(key = "continue_watching") {
                ContinueWatchingRail(
                    entries = uiState.continueWatching,
                    onItemClick = { entry: ContinueWatchingEntry ->
                        onPlay(entry.item, entry.season, entry.episode)
                    },
                    onRemove = onRemoveContinue,
                    onClearAll = onClearContinue
                )
            }
        }

        if (tab == MainTab.HOME) {
            item(key = "top_10") {
                MediaRail(
                    title = "Top 10 Today",
                    items = bundle.mostWatched.take(10),
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick,
                    numbered = true
                )
            }
            item(key = "trending_now") {
                MediaRail(
                    title = "Trending now",
                    items = bundle.featuredMovies,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
            item(key = "new_seasons") {
                MediaRail(
                    title = "New seasons",
                    items = bundle.featuredTv,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
            item(key = "top_rated") {
                MediaRail(
                    title = "Top rated",
                    items = bundle.topRated,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
        } else if (tab == MainTab.MOVIES) {
            item(key = "trending_movies") {
                MediaRail(
                    title = "Trending movies",
                    items = bundle.featuredMovies,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
            item(key = "popular_movies") {
                MediaRail(
                    title = "Popular movies",
                    items = bundle.popularMovies,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
            item(key = "top_rated_movies") {
                MediaRail(
                    title = "Critically acclaimed",
                    items = bundle.topRated,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
        } else if (tab == MainTab.TV) {
            item(key = "trending_tv") {
                MediaRail(
                    title = "Trending TV shows",
                    items = bundle.featuredTv,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
            item(key = "popular_tv") {
                MediaRail(
                    title = "Popular TV shows",
                    items = bundle.popularTv,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick
                )
            }
        }

        genreRails.forEachIndexed { idx, rail ->
            item(key = "genre_${tab.name}_${rail.title}_$idx") {
                MediaRail(
                    title = rail.title,
                    items = rail.items,
                    watchlistKeys = uiState.watchlistKeys,
                    onItemClick = onOpenDetail,
                    onWatchlistClick = onWatchlistClick,
                    onHeaderClick = {
                        val cleanName = rail.title.removeSuffix(" movies").removeSuffix(" TV")
                        onOpenGenre(rail.mediaType, cleanName)
                    }
                )
            }
        }

        item(key = "footer_${tab.name}") {
            SevenFooter(onLinkClick = onFooterLink)
        }
    }
}
