package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sevenmovies.app.data.CatalogBundle
import com.sevenmovies.app.data.ContinueWatchingEntry
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.data.NewEpisodeItem
import com.sevenmovies.app.ui.components.ContinueWatchingRail
import com.sevenmovies.app.ui.components.HeroCarousel
import com.sevenmovies.app.ui.components.MediaRail
import com.sevenmovies.app.ui.components.SevenFooter
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.ui.theme.pressableScale
import com.sevenmovies.app.viewmodel.AppUiState
import com.sevenmovies.app.viewmodel.MainTab

@Composable
fun CatalogFeedScreen(
    tab: MainTab,
    bundle: CatalogBundle,
    uiState: AppUiState,
    onPlay: (MediaItem, Int?, Int?) -> Unit,
    onPlayNewEpisode: (NewEpisodeItem) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onRemoveContinue: (String) -> Unit,
    onClearContinue: () -> Unit,
    onOpenGenre: (String, String) -> Unit,
    onLoadMoreRails: () -> Unit,
    onFooterLink: (String) -> Unit
) {
    val listState = rememberLazyListState()

    val heroItems = remember(tab, bundle) {
        when (tab) {
            MainTab.MOVIES -> bundle.heroMovies
            MainTab.TV -> bundle.heroTv
            else -> (bundle.heroMovies.take(3) + bundle.heroTv.take(2)).take(5)
        }
    }

    val allGenreRails = remember(tab, bundle, uiState.extraCatalogRails) {
        val combined = (bundle.genreRails + uiState.extraCatalogRails).distinctBy { it.title }
        when (tab) {
            MainTab.MOVIES -> combined.filter { it.mediaType == "movie" }
            MainTab.TV -> combined.filter { it.mediaType == "tv" }
            else -> combined
        }
    }

    // Trigger infinite scroll (/api/catalog-more) near end of list
    val shouldLoadMore by remember(allGenreRails.size, uiState.catalogHasMore, uiState.catalogLoadingMore) {
        derivedStateOf {
            if (!uiState.catalogHasMore || uiState.catalogLoadingMore) return@derivedStateOf false
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMoreRails()
    }

    LazyColumn(
        state = listState,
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

        if (tab == MainTab.HOME && uiState.newEpisodes.isNotEmpty()) {
            item(key = "new_episodes") {
                NewEpisodesRail(
                    items = uiState.newEpisodes,
                    onItemClick = onPlayNewEpisode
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

        allGenreRails.forEachIndexed { idx, rail ->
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

        if (uiState.catalogLoadingMore) {
            item(key = "catalog_more_loader") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = SevenColors.Paper,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        item(key = "footer_${tab.name}") {
            SevenFooter(onLinkClick = onFooterLink)
        }
    }
}

@Composable
private fun NewEpisodesRail(
    items: List<NewEpisodeItem>,
    onItemClick: (NewEpisodeItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "New episodes",
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            letterSpacing = (-0.04).em,
            color = SevenColors.Paper,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "ne_${it.tmdbId}_${it.season}_${it.episode}" }) { ep ->
                Column(
                    modifier = Modifier
                        .width(204.dp)
                        .pressableScale(0.96f) { onItemClick(ep) },
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SevenColors.PosterFallback)
                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = ep.backdrop.ifBlank { ep.poster },
                            contentDescription = ep.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.45f to Color.Transparent,
                                        1.0f to Color(0xCC000000)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(SevenColors.BadgeRed)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "NEW",
                                fontFamily = DmMonoFont,
                                fontSize = 9.sp,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = ep.title,
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SevenColors.Paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        add("S${ep.season}:E${ep.episode}")
                        if (ep.airDateLabel.isNotBlank()) add(ep.airDateLabel)
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        fontFamily = DmMonoFont,
                        fontSize = 11.sp,
                        color = SevenColors.Muted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
