package com.sevenmovies.app.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.sevenmovies.app.data.*
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.components.SevenToggleSwitch
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.PageGlowWash
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.ShimmerBox
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay

@Composable
fun SearchOverlayDialog(
    recentSearches: List<String>,
    trendingItems: List<MediaItem>,
    watchlistKeys: Set<String>,
    onSearch: suspend (String) -> Pair<List<MediaItem>, List<PersonDetail>>,
    onSaveRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onPersonClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember {
        mutableStateOf<Pair<List<MediaItem>, List<PersonDetail>>>(emptyList<MediaItem>() to emptyList())
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            searching = false
            results = emptyList<MediaItem>() to emptyList()
        } else {
            searching = true
            delay(240L)
            results = onSearch(trimmed)
            searching = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenColors.DialogBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color(0x66FFFFFF),
                    modifier = Modifier.size(24.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search movies, shows, people...",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Normal,
                            fontSize = 24.sp,
                            letterSpacing = (-0.03).em,
                            color = Color(0x59FFFFFF),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 24.sp,
                            letterSpacing = (-0.03).em,
                            color = Color.White
                        ),
                        cursorBrush = SolidColor(SevenColors.Paper),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = Color(0x8CFFFFFF),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { query = "" }
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x0DFFFFFF))
                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(6.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "esc",
                        fontFamily = DmMonoFont,
                        fontSize = 10.5.sp,
                        color = Color(0x80FFFFFF)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0x14FFFFFF))
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (query.trim().length < 2) {
                    if (recentSearches.isNotEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RECENT SEARCHES",
                                        fontFamily = DmMonoFont,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.16.em,
                                        color = Color(0x59FFFFFF)
                                    )
                                    Text(
                                        text = "CLEAR",
                                        fontFamily = DmMonoFont,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.14.em,
                                        color = Color(0x59FFFFFF),
                                        modifier = Modifier.clickable(onClick = onClearRecent)
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    recentSearches.forEach { term ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0x08FFFFFF))
                                                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(999.dp))
                                                .clickable { query = term }
                                                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                term,
                                                fontFamily = SpaceGroteskFont,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = Color(0xA6FFFFFF)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove",
                                                tint = Color(0x59FFFFFF),
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable { onRemoveRecent(term) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(span = { GridItemSpan(3) }) {
                        Text(
                            text = "TRENDING NOW",
                            fontFamily = DmMonoFont,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.16.em,
                            color = Color(0x59FFFFFF),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(trendingItems, key = { "trend_${it.key}" }) { item ->
                        MediaPosterCard(
                            item = item,
                            isSaved = item.key in watchlistKeys,
                            onClick = {
                                onDismiss()
                                onItemClick(item)
                            },
                            onWatchlistClick = { onWatchlistClick(item) }
                        )
                    }
                } else if (searching) {
                    items(9) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                } else {
                    val (matchedTitles, matchedPeople) = results
                    if (matchedPeople.isNotEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "PEOPLE",
                                    fontFamily = DmMonoFont,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.16.em,
                                    color = Color(0x59FFFFFF)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(matchedPeople, key = { "sp_${it.id}" }) { person ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0x08FFFFFF))
                                                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(999.dp))
                                                .clickable {
                                                    onSaveRecent(query)
                                                    onDismiss()
                                                    onPersonClick(person.id)
                                                }
                                                .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0x14FFFFFF)),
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
                                                    Text(person.name.take(1), color = SevenColors.Muted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                }
                                            }
                                            Column {
                                                Text(person.name, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SevenColors.Paper)
                                                Text(person.department, fontFamily = ManropeFont, fontSize = 10.5.sp, color = SevenColors.Muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (matchedTitles.isEmpty() && matchedPeople.isEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No matches for \"$query\"", fontFamily = SpaceGroteskFont, fontSize = 18.sp, color = SevenColors.Paper)
                                Text("Try another title, actor, or genre.", fontFamily = ManropeFont, fontSize = 13.sp, color = SevenColors.Muted)
                            }
                        }
                    } else {
                        items(matchedTitles, key = { "res_${it.key}" }) { item ->
                            MediaPosterCard(
                                item = item,
                                isSaved = item.key in watchlistKeys,
                                onClick = {
                                    onSaveRecent(query)
                                    onDismiss()
                                    onItemClick(item)
                                },
                                onWatchlistClick = { onWatchlistClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilePopoverSheet(
    session: UserSession?,
    onSignInClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onCommunityClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SevenColors.SheetBg,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SevenColors.Paper),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = session.name.take(1).uppercase(),
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SevenColors.OnPaper
                        )
                    }
                    Column {
                        Text(session.name, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = SevenColors.Paper)
                        Text(
                            text = if (session.provider == "simkl") "Signed in with Simkl" else session.email,
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            color = SevenColors.Muted
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SevenColors.Paper)
                        .clickable {
                            onDismiss()
                            onSignInClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sign in to sync watchlist",
                        fontFamily = ManropeFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = SevenColors.OnPaper
                    )
                }
            }

            SheetMenuRow(Icons.Outlined.Settings, "Settings", "Playback, appearance, backend, privacy") {
                onDismiss()
                onSettingsClick()
            }
            SheetMenuRow(Icons.Outlined.Forum, "Discord", "Join the Grim community") {
                onDismiss()
                onCommunityClick("Discord")
            }
            SheetMenuRow(Icons.Outlined.Send, "Telegram", "Announcements & updates") {
                onDismiss()
                onCommunityClick("Telegram")
            }

            if (session != null) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SevenColors.Hairline))
                SheetMenuRow(Icons.Outlined.Logout, "Sign out", null, tint = SevenColors.BadRed, iconTint = SevenColors.BadRed) {
                    onSignOutClick()
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SheetMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    tint: Color = Color(0xFFDDD9DD),
    iconTint: Color = Color(0xFFA8A4AE),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x0BFFFFFF))
            .border(1.dp, Color(0x12FFFFFF), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = tint)
            if (subtitle != null) {
                Text(subtitle, fontFamily = ManropeFont, fontSize = 12.sp, color = SevenColors.Muted)
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onConnectSimkl: () -> Unit,
    onImportSimkl: () -> Unit,
    onDismiss: () -> Unit
) {
    var qualityExpanded by remember { mutableStateOf(false) }
    var backendInput by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenColors.Bg)
        ) {
            PageGlowWash(
                primaryColor = Color(0xFF33303B),
                secondaryColor = Color(0xFF1F2733),
                height = 260.dp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.05).em,
                        color = SevenColors.Paper
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x0DFFFFFF))
                            .border(1.dp, Color(0x1AFFFFFF), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = SevenColors.Paper, modifier = Modifier.size(18.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettingsCardSection("Playback", "Defaults for video playback and episodes.") {
                        SettingsToggleRow(
                            title = "Autoplay next episode",
                            subtitle = "Automatically advance to the next episode when credits roll",
                            checked = settings.autoNextEpisode,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoNextEpisode = v) } }
                        )
                        SettingsRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Quality", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                                Text("Preferred streaming resolution", fontFamily = ManropeFont, fontSize = 12.5.sp, color = Color(0xFF8E8A91))
                            }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x12FFFFFF))
                                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                        .clickable { qualityExpanded = true }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(settings.quality, fontFamily = ManropeFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = SevenColors.Paper)
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SevenColors.Muted, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = qualityExpanded,
                                    onDismissRequest = { qualityExpanded = false },
                                    containerColor = SevenColors.PopoverBg
                                ) {
                                    listOf("Auto", "1080p", "720p", "480p", "360p").forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text(q, fontFamily = ManropeFont, color = SevenColors.Paper) },
                                            onClick = {
                                                onUpdateSettings { it.copy(quality = q) }
                                                qualityExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        SettingsRowDivider()
                        SettingsToggleRow(
                            title = "Title page trailer",
                            subtitle = "Show trailer action on detail screens",
                            checked = settings.heroTrailer,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(heroTrailer = v) } }
                        )
                        SettingsRowDivider()
                        SettingsToggleRow(
                            title = "Skip intros",
                            subtitle = "Automatically jump past opening title sequences",
                            checked = settings.autoSkipIntro,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoSkipIntro = v) } }
                        )
                    }

                    SettingsCardSection("Appearance", "Home screen shelves and visibility.") {
                        SettingsToggleRow(
                            title = "Continue watching",
                            subtitle = "Show your in-progress titles rail on Home",
                            checked = settings.showContinueWatching,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showContinueWatching = v) } }
                        )
                    }

                    SettingsCardSection("Privacy", "Control what Grim stores on this device.") {
                        SettingsToggleRow(
                            title = "Watch history",
                            subtitle = "Remember playback progress locally",
                            checked = settings.watchHistory,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(watchHistory = v) } }
                        )
                        SettingsRowDivider()
                        SettingsToggleRow(
                            title = "Recent searches",
                            subtitle = "Keep your recent search chips in the search modal",
                            checked = settings.recentSearches,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(recentSearches = v) } }
                        )
                    }

                    SettingsCardSection("Connections", "Sync your watchlist across devices.") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Simkl", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                                Text(
                                    text = if (settings.simklConnected) "Connected · Syncing My List & progress" else "Sync watchlist & watch history",
                                    fontFamily = ManropeFont,
                                    fontSize = 12.5.sp,
                                    color = if (settings.simklConnected) SevenColors.GoodGreen else Color(0xFF8E8A91)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (settings.simklConnected) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(SevenColors.Paper)
                                            .clickable(onClick = onImportSimkl)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("Import", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = SevenColors.OnPaper)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (settings.simklConnected) Color(0x0FFFFFFF) else SevenColors.Paper)
                                        .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(999.dp))
                                        .clickable {
                                            if (settings.simklConnected) {
                                                onUpdateSettings { it.copy(simklConnected = false) }
                                            } else {
                                                onConnectSimkl()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (settings.simklConnected) "Disconnect" else "Connect",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = if (settings.simklConnected) SevenColors.Paper else SevenColors.OnPaper
                                    )
                                }
                            }
                        }
                    }

                    SettingsCardSection("Backend & Player", "Live API endpoint and ad-free Direct player.") {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("API Origin", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = backendInput,
                                    onValueChange = { backendInput = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = SevenColors.Paper,
                                        unfocusedTextColor = SevenColors.Paper,
                                        focusedBorderColor = SevenColors.Paper,
                                        unfocusedBorderColor = SevenColors.Hairline,
                                        focusedContainerColor = SevenColors.Surface2,
                                        unfocusedContainerColor = SevenColors.Surface2
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SevenColors.Paper)
                                        .clickable {
                                            val clean = backendInput.trim().ifBlank { "https://7movies.mn" }
                                            backendInput = clean
                                            onUpdateSettings { it.copy(backendBaseUrl = clean) }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Text("Save", fontFamily = ManropeFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SevenColors.OnPaper)
                                }
                            }
                        }
                        SettingsRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Grim for Android", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                                Text("Ad-free Direct VidRift + Live API", fontFamily = ManropeFont, fontSize = 12.5.sp, color = Color(0xFF8E8A91))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x26B9F487))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Ad-Free", fontFamily = DmMonoFont, fontSize = 10.5.sp, color = SevenColors.GoodGreen)
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x14FFFFFF))
    )
}

