package com.sevenmovies.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sevenmovies.app.data.ContinueWatchingEntry
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HeroCarousel(
    items: List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    onMoreInfo: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    var currentIndex by remember(items) { mutableIntStateOf(0) }

    LaunchedEffect(items, currentIndex) {
        if (items.size > 1) {
            delay(10_000L)
            currentIndex = (currentIndex + 1) % items.size
        }
    }

    val current = items[currentIndex.coerceIn(items.indices)]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(520.dp)
            .background(SevenColors.HeroBg)
    ) {
        Crossfade(
            targetState = current,
            animationSpec = tween(650),
            label = "heroBackdrop"
        ) { item ->
            AsyncImage(
                model = item.heroImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top vignette for brand/ads legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB8050507), Color.Transparent)
                    )
                )
        )

        // Bottom cinema gradient matching .hero-shade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.38f to Color(0x40050507),
                        0.68f to Color(0xB8050507),
                        1.0f to SevenColors.Bg
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rank badge (.hero-badge)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x61000000))
                    .border(1.dp, Color(0x29FFFFFF), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(SevenColors.BadgeRed)
                )
                Text(
                    text = "#${currentIndex + 1} IN ${if (current.isTv) "SHOWS" else "MOVIES"}",
                    fontFamily = DmMonoFont,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    color = SevenColors.Paper
                )
            }

            // Title logo PNG or Space Grotesk display heading
            if (current.logo.isNotBlank()) {
                AsyncImage(
                    model = current.logo,
                    contentDescription = current.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(max = 68.dp)
                        .widthIn(max = 260.dp)
                )
            } else {
                Text(
                    text = current.title,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 36.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-1.6).sp,
                    color = SevenColors.Paper,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Meta row: ★ rating · year · Movie/Show · country
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (current.rating > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = SevenColors.StarYellow,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", current.rating),
                            fontFamily = DmMonoFont,
                            fontSize = 12.sp,
                            color = SevenColors.Paper
                        )
                    }
                    MetaDot()
                }
                if (current.year.isNotBlank()) {
                    Text(
                        text = current.year,
                        fontFamily = DmMonoFont,
                        fontSize = 12.sp,
                        color = SevenColors.Ink2
                    )
                    MetaDot()
                }
                Text(
                    text = current.typeLabel,
                    fontFamily = DmMonoFont,
                    fontSize = 12.sp,
                    color = SevenColors.Ink2
                )
                if (current.country.isNotBlank()) {
                    MetaDot()
                    Text(
                        text = current.country,
                        fontFamily = DmMonoFont,
                        fontSize = 12.sp,
                        color = SevenColors.Ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3-line overview
            if (current.description.isNotBlank()) {
                Text(
                    text = current.description,
                    fontFamily = ManropeFont,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = SevenColors.Ink2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action Buttons + Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Primary Play Button (--paper fill, #111 text)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.Paper)
                            .clickable { onPlay(current) }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = SevenColors.OnPaper,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Play",
                            fontFamily = ManropeFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = SevenColors.OnPaper
                        )
                    }

                    // Secondary More Info Button (glass border)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.SecondaryBtnBg)
                            .border(1.dp, SevenColors.SecondaryBtnBorder, RoundedCornerShape(999.dp))
                            .clickable { onMoreInfo(current) }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = SevenColors.Paper,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "More info",
                            fontFamily = ManropeFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = SevenColors.Paper
                        )
                    }
                }

                // Hero pagination dots
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items.forEachIndexed { idx, _ ->
                        val active = idx == currentIndex
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) SevenColors.Paper else Color(0x4DFFFFFF)
                                )
                                .clickable { currentIndex = idx }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetaDot() {
    Text(
        text = "·",
        fontFamily = DmMonoFont,
        fontSize = 12.sp,
        color = SevenColors.Ink3
    )
}

