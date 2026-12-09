package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sevenmovies.app.data.DiscoverPageResult
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.data.PersonCredit
import com.sevenmovies.app.data.PersonDetail
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.components.SubPageTopBar
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.PageGlowWash
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.ShimmerBox
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.ui.theme.pressableScale

@Composable
fun PersonDetailScreen(
    initialPerson: PersonDetail,
    onLoadPersonLive: suspend () -> PersonDetail,
    onBack: () -> Unit,
    onCreditClick: (String, Int) -> Unit
) {
    var person by remember(initialPerson.id) { mutableStateOf(initialPerson) }
    var loading by remember(initialPerson.id) { mutableStateOf(true) }

    LaunchedEffect(initialPerson.id) {
        loading = true
        person = onLoadPersonLive()
        loading = false
    }

    var bioExpanded by remember(person.id) { mutableStateOf(false) }
    val movies = remember(person) { person.credits.filter { it.mediaType == "movie" } }
    val series = remember(person) { person.credits.filter { it.mediaType == "tv" } }
    val knownFor = remember(person) { person.credits.sortedByDescending { it.rating }.take(6) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        PageGlowWash(
            primaryColor = Color(0xFF33293E),
            secondaryColor = Color(0xFF202D3A),
            height = 280.dp
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SubPageTopBar(onBack = onBack, title = person.name, subtitle = person.department)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 56.dp)
            ) {
                item(key = "pp_head") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(112.dp)
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SevenColors.Surface1)
                                    .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (person.profile.isNotBlank()) {
                                    AsyncImage(
                                        model = person.profile,
                                        contentDescription = person.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = person.name.take(1).uppercase(),
                                        fontFamily = SpaceGroteskFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 36.sp,
                                        color = SevenColors.Ink3
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = person.name,
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 30.sp,
                                    lineHeight = 28.5.sp,
                                    letterSpacing = (-0.075).em,
                                    color = SevenColors.Paper
                                )
                                val facts = buildList {
                                    if (person.birthday.isNotBlank()) add("Born ${person.birthday}")
                                    if (person.birthplace.isNotBlank()) add(person.birthplace)
                                }.joinToString(" · ")
                                if (facts.isNotBlank()) {
                                    Text(
                                        text = facts,
                                        fontFamily = ManropeFont,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = Color(0xFF8F8B93)
                                    )
                                }
                            }
                        }

                        if (loading && person.biography.isBlank()) {
                            LinearProgressIndicator(
                                color = SevenColors.Paper,
                                trackColor = SevenColors.Surface2,
                                modifier = Modifier.fillMaxWidth().height(2.dp)
                            )
                        } else if (person.biography.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = person.biography,
                                    fontFamily = ManropeFont,
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp,
                                    color = SevenColors.Ink2,
                                    maxLines = if (bioExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (person.biography.length > 220) {
                                    Text(
                                        text = if (bioExpanded) "Less" else "Read more",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = SevenColors.Paper,
                                        modifier = Modifier.clickable { bioExpanded = !bioExpanded }
                                    )
                                }
                            }
                        }
                    }
                }

                if (knownFor.isNotEmpty()) {
                    item(key = "pp_known") {
                        CreditRailSection("Known for", knownFor, onCreditClick)
                    }
                }
                if (movies.isNotEmpty()) {
                    item(key = "pp_movies") {
                        CreditRailSection("Movies", movies, onCreditClick)
                    }
                }
                if (series.isNotEmpty()) {
                    item(key = "pp_series") {
                        CreditRailSection("Series", series, onCreditClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditRailSection(
    title: String,
    credits: List<PersonCredit>,
    onCreditClick: (String, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(1.dp)
                .background(SevenColors.Hairline)
        )
        Text(
            text = title,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            letterSpacing = (-0.04).em,
            color = SevenColors.Paper,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(credits, key = { "${title}_${it.mediaType}_${it.id}" }) { credit ->
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .pressableScale(0.96f) { onCreditClick(credit.mediaType, credit.id) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AsyncImage(
                        model = credit.poster.ifBlank { credit.backdrop },
                        contentDescription = credit.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SevenColors.PosterFallback)
                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = credit.title,
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = SevenColors.Paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        if (credit.year.isNotBlank()) add(credit.year)
                        if (credit.role.isNotBlank()) add(credit.role)
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        fontFamily = DmMonoFont,
                        fontSize = 10.5.sp,
                        color = SevenColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GenreHubScreen(
    mediaType: String,
    genreName: String,
    initialItems: List<MediaItem>,
    watchlistKeys: Set<String>,
    onLoadGenrePage: suspend (Int) -> DiscoverPageResult,
    onBack: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onSelectOtherGenre: (String, String) -> Unit
) {
    val isTv = mediaType == "tv"
    val heading = if (isTv) "$genreName TV Shows" else "$genreName Movies"
    val moreGenres = if (isTv) {
        listOf("Crime", "Drama", "Mystery", "Comedy", "Sci-Fi & Fantasy", "Animation")
    } else {
        listOf("Action", "Adventure", "Comedy", "Drama", "Science Fiction", "Horror", "Crime", "Family")
    }

    var items by remember(mediaType, genreName) { mutableStateOf(initialItems) }
    var page by remember(mediaType, genreName) { mutableIntStateOf(1) }
    var totalPages by remember(mediaType, genreName) { mutableIntStateOf(1) }
    var loading by remember(mediaType, genreName) { mutableStateOf(true) }
    var loadingMore by remember(mediaType, genreName) { mutableStateOf(false) }

    LaunchedEffect(mediaType, genreName) {
        loading = true
        val res = onLoadGenrePage(1)
        if (res.items.isNotEmpty()) {
            items = res.items
            page = res.page
            totalPages = res.totalPages
        }
        loading = false
    }

    val gridState = rememberLazyGridState()
    val shouldLoadMore by remember(items.size, page, totalPages, loading, loadingMore) {
        derivedStateOf {
            if (loading || loadingMore || page >= totalPages || items.isEmpty()) return@derivedStateOf false
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= items.size - 6
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            loadingMore = true
            val res = onLoadGenrePage(page + 1)
            if (res.items.isNotEmpty()) {
                items = (items + res.items).distinctBy { it.key }
                page = res.page
                totalPages = res.totalPages
            }
            loadingMore = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        PageGlowWash(
            primaryColor = Color(0xFF283546),
            secondaryColor = Color(0xFF31253B),
            height = 280.dp
        )

        Column(modifier = Modifier.fillMaxSize()) {
            SubPageTopBar(
                onBack = onBack,
                title = heading,
                subtitle = "Home › ${if (isTv) "TV Shows" else "Movies"} › $genreName"
            )

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 56.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(3) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = heading,
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 30.sp,
                            letterSpacing = (-0.075).em,
                            color = SevenColors.Paper
                        )
                        val firstTitle = items.firstOrNull()?.title ?: "top picks"
                        val lastTitle = items.lastOrNull()?.title ?: "cult classics"
                        Text(
                            text = "Stream ${genreName.lowercase()} ${if (isTv) "TV shows" else "movies"} in HD, from $firstTitle to $lastTitle.",
                            fontFamily = ManropeFont,
                            fontSize = 13.5.sp,
                            color = SevenColors.Ink2
                        )
                    }
                }

                if (loading && items.isEmpty()) {
                    items(12) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                } else {
                    items(items, key = { "hub_${it.key}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            isSaved = item.key in watchlistKeys,
                            onClick = { onItemClick(item) },
                            onWatchlistClick = { onWatchlistClick(item) }
                        )
                    }
                }

                if (loadingMore) {
                    item(span = { GridItemSpan(3) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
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

                item(span = { GridItemSpan(3) }) {
                    Column(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isTv) "MORE TV GENRES" else "MORE MOVIE GENRES",
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.16.em,
                            color = SevenColors.Muted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            moreGenres.filterNot { it.equals(genreName, ignoreCase = true) }.forEach { g ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SevenColors.Surface2)
                                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                        .clickable { onSelectOtherGenre(mediaType, g) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = g,
                                        fontFamily = ManropeFont,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
