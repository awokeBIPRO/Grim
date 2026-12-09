package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.data.DiscoverFilters
import com.sevenmovies.app.data.GrimCatalogDefs
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.PageGlowWash
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.ShimmerBox
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import java.text.NumberFormat
import java.util.Locale

private val yearOptions = listOf(
    "Any year", "2026", "2025", "2024", "2023", "2022", "2021", "2020",
    "2020s", "2010s", "2000s", "1990s", "1980s", "1970s", "Before 1970"
)
private val ratingOptions = listOf("Any rating", "5+", "6+", "7+", "8+")
private val movieLengthOptions = listOf("Any length", "Under 90 min", "90 min – 2 hrs", "Over 2 hrs")
private val tvLengthOptions = listOf("Any length", "Episodes under 30 min", "30–60 min episodes", "Hour-long episodes")
private val sortOptions = listOf("Most popular", "Highest rated", "Newest", "Oldest", "Hidden gems")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    filters: DiscoverFilters,
    items: List<MediaItem>,
    totalResults: Int,
    loading: Boolean,
    loadingMore: Boolean,
    hasMore: Boolean,
    watchlistKeys: Set<String>,
    onUpdateFilters: ((DiscoverFilters) -> DiscoverFilters) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit
) {
    var activeFilterSheet by remember { mutableStateOf<String?>(null) }
    val gridState = rememberLazyGridState()

    // Trigger infinite scroll when near bottom of grid
    val shouldLoadMore by remember(items.size, loading, loadingMore, hasMore) {
        derivedStateOf {
            if (!hasMore || loading || loadingMore || items.isEmpty()) return@derivedStateOf false
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= items.size - 6
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val hasActiveFilters = filters.genre != "All" ||
        filters.year != "Any year" ||
        filters.rating != "Any rating" ||
        filters.language != "Any language" ||
        filters.length != "Any length" ||
        filters.service != "Any service" ||
        filters.sort != "Most popular"

    val countLabel = remember(totalResults, items.size) {
        val n = if (totalResults > 0) totalResults else items.size
        if (n >= 10_000) "10,000+ titles"
        else "${NumberFormat.getIntegerInstance(Locale.US).format(n)} titles"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        PageGlowWash(
            primaryColor = Color(0xFF273B4F),
            secondaryColor = Color(0xFF342847),
            height = 340.dp
        )

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 84.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Discover",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 30.sp,
                            letterSpacing = (-0.075).em,
                            color = SevenColors.Paper
                        )

                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x0AFFFFFF))
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("movie" to "Movies", "tv" to "TV shows").forEach { (type, label) ->
                                val selected = filters.mediaType == type
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) SevenColors.Paper else Color.Transparent)
                                        .clickable {
                                            if (!selected) {
                                                onUpdateFilters {
                                                    it.copy(mediaType = type, genre = "All", length = "Any length")
                                                }
                                            }
                                        }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = if (selected) SevenColors.OnPaper else SevenColors.Ink2
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = if (filters.genre == "All") "Genre" else filters.genre,
                            active = filters.genre != "All",
                            onClick = { activeFilterSheet = "Genre" }
                        )
                        FilterPill(
                            label = if (filters.year == "Any year") "Year" else filters.year,
                            active = filters.year != "Any year",
                            onClick = { activeFilterSheet = "Year" }
                        )
                        FilterPill(
                            label = if (filters.rating == "Any rating") "Rating" else "★ ${filters.rating}",
                            active = filters.rating != "Any rating",
                            onClick = { activeFilterSheet = "Rating" }
                        )
                        FilterPill(
                            label = if (filters.language == "Any language") "Language" else filters.language,
                            active = filters.language != "Any language",
                            onClick = { activeFilterSheet = "Language" }
                        )
                        FilterPill(
                            label = if (filters.length == "Any length") "Length" else filters.length,
                            active = filters.length != "Any length",
                            onClick = { activeFilterSheet = "Length" }
                        )
                        FilterPill(
                            label = if (filters.service == "Any service") "Service" else filters.service,
                            active = filters.service != "Any service",
                            onClick = { activeFilterSheet = "Service" }
                        )
                        FilterPill(
                            label = "Sort: ${filters.sort}",
                            active = filters.sort != "Most popular",
                            onClick = { activeFilterSheet = "Sort" }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(SevenColors.Hairline)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (loading) "Loading..." else countLabel,
                                    fontFamily = ManropeFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = SevenColors.Ink3
                                )
                                if (hasActiveFilters) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable(onClick = onResetFilters)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset",
                                            tint = SevenColors.Paper,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Reset",
                                            fontFamily = ManropeFont,
                                            fontSize = 12.5.sp,
                                            color = SevenColors.Paper
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x08FFFFFF))
                                    .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                    .clickable { items.randomOrNull()?.let(onItemClick) }
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = null,
                                    tint = SevenColors.Paper,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Pick one for me",
                                    fontFamily = ManropeFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = SevenColors.Paper
                                )
                            }
                        }
                    }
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
                items(items, key = { "disc_${it.key}" }) { item ->
                    MediaPosterCard(
                        item = item,
                        isSaved = item.key in watchlistKeys,
                        onClick = { onItemClick(item) },
                        onWatchlistClick = { onWatchlistClick(item) }
                    )
                }

                if (loadingMore) {
                    item(span = { GridItemSpan(3) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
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
            }
        }
    }

    if (activeFilterSheet != null) {
        val kind = activeFilterSheet!!
        val options = when (kind) {
            "Genre" -> listOf("All") + (if (filters.mediaType == "tv") GrimCatalogDefs.tvGenres else GrimCatalogDefs.movieGenres).map { it.name }
            "Year" -> yearOptions
            "Rating" -> ratingOptions
            "Language" -> listOf("Any language") + GrimCatalogDefs.languages.map { it.name }
            "Length" -> if (filters.mediaType == "tv") tvLengthOptions else movieLengthOptions
            "Service" -> listOf("Any service") + GrimCatalogDefs.services.map { it.name }
            else -> sortOptions
        }
        val selectedValue = when (kind) {
            "Genre" -> filters.genre
            "Year" -> filters.year
            "Rating" -> filters.rating
            "Language" -> filters.language
            "Length" -> filters.length
            "Service" -> filters.service
            else -> filters.sort
        }

        ModalBottomSheet(
            onDismissRequest = { activeFilterSheet = null },
            containerColor = SevenColors.PopoverBg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = kind.uppercase(),
                    fontFamily = DmMonoFont,
                    fontSize = 11.sp,
                    letterSpacing = 0.16.em,
                    color = SevenColors.Muted
                )

                val chunked = remember(options) { options.chunked(2) }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chunked.size) { rowIdx ->
                        val row = chunked[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { opt ->
                                val isSel = opt == selectedValue
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) SevenColors.Paper else SevenColors.Surface2)
                                        .border(
                                            1.dp,
                                            if (isSel) SevenColors.Paper else SevenColors.Hairline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onUpdateFilters { f ->
                                                when (kind) {
                                                    "Genre" -> f.copy(genre = opt)
                                                    "Year" -> f.copy(year = opt)
                                                    "Rating" -> f.copy(rating = opt)
                                                    "Language" -> f.copy(language = opt)
                                                    "Length" -> f.copy(length = opt)
                                                    "Service" -> f.copy(service = opt)
                                                    else -> f.copy(sort = opt)
                                                }
                                            }
                                            activeFilterSheet = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 11.dp)
                                ) {
                                    Text(
                                        text = opt,
                                        fontFamily = ManropeFont,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        color = if (isSel) SevenColors.OnPaper else SevenColors.Paper,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) Color(0x1FF3F0EA) else Color(0x0AFFFFFF))
            .border(
                1.dp,
                if (active) SevenColors.HairlineStrong else SevenColors.Hairline,
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontFamily = ManropeFont,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            color = if (active) SevenColors.Paper else SevenColors.Ink2
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = if (active) SevenColors.Paper else SevenColors.Muted,
            modifier = Modifier.size(16.dp)
        )
    }
}
