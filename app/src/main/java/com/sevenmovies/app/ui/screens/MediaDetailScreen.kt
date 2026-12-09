package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sevenmovies.app.data.*
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.components.MetaDot
import com.sevenmovies.app.ui.components.SubPageTopBar
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailScreen(
    detail: MediaDetail,
    recommendations: List<MediaItem>,
    downloadSources: List<DownloadSource>,
    watchlistKeys: Set<String>,
    episodeProgress: Map<String, Float>,
    onBack: () -> Unit,
    onPlay: (Int?, Int?) -> Unit,
    onToggleWatchlist: () -> Unit,
    onShare: () -> Unit,
    onGenreClick: (String) -> Unit,
    onCastClick: (Int) -> Unit,
    onRecommendationClick: (MediaItem) -> Unit,
    onRecommendationWatchlist: (MediaItem) -> Unit,
    onDownloadSelected: (DownloadSource) -> Unit
) {
    val isTv = detail.mediaType == "tv"
    val itemKey = "${detail.mediaType}_${detail.id}"
    val isSaved = itemKey in watchlistKeys

    var trailerMuted by remember { mutableStateOf(true) }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var downloadLabel by remember { mutableStateOf(detail.title) }

    var selectedSeason by remember(detail.id) {
        mutableIntStateOf(detail.seasons.firstOrNull()?.seasonNumber ?: 1)
    }
    var seasonDropdownExpanded by remember { mutableStateOf(false) }
    var episodeQuery by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(false) }

    val seasonEpisodes = remember(detail, selectedSeason, episodeQuery, newestFirst) {
        val base = detail.episodes.filter { it.seasonNumber == selectedSeason }.ifEmpty {
            val count = detail.seasons.firstOrNull { it.seasonNumber == selectedSeason }?.episodeCount?.coerceIn(1, 12) ?: 8
            (1..count).map { ep ->
                EpisodeInfo(
                    id = detail.id * 1000 + selectedSeason * 100 + ep,
                    seasonNumber = selectedSeason,
                    episodeNumber = ep,
                    name = "Episode $ep",
                    overview = detail.overview,
                    runtime = if (detail.runtime > 0) detail.runtime else 44,
                    airDate = detail.year,
                    still = detail.backdrop
                )
            }
        }
        val filtered = if (episodeQuery.isBlank()) base else {
            val q = episodeQuery.trim().lowercase()
            base.filter { it.name.lowercase().contains(q) || it.episodeNumber.toString() == q }
        }
        if (newestFirst) filtered.reversed() else filtered
    }

    val watchedCount = remember(seasonEpisodes, episodeProgress) {
        seasonEpisodes.count { (episodeProgress["${detail.id}_${it.seasonNumber}_${it.episodeNumber}"] ?: 0f) >= 0.85f }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 64.dp)
        ) {
            // Hero Backdrop + Facts + Actions (.dp-hero)
            item(key = "dp_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(480.dp)
                        .background(SevenColors.HeroBg)
                ) {
                    AsyncImage(
                        model = detail.backdrop.ifBlank { detail.poster },
                        contentDescription = detail.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x99050507),
                                    0.35f to Color(0x33050507),
                                    0.68f to Color(0xCC0F0F10),
                                    1.0f to SevenColors.Bg
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = detail.title,
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 34.sp,
                            lineHeight = 35.sp,
                            letterSpacing = (-1.4).sp,
                            color = SevenColors.Paper
                        )

                        // Metadata Row: ★ rating · year · runtime / seasons · Certification badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (detail.rating > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = SevenColors.StarYellow,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f", detail.rating),
                                        fontFamily = DmMonoFont,
                                        fontSize = 12.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                                MetaDot()
                            }
                            if (detail.year.isNotBlank()) {
                                Text(detail.year, fontFamily = DmMonoFont, fontSize = 12.sp, color = SevenColors.Ink2)
                                MetaDot()
                            }
                            if (isTv && detail.seasons.isNotEmpty()) {
                                Text(
                                    text = "${detail.seasons.size} ${if (detail.seasons.size == 1) "season" else "seasons"}",
                                    fontFamily = DmMonoFont,
                                    fontSize = 12.sp,
                                    color = SevenColors.Ink2
                                )
                                MetaDot()
                            } else if (detail.runtime > 0) {
                                val hrs = detail.runtime / 60
                                val mins = detail.runtime % 60
                                val rt = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
                                Text(rt, fontFamily = DmMonoFont, fontSize = 12.sp, color = SevenColors.Ink2)
                                MetaDot()
                            }
                            if (detail.certification.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(1.dp, SevenColors.HairlineStrong, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = detail.certification,
                                        fontFamily = DmMonoFont,
                                        fontSize = 10.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                            }
                        }

                        // Genre links
                        if (detail.genres.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                detail.genres.take(4).forEach { genre ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(SevenColors.SecondaryBtnBg)
                                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                            .clickable { onGenreClick(genre) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = genre,
                                            fontFamily = ManropeFont,
                                            fontSize = 11.5.sp,
                                            color = SevenColors.Paper
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Overview + Action Bar (.dp-actions)
            item(key = "dp_overview_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (detail.overview.isNotBlank()) {
                        Text(
                            text = detail.overview,
                            fontFamily = ManropeFont,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = SevenColors.Ink2
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Primary Play button
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SevenColors.Paper)
                                .clickable { onPlay(if (isTv) selectedSeason else null, if (isTv) 1 else null) }
                                .padding(horizontal = 20.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = SevenColors.OnPaper,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isTv) "Play S${selectedSeason} E1" else "Play",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = SevenColors.OnPaper
                            )
                        }

                        // Watchlist icon button
                        CircleActionButton(
                            icon = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = "Watchlist",
                            active = isSaved,
                            onClick = onToggleWatchlist
                        )

                        // Share icon button
                        CircleActionButton(
                            icon = Icons.Outlined.Share,
                            contentDescription = "Share",
                            onClick = onShare
                        )

                        // Download icon button
                        CircleActionButton(
                            icon = Icons.Outlined.Download,
                            contentDescription = "Download",
                            onClick = {
                                downloadLabel = detail.title
                                showDownloadSheet = true
                            }
                        )
                    }

                    // Compact Domain Banner (matching detail page banner)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SevenColors.Surface2)
                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OFFICIAL DOMAINS",
                                fontFamily = DmMonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = SevenColors.Warn
                            )
                            Text(
                                text = "Bookmark 7domains.fans for always-working mirrors.",
                                fontFamily = ManropeFont,
                                fontSize = 12.sp,
                                color = SevenColors.Ink2
                            )
                        }
                        Text(
                            text = "7domains.fans",
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            color = SevenColors.Paper
                        )
                    }
                }
            }

            // TV Episodes Section (.dp-episodes)
            if (isTv) {
                item(key = "dp_episodes_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Episodes",
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 22.sp,
                                    color = SevenColors.Paper
                                )
                                Text(
                                    text = "$watchedCount of ${seasonEpisodes.size} episodes watched",
                                    fontFamily = DmMonoFont,
                                    fontSize = 11.sp,
                                    color = SevenColors.Muted
                                )
                            }

                            // Season Dropdown
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SevenColors.Surface2)
                                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                        .clickable { seasonDropdownExpanded = true }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = detail.seasons.firstOrNull { it.seasonNumber == selectedSeason }?.name
                                            ?: "Season $selectedSeason",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = SevenColors.Paper
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = SevenColors.Muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = seasonDropdownExpanded,
                                    onDismissRequest = { seasonDropdownExpanded = false },
                                    containerColor = SevenColors.PopoverBg
                                ) {
                                    detail.seasons.forEach { season ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${season.name} (${season.episodeCount})",
                                                    fontFamily = ManropeFont,
                                                    color = if (season.seasonNumber == selectedSeason) SevenColors.Paper else SevenColors.Ink2
                                                )
                                            },
                                            onClick = {
                                                selectedSeason = season.seasonNumber
                                                seasonDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Episode search + sort when season has many episodes
                        if (seasonEpisodes.size > 6 || episodeQuery.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = episodeQuery,
                                    onValueChange = { episodeQuery = it },
                                    placeholder = { Text("Search episodes...", fontSize = 13.sp, color = SevenColors.Ink3) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = SevenColors.Paper,
                                        unfocusedTextColor = SevenColors.Paper,
                                        focusedBorderColor = SevenColors.HairlineStrong,
                                        unfocusedBorderColor = SevenColors.Hairline,
                                        focusedContainerColor = SevenColors.Surface2,
                                        unfocusedContainerColor = SevenColors.Surface2
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SevenColors.Surface2)
                                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(10.dp))
                                        .clickable { newestFirst = !newestFirst }
                                        .padding(horizontal = 12.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = if (newestFirst) "Newest" else "Oldest",
                                        fontFamily = DmMonoFont,
                                        fontSize = 11.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                            }
                        }
                    }
                }

                items(seasonEpisodes, key = { "ep_${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                    val progress = episodeProgress["${detail.id}_${ep.seasonNumber}_${ep.episodeNumber}"] ?: 0f
                    EpisodeCard(
                        episode = ep,
                        fallbackImage = detail.backdrop,
                        progress = progress,
                        onPlay = { onPlay(ep.seasonNumber, ep.episodeNumber) },
                        onDownload = {
                            downloadLabel = "${detail.title} S${ep.seasonNumber}E${ep.episodeNumber}"
                            showDownloadSheet = true
                        }
                    )
                }
            }

            // Cast Rail (.cast-rail)
            if (detail.cast.isNotEmpty()) {
                item(key = "dp_cast") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Cast",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = SevenColors.Paper,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(detail.cast, key = { "cast_${it.id}_${it.name}" }) { member ->
                                Column(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clickable { onCastClick(member.id) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SevenColors.Surface2)
                                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (member.profile.isNotBlank()) {
                                            AsyncImage(
                                                model = member.profile,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = member.name.take(1).uppercase(),
                                                fontFamily = SpaceGroteskFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 26.sp,
                                                color = SevenColors.Ink3
                                            )
                                        }
                                    }
                                    Text(
                                        text = member.name,
                                        fontFamily = SpaceGroteskFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.Paper,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (member.character.isNotBlank()) {
                                        Text(
                                            text = member.character,
                                            fontFamily = ManropeFont,
                                            fontSize = 11.sp,
                                            color = SevenColors.Muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // More like this (.rel-grid)
            if (recommendations.isNotEmpty()) {
                item(key = "dp_more") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "More like this",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = SevenColors.Paper,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recommendations, key = { "rec_${it.key}" }) { item ->
                                MediaPosterCard(
                                    item = item,
                                    isSaved = item.key in watchlistKeys,
                                    onClick = { onRecommendationClick(item) },
                                    onWatchlistClick = { onRecommendationWatchlist(item) },
                                    cardWidth = 128.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating back + trailer mute header (.sn)
        SubPageTopBar(
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SevenColors.SecondaryBtnBg)
                        .border(1.dp, SevenColors.SecondaryBtnBorder, CircleShape)
                        .clickable { trailerMuted = !trailerMuted },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (trailerMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                        contentDescription = "Toggle trailer audio",
                        tint = SevenColors.Paper,
                        modifier = Modifier.size(19.dp)
                    )
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    // Download Modal Bottom Sheet (.dl-layer)
    if (showDownloadSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDownloadSheet = false },
            containerColor = SevenColors.SheetBg,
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
                    text = "DOWNLOAD",
                    fontFamily = DmMonoFont,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = SevenColors.Muted
                )
                Text(
                    text = downloadLabel,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = SevenColors.Paper
                )

                downloadSources.forEach { src ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (src.recommended) Color(0x1AF3F0EA) else SevenColors.Surface2)
                            .border(
                                1.dp,
                                if (src.recommended) SevenColors.HairlineStrong else SevenColors.Hairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                showDownloadSheet = false
                                onDownloadSelected(src)
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(SevenColors.Paper)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = src.quality,
                                        fontFamily = DmMonoFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.sp,
                                        color = SevenColors.OnPaper
                                    )
                                }
                                Text(
                                    text = src.sourceTag,
                                    fontFamily = DmMonoFont,
                                    fontSize = 11.sp,
                                    color = SevenColors.Ink2
                                )
                                if (src.recommended) {
                                    Text(
                                        text = "· Recommended",
                                        fontFamily = DmMonoFont,
                                        fontSize = 10.5.sp,
                                        color = SevenColors.GoodGreen
                                    )
                                }
                            }
                            Text(
                                text = "${src.size} · ${src.audio}",
                                fontFamily = ManropeFont,
                                fontSize = 12.sp,
                                color = SevenColors.Muted
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Download",
                            tint = SevenColors.Paper,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (active) SevenColors.Paper else SevenColors.SecondaryBtnBg)
            .border(
                1.dp,
                if (active) SevenColors.Paper else SevenColors.SecondaryBtnBorder,
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) SevenColors.OnPaper else SevenColors.Paper,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun EpisodeCard(
    episode: EpisodeInfo,
    fallbackImage: String,
    progress: Float,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    val isWatched = progress >= 0.85f
    val statusPill = when {
        isWatched -> "Watched"
        progress > 0.05f -> "Resume"
        episode.episodeNumber == 1 -> "Up next"
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SevenColors.Surface1)
            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(124.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(SevenColors.PosterFallback)
        ) {
            AsyncImage(
                model = episode.still.ifBlank { fallbackImage },
                contentDescription = episode.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (statusPill != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xCC0B0B0D))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusPill,
                        fontFamily = DmMonoFont,
                        fontSize = 9.sp,
                        color = if (isWatched) SevenColors.GoodGreen else SevenColors.Paper
                    )
                }
            }
            if (progress > 0.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x38FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .background(SevenColors.Paper)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "E${episode.episodeNumber} · ${episode.runtime} min",
                    fontFamily = DmMonoFont,
                    fontSize = 10.5.sp,
                    color = SevenColors.Muted
                )
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Download episode",
                    tint = SevenColors.Muted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onDownload)
                )
            }
            Text(
                text = episode.name,
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = SevenColors.Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    fontFamily = ManropeFont,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = SevenColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