@Composable
private fun SettingsCardSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x06FFFFFF))
            .border(1.dp, Color(0x17FFFFFF), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(title, fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = SevenColors.Paper)
        Text(
            text = subtitle,
            fontFamily = ManropeFont,
            fontSize = 12.5.sp,
            color = Color(0xFF8E8A91),
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
        )
        SettingsRowDivider()
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
            Text(subtitle, fontFamily = ManropeFont, fontSize = 12.5.sp, lineHeight = 18.sp, color = Color(0xFF8E8A91))
        }
        Spacer(Modifier.width(14.dp))
        SevenToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SignInDialog(
    authBusy: Boolean,
    authError: String,
    simklPin: SimklPinState,
    onSignInEmail: (String, String) -> Unit,
    onSignUpEmail: (String, String, String) -> Unit,
    onStartSimklPin: () -> Unit,
    onCancelSimklPin: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var simklPinMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF141416))
                .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(18.dp))
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        simklPinMode -> "Simkl PIN"
                        isSignUp -> "Make it yours."
                        else -> "Welcome back."
                    },
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.05).em,
                    color = Color(0xFFF5F2F6)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x0DFFFFFF))
                        .border(1.dp, Color(0x1AFFFFFF), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFB6B2B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (simklPinMode) {
                Text(
                    text = "Enter this code at simkl.com/pin to link your watchlist with no password.",
                    fontFamily = ManropeFont,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Color(0xFF8D888F)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x0AFFFFFF))
                        .border(1.dp, Color(0x17FFFFFF), RoundedCornerShape(12.dp))
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        simklPin.loading -> CircularProgressIndicator(color = SevenColors.Paper, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                        simklPin.code.isNotBlank() -> Text(
                            text = simklPin.code,
                            fontFamily = DmMonoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 28.sp,
                            letterSpacing = 0.2.em,
                            color = SevenColors.Paper
                        )
                        else -> Text(
                            text = simklPin.error.ifBlank { "Tap Retry to fetch code" },
                            fontFamily = ManropeFont,
                            fontSize = 13.sp,
                            color = SevenColors.BadRed
                        )
                    }
                }
                if (simklPin.code.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.Paper)
                            .clickable { onOpenUrl(simklPin.verificationUrl) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Open simkl.com/pin", fontFamily = ManropeFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = SevenColors.OnPaper)
                    }
                    Text(
                        text = "Waiting for approval...",
                        fontFamily = DmMonoFont,
                        fontSize = 11.sp,
                        color = SevenColors.Muted,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                } else if (!simklPin.loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SevenColors.Paper)
                            .clickable(onClick = onStartSimklPin),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Retry", fontFamily = ManropeFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = SevenColors.OnPaper)
                    }
                }
                Text(
                    text = "Back to email sign in",
                    fontFamily = ManropeFont,
                    fontSize = 12.5.sp,
                    color = SevenColors.Muted,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            onCancelSimklPin()
                            simklPinMode = false
                        }
                )
            } else {
                Text(
                    text = if (isSignUp) "Create an account to keep your watchlist synced everywhere."
                    else "Sign in to keep your watchlist synced across devices.",
                    fontFamily = ManropeFont,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Color(0xFF8D888F)
                )

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SevenColors.Paper,
                    unfocusedTextColor = SevenColors.Paper,
                    focusedBorderColor = SevenColors.Paper,
                    unfocusedBorderColor = Color(0x1FFFFFFF),
                    focusedContainerColor = Color(0x0AFFFFFF),
                    unfocusedContainerColor = Color(0x0AFFFFFF)
                )

                if (isSignUp) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name", color = SevenColors.Muted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", color = SevenColors.Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password", color = SevenColors.Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (authError.isNotBlank()) {
                    Text(
                        text = authError,
                        fontFamily = ManropeFont,
                        fontSize = 12.sp,
                        color = SevenColors.BadRed
                    )
                }

                val valid = !authBusy && email.contains("@") && password.length >= 8 && (!isSignUp || name.trim().length >= 2)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (valid) SevenColors.Paper else Color(0x14FFFFFF))
                        .clickable(enabled = valid) {
                            if (isSignUp) onSignUpEmail(name, email, password)
                            else onSignInEmail(email, password)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (authBusy) {
                        CircularProgressIndicator(color = SevenColors.Paper, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = if (isSignUp) "Create account" else "Continue with email",
                            fontFamily = ManropeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (valid) SevenColors.OnPaper else SevenColors.Ink3
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x0DFFFFFF))
                        .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(999.dp))
                        .clickable {
                            simklPinMode = true
                            onStartSimklPin()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue with Simkl — no password",
                        fontFamily = ManropeFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SevenColors.Paper
                    )
                }

                Text(
                    text = if (isSignUp) "Already have an account? Sign in" else "New to Grim? Create an account",
                    fontFamily = ManropeFont,
                    fontSize = 12.5.sp,
                    color = Color(0xFF9C969F),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { isSignUp = !isSignUp }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToListSheet(
    item: MediaItem,
    inDefaultWatchlist: Boolean,
    customLists: List<CustomList>,
    onToggleDefault: () -> Unit,
    onToggleCustomList: (String) -> Unit,
    onCreateListWithItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SevenColors.SheetBg,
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
            Text("SAVE TO LIST", fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 0.16.em, color = SevenColors.Muted)
            Text(item.title, fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = SevenColors.Paper)

            SaveListCheckboxRow("My List", inDefaultWatchlist, onToggleDefault)
            customLists.forEach { list ->
                SaveListCheckboxRow(
                    name = list.name,
                    checked = item.key in list.itemKeys,
                    onClick = { onToggleCustomList(list.id) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 40) newName = it },
                    placeholder = { Text("New list name...", color = SevenColors.Ink3) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SevenColors.Paper,
                        unfocusedTextColor = SevenColors.Paper,
                        focusedBorderColor = SevenColors.Paper,
                        unfocusedBorderColor = SevenColors.Hairline
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SevenColors.Paper)
                        .clickable(enabled = newName.trim().isNotEmpty()) {
                            onCreateListWithItem(newName)
                            newName = ""
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("Add", fontFamily = ManropeFont, fontWeight = FontWeight.Bold, color = SevenColors.OnPaper)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SaveListCheckboxRow(name: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SevenColors.Surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, fontFamily = ManropeFont, fontSize = 14.sp, color = SevenColors.Paper)
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
            contentDescription = null,
            tint = if (checked) SevenColors.Paper else SevenColors.Muted,
            modifier = Modifier.size(20.dp)
        )
    }
}
