package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Settings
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
import com.sevenmovies.app.data.EpisodeInfo
import com.sevenmovies.app.data.MediaDetail
import com.sevenmovies.app.ui.components.SubPageTopBar
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import kotlinx.coroutines.delay
import java.util.Locale

private val directServers = listOf("Earth", "Direct", "Orion", "Atlas")
private val embedServers = listOf("VidQueen", "Cinezo", "Vidy", "Atlantic", "VidBolt", "Vidly")
private val qualities = listOf("Auto", "4K", "1080p", "720p", "480p")
private val speeds = listOf("0.5×", "0.75×", "1×", "1.25×", "1.5×", "2×")
private val subtitleTracks = listOf("Off", "English", "English (CC)", "Spanish", "French", "Korean", "Japanese")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchPlayerScreen(
    detail: MediaDetail,
    season: Int?,
    episode: Int?,
    initialProgress: Float,
    onBack: () -> Unit,
    onSelectEpisode: (Int, Int) -> Unit,
    onProgressChange: (Float) -> Unit
) {
    val isTv = detail.mediaType == "tv"
    val currentSeason = season ?: 1
    val currentEpisodeNum = episode ?: 1

    val seasonEpisodes = remember(detail, currentSeason) {
        detail.episodes.filter { it.seasonNumber == currentSeason }.ifEmpty {
            (1..8).map { ep ->
                EpisodeInfo(
                    id = detail.id * 100 + ep,
                    seasonNumber = currentSeason,
                    episodeNumber = ep,
                    name = "Episode $ep",
                    overview = detail.overview,
                    runtime = if (detail.runtime > 0) detail.runtime else 44,
                    still = detail.backdrop
                )
            }
        }
    }
    val currentEp = seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum } ?: seasonEpisodes.firstOrNull()
    val nextEp = seasonEpisodes.firstOrNull { it.episodeNumber == currentEpisodeNum + 1 }

    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember(detail.id, currentSeason, currentEpisodeNum) {
        mutableFloatStateOf(initialProgress.coerceIn(0.05f, 0.95f))
    }
    var mode by remember { mutableStateOf("Direct") }
    var selectedServer by remember { mutableStateOf("Earth") }
    var selectedQuality by remember { mutableStateOf("Auto") }
    var selectedSpeed by remember { mutableStateOf("1×") }
    var selectedSubtitle by remember { mutableStateOf("English") }
    var subtitleSyncSec by remember { mutableFloatStateOf(0f) }
    var volumeBoost by remember { mutableStateOf("1×") }
    var aspectMode by remember { mutableStateOf("Contain") }

    var activeSheet by remember { mutableStateOf<String?>(null) } // "servers", "settings", "subtitles"

    // Simulate smooth playback progress while playing
    LaunchedEffect(isPlaying, detail.id, currentSeason, currentEpisodeNum) {
        while (isPlaying && progress < 1f) {
            delay(1000L)
            progress = (progress + 0.002f).coerceAtMost(1f)
            onProgressChange(progress)
        }
    }

    val totalSeconds = (if (isTv) (currentEp?.runtime ?: 45) else (if (detail.runtime > 0) detail.runtime else 124)) * 60
    val currentSec = (totalSeconds * progress).toInt()
    fun fmtTime(sec: Int): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    val headerSubtitle = if (isTv && currentEp != null) {
        "S$currentSeason · E${currentEp.episodeNumber} — ${currentEp.name}"
    } else {
        detail.year
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        SubPageTopBar(
            onBack = onBack,
            title = detail.title,
            subtitle = headerSubtitle
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            // Video Stage (.wp-stage)
            item(key = "player_stage") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                ) {
                    AsyncImage(
                        model = currentEp?.still?.ifBlank { detail.backdrop } ?: detail.backdrop.ifBlank { detail.poster },
                        contentDescription = detail.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x99000000),
                                    0.45f to Color(0x40000000),
                                    1.0f to Color(0xCC000000)
                                )
                            )
                    )

                    // Top overlay: Servers & Mode pill
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xB30B0B0D))
                            .border(1.dp, SevenColors.HairlineStrong, RoundedCornerShape(999.dp))
                            .clickable { activeSheet = "servers" }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = SevenColors.GoodGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$mode · $selectedServer",
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            color = SevenColors.Paper
                        )
                    }

                    // Top-right badge: quality + speed
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xB30B0B0D))
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$selectedQuality · $selectedSpeed",
                                fontFamily = DmMonoFont,
                                fontSize = 10.sp,
                                color = SevenColors.Ink2
                            )
                        }
                    }

                    // Center transport controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0x88000000))
                                .clickable {
                                    progress = (progress - 0.05f).coerceAtLeast(0f)
                                    onProgressChange(progress)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Back 10s",
                                tint = SevenColors.Paper,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SevenColors.Paper)
                                .clickable { isPlaying = !isPlaying },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = SevenColors.OnPaper,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0x88000000))
                                .clickable {
                                    progress = (progress + 0.05f).coerceAtMost(1f)
                                    onProgressChange(progress)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Forward 10s",
                                tint = SevenColors.Paper,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Bottom scrubber + time + controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Slider(
                            value = progress,
                            onValueChange = {
                                progress = it
                                onProgressChange(it)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = SevenColors.Paper,
                                activeTrackColor = SevenColors.Paper,
                                inactiveTrackColor = Color(0x4DFFFFFF)
                            ),
                            modifier = Modifier.height(22.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${fmtTime(currentSec)} / ${fmtTime(totalSeconds)}",
                                fontFamily = DmMonoFont,
                                fontSize = 11.sp,
                                color = SevenColors.Paper
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.ClosedCaption,
                                    contentDescription = "Subtitles",
                                    tint = if (selectedSubtitle != "Off") SevenColors.Paper else SevenColors.Muted,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { activeSheet = "subtitles" }
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Dns,
                                    contentDescription = "Servers",
                                    tint = SevenColors.Paper,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { activeSheet = "servers" }
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Player settings",
                                    tint = SevenColors.Paper,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { activeSheet = "settings" }
                                )
                            }
                        }
                    }
                }
            }

            // Quick Server & Player Control Bar
            item(key = "player_quick_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerChip("Mode: $mode") { activeSheet = "servers" }
                    PlayerChip("Server: $selectedServer") { activeSheet = "servers" }
                    PlayerChip("Quality: $selectedQuality") { activeSheet = "settings" }
                    PlayerChip("Subtitles: $selectedSubtitle") { activeSheet = "subtitles" }
                    PlayerChip("Boost: $volumeBoost") { activeSheet = "settings" }
                }
            }

            // Next Episode Card (.wp-next) for TV
            if (isTv && nextEp != null) {
                item(key = "wp_next") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SevenColors.Surface2)
                            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "UP NEXT · S$currentSeason E${nextEp.episodeNumber}",
                            fontFamily = DmMonoFont,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.4.sp,
                            color = SevenColors.Muted
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = nextEp.still.ifBlank { detail.backdrop },
                                contentDescription = nextEp.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(108.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nextEp.name,
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = SevenColors.Paper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = nextEp.overview,
                                    fontFamily = ManropeFont,
                                    fontSize = 12.sp,
                                    color = SevenColors.Muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SevenColors.Paper)
                                .clickable { onSelectEpisode(currentSeason, nextEp.episodeNumber) }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = SevenColors.OnPaper,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Play next episode",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = SevenColors.OnPaper
                            )
                        }
                    }
                }
            }

            // Full Episode list below player for TV
            if (isTv) {
                item(key = "wp_episodes_title") {
                    Text(
                        text = "Season $currentSeason Episodes",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        color = SevenColors.Paper,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
                    )
                }
                items(seasonEpisodes, key = { "wp_ep_${it.episodeNumber}" }) { ep ->
                    val playingThis = ep.episodeNumber == currentEpisodeNum
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (playingThis) Color(0x1FF3F0EA) else SevenColors.Surface1)
                            .border(
                                1.dp,
                                if (playingThis) SevenColors.HairlineStrong else SevenColors.Hairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectEpisode(currentSeason, ep.episodeNumber) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", ep.episodeNumber),
                            fontFamily = DmMonoFont,
                            fontSize = 13.sp,
                            color = if (playingThis) SevenColors.Paper else SevenColors.Muted
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ep.name,
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = SevenColors.Paper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ep.runtime} min" + if (playingThis) " · Now playing" else "",
                                fontFamily = DmMonoFont,
                                fontSize = 11.sp,
                                color = if (playingThis) SevenColors.GoodGreen else SevenColors.Muted
                            )
                        }
                        Icon(
                            imageVector = if (playingThis) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = SevenColors.Paper,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Native Player Bottom Sheets (Servers / Settings / Subtitles)
    if (activeSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = SevenColors.SheetBg,
            dragHandle = { BottomSheetDefaults.DragHandle(color = SevenColors.HairlineStrong) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeSheet) {
                    "servers" -> {
                        Text("SERVERS & MODE", fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, color = SevenColors.Muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Direct", "Embed").forEach { m ->
                                SelectableChip(
                                    label = if (m == "Direct") "Direct" else "Embed (Fallback)",
                                    selected = mode == m,
                                    onClick = {
                                        mode = m
                                        selectedServer = if (m == "Direct") directServers.first() else embedServers.first()
                                    }
                                )
                            }
                        }
                        val servers = if (mode == "Direct") directServers else embedServers
                        servers.forEach { srv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedServer == srv) SevenColors.Paper else SevenColors.Surface2)
                                    .clickable {
                                        selectedServer = srv
                                        activeSheet = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = srv,
                                    fontFamily = ManropeFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = if (selectedServer == srv) SevenColors.OnPaper else SevenColors.Paper
                                )
                                if (selectedServer == srv) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = SevenColors.OnPaper, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    "settings" -> {
                        Text("PLAYBACK SETTINGS", fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, color = SevenColors.Muted)
                        Text("Quality", fontFamily = SpaceGroteskFont, fontSize = 14.sp, color = SevenColors.Paper)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            qualities.forEach { q -> SelectableChip(q, selectedQuality == q) { selectedQuality = q } }
                        }
                        Text("Playback speed", fontFamily = SpaceGroteskFont, fontSize = 14.sp, color = SevenColors.Paper)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            speeds.forEach { s -> SelectableChip(s, selectedSpeed == s) { selectedSpeed = s } }
                        }
                        Text("Volume boost", fontFamily = SpaceGroteskFont, fontSize = 14.sp, color = SevenColors.Paper)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1×", "2×", "3×").forEach { b -> SelectableChip(b, volumeBoost == b) { volumeBoost = b } }
                        }
                        Text("Aspect size", fontFamily = SpaceGroteskFont, fontSize = 14.sp, color = SevenColors.Paper)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Contain", "Cover", "Fill").forEach { a -> SelectableChip(a, aspectMode == a) { aspectMode = a } }
                        }
                    }

                    "subtitles" -> {
                        Text("SUBTITLES & SYNC", fontFamily = DmMonoFont, fontSize = 11.sp, letterSpacing = 1.6.sp, color = SevenColors.Muted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            subtitleTracks.forEach { tr -> SelectableChip(tr, selectedSubtitle == tr) { selectedSubtitle = tr } }
                        }
                        Text(
                            text = String.format(Locale.US, "Sync offset: %+.2fs", subtitleSyncSec),
                            fontFamily = DmMonoFont,
                            fontSize = 12.sp,
                            color = SevenColors.Paper
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableChip("‹ Heard audio (-0.25s)", false) { subtitleSyncSec = (subtitleSyncSec - 0.25f).coerceIn(-30f, 30f) }
                            SelectableChip("Reset", false) { subtitleSyncSec = 0f }
                            SelectableChip("Saw caption (+0.25s) ›", false) { subtitleSyncSec = (subtitleSyncSec + 0.25f).coerceIn(-30f, 30f) }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PlayerChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SevenColors.Surface2)
            .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = DmMonoFont,
            fontSize = 11.sp,
            color = SevenColors.Paper
        )
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) SevenColors.Paper else SevenColors.Surface2)
            .border(1.dp, if (selected) SevenColors.Paper else SevenColors.Hairline, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = ManropeFont,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (selected) SevenColors.OnPaper else SevenColors.Paper
        )
    }
}
