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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.sevenmovies.app.data.*
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.components.SevenToggleSwitch
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay

@Composable
fun SearchOverlayDialog(
    recentSearches: List<String>,
    trendingItems: List<MediaItem>,
    watchlistKeys: Set<String>,
    onSearch: (String) -> Pair<List<MediaItem>, List<PersonDetail>>,
    onSaveRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onWatchlistClick: (MediaItem) -> Unit,
    onPersonClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<Pair<List<MediaItem>, List<PersonDetail>>>(emptyList<MediaItem>() to emptyList()) }

    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            results = emptyList<MediaItem>() to emptyList()
        } else {
            delay(200L)
            results = onSearch(query)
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
            // Search Header (.search-dialog input)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = SevenColors.Muted,
                    modifier = Modifier.size(24.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search movies, shows, people...",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 22.sp,
                            color = SevenColors.Ink3
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp,
                            color = SevenColors.Paper
                        ),
                        cursorBrush = SolidColor(SevenColors.Paper),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = SevenColors.Muted,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { query = "" }
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SevenColors.Surface2)
                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "esc",
                        fontFamily = DmMonoFont,
                        fontSize = 11.sp,
                        color = SevenColors.Ink2
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SevenColors.Hairline)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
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
                                        fontSize = 11.sp,
                                        letterSpacing = 1.6.sp,
                                        color = SevenColors.Muted
                                    )
                                    Text(
                                        text = "Clear all",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.sp,
                                        color = SevenColors.Muted,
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
                                                .background(SevenColors.Surface2)
                                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                                .clickable { query = term }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(term, fontFamily = ManropeFont, fontSize = 12.5.sp, color = SevenColors.Paper)
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove",
                                                tint = SevenColors.Muted,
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
                            fontSize = 11.sp,
                            letterSpacing = 1.6.sp,
                            color = SevenColors.Muted,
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
                } else {
                    val (matchedTitles, matchedPeople) = results
                    if (matchedPeople.isNotEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "PEOPLE",
                                    fontFamily = DmMonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.6.sp,
                                    color = SevenColors.Muted
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(matchedPeople, key = { "sp_${it.id}" }) { person ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(SevenColors.Surface2)
                                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                                .clickable {
                                                    onSaveRecent(query)
                                                    onDismiss()
                                                    onPersonClick(person.id)
                                                }
                                                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(SevenColors.PosterFallback),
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
                                                    Text(person.name.take(1), color = SevenColors.Paper, fontSize = 13.sp)
                                                }
                                            }
                                            Column {
                                                Text(person.name, fontFamily = SpaceGroteskFont, fontSize = 13.sp, color = SevenColors.Paper)
                                                Text(person.department, fontFamily = DmMonoFont, fontSize = 10.sp, color = SevenColors.Muted)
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
        dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (session != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(SevenColors.Paper)
                        .clickable {
                            onDismiss()
                            onSignInClick()
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sign in to sync watchlist",
                        fontFamily = ManropeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = SevenColors.OnPaper
                    )
                }
            }

            SheetMenuRow(Icons.Outlined.Settings, "Settings", "Playback, appearance, privacy") {
                onDismiss()
                onSettingsClick()
            }
            SheetMenuRow(Icons.Outlined.Forum, "Discord", "Join the Grim community") {
                onDismiss()
                onCommunityClick("Discord")
            }
            SheetMenuRow(Icons.Outlined.Send, "Telegram", "Announcements & mirrors") {
                onDismiss()
                onCommunityClick("Telegram")
            }

            if (session != null) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SevenColors.Hairline))
                SheetMenuRow(Icons.Outlined.Logout, "Sign out", null, tint = SevenColors.BadRed) {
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
    tint: Color = SevenColors.Paper,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SevenColors.Surface2)
            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = tint)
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
    onDismiss: () -> Unit
) {
    var qualityExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenColors.Bg)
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
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    color = SevenColors.Paper
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SevenColors.Surface2)
                        .border(1.dp, SevenColors.Hairline, CircleShape)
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
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                SettingsSection("PLAYBACK") {
                    SettingsToggleRow(
                        title = "Autoplay next episode",
                        subtitle = "Automatically advance to the next episode when credits roll",
                        checked = settings.autoNextEpisode,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoNextEpisode = v) } }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quality", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                            Text("Preferred streaming resolution", fontFamily = ManropeFont, fontSize = 12.sp, color = SevenColors.Muted)
                        }
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SevenColors.Surface2)
                                    .border(1.dp, SevenColors.Hairline, RoundedCornerShape(10.dp))
                                    .clickable { qualityExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(settings.quality, fontFamily = DmMonoFont, fontSize = 12.sp, color = SevenColors.Paper)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SevenColors.Muted, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(
                                expanded = qualityExpanded,
                                onDismissRequest = { qualityExpanded = false },
                                containerColor = SevenColors.PopoverBg
                            ) {
                                listOf("Auto", "1080p", "720p", "480p", "360p").forEach { q ->
                                    DropdownMenuItem(
                                        text = { Text(q, fontFamily = DmMonoFont, color = SevenColors.Paper) },
                                        onClick = {
                                            onUpdateSettings { it.copy(quality = q) }
                                            qualityExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    SettingsToggleRow(
                        title = "Title page trailer",
                        subtitle = "Autoplay muted official trailer on detail screens",
                        checked = settings.heroTrailer,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(heroTrailer = v) } }
                    )
                    SettingsToggleRow(
                        title = "Skip intros",
                        subtitle = "Automatically jump past opening title sequences",
                        checked = settings.autoSkipIntro,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoSkipIntro = v) } }
                    )
                }

                SettingsSection("APPEARANCE") {
                    SettingsToggleRow(
                        title = "Continue watching",
                        subtitle = "Show your in-progress titles rail on Home",
                        checked = settings.showContinueWatching,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showContinueWatching = v) } }
                    )
                }

                SettingsSection("PRIVACY") {
                    SettingsToggleRow(
                        title = "Watch history",
                        subtitle = "Remember playback progress locally",
                        checked = settings.watchHistory,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(watchHistory = v) } }
                    )
                    SettingsToggleRow(
                        title = "Recent searches",
                        subtitle = "Keep your recent search chips in the search modal",
                        checked = settings.recentSearches,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(recentSearches = v) } }
                    )
                }

                SettingsSection("CONNECTIONS") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Simkl", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                            Text(
                                text = if (settings.simklConnected) "Connected · Syncing My List & progress" else "Sync watchlist & watch history",
                                fontFamily = ManropeFont,
                                fontSize = 12.sp,
                                color = if (settings.simklConnected) SevenColors.GoodGreen else SevenColors.Muted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (settings.simklConnected) SevenColors.Surface2 else SevenColors.Paper)
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                .clickable {
                                    if (settings.simklConnected) {
                                        onUpdateSettings { it.copy(simklConnected = false) }
                                    } else {
                                        onConnectSimkl()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (settings.simklConnected) "Disconnect" else "Connect",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (settings.simklConnected) SevenColors.Paper else SevenColors.OnPaper
                            )
                        }
                    }
                }

                SettingsSection("APP & DEVELOPERS") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Grim for Android", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                            Text("Native Kotlin + Jetpack Compose", fontFamily = ManropeFont, fontSize = 12.sp, color = SevenColors.Muted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x26B9F487))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Installed", fontFamily = DmMonoFont, fontSize = 10.5.sp, color = SevenColors.GoodGreen)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VidRift embed", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
                            Text("Movies and TV in one iframe. Free, no API key.", fontFamily = ManropeFont, fontSize = 12.sp, color = SevenColors.Muted)
                        }
                        Text("vidrift.net", fontFamily = DmMonoFont, fontSize = 11.sp, color = SevenColors.Ink2)
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, color = SevenColors.Muted)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SevenColors.Surface1)
                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.Paper)
            Text(subtitle, fontFamily = ManropeFont, fontSize = 12.sp, color = SevenColors.Muted)
        }
        Spacer(Modifier.width(12.dp))
        SevenToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SignInDialog(
    onSignInEmail: (String, String) -> Unit,
    onSignInSimkl: () -> Unit,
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
                .clip(RoundedCornerShape(20.dp))
                .background(SevenColors.DialogBg)
                .border(1.dp, SevenColors.HairlineStrong, RoundedCornerShape(20.dp))
                .padding(22.dp),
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
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    color = SevenColors.Paper
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = SevenColors.Muted,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            if (simklPinMode) {
                Text(
                    text = "Enter this code at simkl.com/pin to link your watchlist with no password.",
                    fontFamily = ManropeFont,
                    fontSize = 13.sp,
                    color = SevenColors.Ink2
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SevenColors.Surface2)
                        .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "7M9K - Q4X2",
                        fontFamily = DmMonoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 26.sp,
                        letterSpacing = 3.sp,
                        color = SevenColors.Paper
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(SevenColors.Paper)
                        .clickable(onClick = onSignInSimkl)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Approve & continue", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SevenColors.OnPaper)
                }
                Text(
                    text = "Back to email sign in",
                    fontFamily = ManropeFont,
                    fontSize = 12.5.sp,
                    color = SevenColors.Muted,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { simklPinMode = false }
                )
            } else {
                Text(
                    text = if (isSignUp) "Create an account to keep your watchlist synced everywhere."
                    else "Sign in to keep your watchlist synced across devices.",
                    fontFamily = ManropeFont,
                    fontSize = 13.sp,
                    color = SevenColors.Ink2
                )

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SevenColors.Paper,
                    unfocusedTextColor = SevenColors.Paper,
                    focusedBorderColor = SevenColors.Paper,
                    unfocusedBorderColor = SevenColors.HairlineStrong,
                    focusedContainerColor = SevenColors.Surface2,
                    unfocusedContainerColor = SevenColors.Surface2
                )

                if (isSignUp) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name", color = SevenColors.Muted) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", color = SevenColors.Muted) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password", color = SevenColors.Muted) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                val valid = email.contains("@") && password.length >= 6 && (!isSignUp || name.trim().length >= 2)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (valid) SevenColors.Paper else SevenColors.Surface2)
                        .clickable(enabled = valid) { onSignInEmail(name, email) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isSignUp) "Create account" else "Continue with email",
                        fontFamily = ManropeFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (valid) SevenColors.OnPaper else SevenColors.Ink3
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(SevenColors.SecondaryBtnBg)
                        .border(1.dp, SevenColors.SecondaryBtnBorder, RoundedCornerShape(999.dp))
                        .clickable { simklPinMode = true }
                        .padding(vertical = 12.dp),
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
                    color = SevenColors.Ink2,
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
        dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("SAVE TO LIST", fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, color = SevenColors.Muted)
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
                    Text("Add", fontFamily = ManropeFont, fontWeight = FontWeight.SemiBold, color = SevenColors.OnPaper)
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