@Composable
fun ContinueWatchingRail(
    entries: List<ContinueWatchingEntry>,
    onItemClick: (ContinueWatchingEntry) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Continue watching",
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                letterSpacing = (-0.5).sp,
                color = SevenColors.Paper
            )
            Text(
                text = "Clear history",
                fontFamily = ManropeFont,
                fontSize = 12.sp,
                color = SevenColors.Muted,
                modifier = Modifier.clickable(onClick = onClearAll)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.item.key }) { entry ->
                ContinueWatchingCard(
                    entry = entry,
                    onClick = { onItemClick(entry) },
                    onRemove = { onRemove(entry.item.key) }
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    entry: ContinueWatchingEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val pct = (entry.progress * 100).toInt().coerceIn(1, 100)
    val sub = if (entry.item.isTv && entry.season != null && entry.episode != null) {
        "S${entry.season}:E${entry.episode} · $pct%"
    } else {
        "Movie · $pct%"
    }

    Column(
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onClick),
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
                model = entry.item.backdrop.ifBlank { entry.item.poster },
                contentDescription = entry.item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.5f to Color.Transparent,
                            1.0f to Color(0xCC000000)
                        )
                    )
            )
            // Remove button
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xB3000000))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove",
                    tint = SevenColors.Paper,
                    modifier = Modifier.size(14.dp)
                )
            }
            // Play icon badge
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
                    .border(1.dp, Color(0x4DFFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = SevenColors.Paper,
                    modifier = Modifier.size(20.dp)
                )
            }
            // Progress bar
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
                        .fillMaxWidth(entry.progress.coerceIn(0.05f, 1f))
                        .background(SevenColors.Paper)
                )
            }
        }
        Text(
            text = entry.item.title,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            color = SevenColors.Paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            fontFamily = DmMonoFont,
            fontSize = 11.sp,
            color = SevenColors.Muted,
            maxLines = 1
        )
    }
}

@Composable
fun MediaRail(
    title: String,
    items: List<MediaItem>,
    watchlistKeys: Set<String>,
    onItemClick: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onHeaderClick: (() -> Unit)? = null,
    numbered: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                letterSpacing = (-0.5).sp,
                color = SevenColors.Paper
            )
            if (onHeaderClick != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Explore",
                        fontFamily = DmMonoFont,
                        fontSize = 11.sp,
                        color = SevenColors.Muted
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SevenColors.Muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items, key = { idx, it -> "${title}_${it.key}_$idx" }) { idx, item ->
                MediaPosterCard(
                    item = item,
                    isSaved = item.key in watchlistKeys,
                    rankNumber = if (numbered) idx + 1 else null,
                    onClick = { onItemClick(item) },
                    onWatchlistClick = { onWatchlistClick(item) },
                    cardWidth = 132.dp
                )
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItem,
    isSaved: Boolean,
    onClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    modifier: Modifier = Modifier,
    rankNumber: Int? = null,
    cardWidth: Dp? = null
) {
    Column(
        modifier = modifier
            .then(if (cardWidth != null) Modifier.width(cardWidth) else Modifier.fillMaxWidth())
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(SevenColors.PosterFallback)
                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = item.cardImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Optional Top 10 rank number (01..10)
            if (rankNumber != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC0B0B0D))
                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", rankNumber),
                        fontFamily = DmMonoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = SevenColors.Paper
                    )
                }
            }

            // Optional badge ("New release" etc.)
            if (item.badge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(SevenColors.BadgeRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.badge,
                        fontFamily = DmMonoFont,
                        fontSize = 9.sp,
                        color = Color.White
                    )
                }
            }

            // Top-right Watchlist quick toggle (+ / ✓)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isSaved) SevenColors.Paper else Color(0x9E0B0B0D))
                    .border(
                        1.dp,
                        if (isSaved) SevenColors.Paper else Color(0x33FFFFFF),
                        CircleShape
                    )
                    .clickable(onClick = onWatchlistClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = if (isSaved) "Saved" else "Add to My List",
                    tint = if (isSaved) SevenColors.OnPaper else SevenColors.Paper,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            text = item.title,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = SevenColors.Paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (item.rating > 0) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = SevenColors.StarYellow,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1f", item.rating),
                    fontFamily = DmMonoFont,
                    fontSize = 11.sp,
                    color = SevenColors.Ink2
                )
                Text("·", fontFamily = DmMonoFont, fontSize = 11.sp, color = SevenColors.Ink3)
            }
            if (item.year.isNotBlank()) {
                Text(
                    text = item.year,
                    fontFamily = DmMonoFont,
                    fontSize = 11.sp,
                    color = SevenColors.Muted
                )
                Text("·", fontFamily = DmMonoFont, fontSize = 11.sp, color = SevenColors.Ink3)
            }
            Text(
                text = item.typeLabel,
                fontFamily = DmMonoFont,
                fontSize = 11.sp,
                color = SevenColors.Muted
            )
        }
    }
}
