package com.sevenmovies.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sevenmovies.app.data.ContinueWatchingEntry
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SevenEase
import com.sevenmovies.app.ui.theme.SevenMotion
import com.sevenmovies.app.ui.theme.ShimmerBox
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.ui.theme.pressableScale
import java.util.Locale

private const val HERO_ADVANCE_MS = 10_000

@Composable
fun HeroCarousel(
    items: List<MediaItem>,
    onPlay: (MediaItem) -> Unit,
    onMoreInfo: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    var currentIndex by remember(items) { mutableIntStateOf(0) }
    val dotProgress = remember { Animatable(0f) }

    // 10-second linear progress animation matching .hero-dot[aria-selected="true"]:after
    LaunchedEffect(items, currentIndex) {
        dotProgress.snapTo(0f)
        if (items.size > 1) {
            dotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = HERO_ADVANCE_MS, easing = LinearEasing)
            )
            currentIndex = (currentIndex + 1) % items.size
        } else {
            dotProgress.snapTo(1f)
        }
    }

    val current = items[currentIndex.coerceIn(items.indices)]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(580.dp)
            .background(SevenColors.HeroBg)
    ) {
        Crossfade(
            targetState = current,
            animationSpec = tween(durationMillis = 700, easing = SevenEase),
            label = "heroBackdrop"
        ) { item ->
            AsyncImage(
                model = item.heroImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top vignette for Grim wordmark legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB3050507), Color.Transparent)
                    )
                )
        )

        // Horizontal left-edge cinematic shade matching .hero-shade
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xC7050507),
                        0.55f to Color(0x38050507),
                        1.0f to Color(0x18050507)
                    )
                )
        )

        // Multi-stop vertical bottom fade into --bg (#0f0f10)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.36f to Color(0x28050507),
                        0.66f to Color(0xB809090B),
                        0.88f to Color(0xEB0F0F10),
                        1.0f to SevenColors.Bg
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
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
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.14.em,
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
                        .heightIn(max = 84.dp)
                        .widthIn(max = 260.dp)
                )
            } else {
                Text(
                    text = current.title,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 40.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-0.075).em,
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

            // 3-line editorial overview
            if (current.description.isNotBlank()) {
                Text(
                    text = current.description,
                    fontFamily = ManropeFont,
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = Color(0xFFD8D4D6),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action Buttons (.hero-buttons) + Animated 10s Progress Dots (.hero-dots)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Primary Play Button (42dp height, --paper fill, #111 text)
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.Paper)
                            .pressableScale(0.96f) { onPlay(current) }
                            .padding(horizontal = 22.dp),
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
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = SevenColors.OnPaper
                        )
                    }

                    // Secondary More Info Button (42dp height, glass border)
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.SecondaryBtnBg)
                            .border(1.dp, SevenColors.SecondaryBtnBorder, RoundedCornerShape(999.dp))
                            .pressableScale(0.96f) { onMoreInfo(current) }
                            .padding(horizontal = 16.dp),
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
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = SevenColors.Paper
                        )
                    }
                }

                // Hero pagination dots with animated 10s progress bar inside active dot
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, _ ->
                        val active = idx == currentIndex
                        val isPast = idx < currentIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 34.dp else 7.dp,
                            animationSpec = tween(durationMillis = 300, easing = SevenEase),
                            label = "heroDotW_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        active -> Color(0x6BFFFFFF)
                                        isPast -> Color.White
                                        else -> Color(0x6BFFFFFF)
                                    }
                                )
                                .clickable { currentIndex = idx }
                        ) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(dotProgress.value.coerceIn(0f, 1f))
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                )
                            }
                        }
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
            .padding(top = 22.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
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
                fontSize = 18.sp,
                letterSpacing = (-0.04).em,
                color = SevenColors.Paper
            )
            Text(
                text = "Clear history",
                fontFamily = ManropeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = Color(0xFFA9A5AA),
                modifier = Modifier.clickable(onClick = onClearAll)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
        "S${entry.season} E${entry.episode} · $pct% watched"
    } else {
        "Movie · $pct% watched"
    }
    var loaded by remember(entry.item.key) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(256.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(SevenColors.PosterFallback)
            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
            .pressableScale(0.97f, onClick = onClick)
    ) {
        if (!loaded) {
            ShimmerBox(modifier = Modifier.fillMaxSize())
        }
        AsyncImage(
            model = entry.item.backdrop.ifBlank { entry.item.poster },
            contentDescription = entry.item.title,
            contentScale = ContentScale.Crop,
            onSuccess = { loaded = true },
            modifier = Modifier.fillMaxSize()
        )
        // .continue-overlay gradient + editorial title/sub inside card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color(0x28000000),
                        0.75f to Color(0x99000000),
                        1.0f to Color(0xE0000000)
                    )
                )
        )
        // Top-right remove button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x94000000))
                .border(1.dp, Color(0x52FFFFFF), CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        // Bottom overlay copy
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 13.dp, end = 13.dp, bottom = 13.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.item.title,
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = (-0.02).em,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                fontFamily = ManropeFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = Color(0xFFB6B2B8),
                maxLines = 1
            )
        }
        // .continue-bar (3dp progress track at bottom edge)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0x3DFFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(entry.progress.coerceIn(0.05f, 1f))
                    .background(Color.White)
            )
        }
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
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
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
                fontSize = 18.sp,
                letterSpacing = (-0.04).em,
                color = SevenColors.Paper
            )
            if (onHeaderClick != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Explore",
                        fontFamily = DmMonoFont,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.08.em,
                        color = SevenColors.Muted
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SevenColors.Accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(items, key = { idx, it -> "${title}_${it.key}_$idx" }) { idx, item ->
                MediaPosterCard(
                    item = item,
                    isSaved = item.key in watchlistKeys,
                    rankNumber = if (numbered) idx + 1 else null,
                    onClick = { onItemClick(item) },
                    onWatchlistClick = { onWatchlistClick(item) },
                    cardWidth = 128.dp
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
    var imageLoaded by remember(item.cardImage) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .then(if (cardWidth != null) Modifier.width(cardWidth) else Modifier.fillMaxWidth())
            .pressableScale(0.96f, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(SevenColors.PosterFallback)
                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
        ) {
            if (!imageLoaded) {
                ShimmerBox(modifier = Modifier.fillMaxSize())
            }
            AsyncImage(
                model = item.cardImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                modifier = Modifier.fillMaxSize()
            )

            // Subtle bottom gradient when rank number is shown so editorial numeral pops
            if (rankNumber != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC000000))
                            )
                        )
                )
                Text(
                    text = String.format(Locale.US, "%02d", rankNumber),
                    style = TextStyle(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.06).em,
                        color = SevenColors.Paper,
                        shadow = Shadow(
                            color = Color(0xE6000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f
                        )
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 5.dp)
                )
            }

            // Optional badge ("New release" etc. matching .card-badge)
            if (item.badge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(SevenColors.BadgeRed)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.badge,
                        fontFamily = ManropeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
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
                    .background(if (isSaved) SevenColors.Paper else Color(0x94000000))
                    .border(
                        1.dp,
                        if (isSaved) SevenColors.Paper else Color(0x52FFFFFF),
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
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            letterSpacing = (-0.01).em,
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
                    modifier = Modifier.size(10.5.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1f", item.rating),
                    fontFamily = DmMonoFont,
                    fontSize = 10.sp,
                    color = SevenColors.Ink2
                )
                Text("·", fontFamily = DmMonoFont, fontSize = 10.sp, color = SevenColors.Ink3)
            }
            if (item.year.isNotBlank()) {
                Text(
                    text = item.year,
                    fontFamily = DmMonoFont,
                    fontSize = 10.sp,
                    color = SevenColors.Muted
                )
                Text("·", fontFamily = DmMonoFont, fontSize = 10.sp, color = SevenColors.Ink3)
            }
            Text(
                text = item.typeLabel,
                fontFamily = DmMonoFont,
                fontSize = 10.sp,
                color = SevenColors.Muted
            )
        }
    }
}
