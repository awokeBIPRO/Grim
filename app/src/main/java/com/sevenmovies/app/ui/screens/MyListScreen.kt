package com.sevenmovies.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.data.CustomList
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont

@Composable
fun MyListScreen(
    allItems: List<MediaItem>,
    watchlistKeys: Set<String>,
    customLists: List<CustomList>,
    selectedListId: String,
    onSelectList: (String) -> Unit,
    onCreateList: (String) -> Unit,
    onRenameList: (String, String) -> Unit,
    onToggleShareList: (String) -> Unit,
    onDeleteList: (String) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onRemoveFromCurrentList: (MediaItem) -> Unit,
    onExploreClick: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    val activeCustomList = customLists.firstOrNull { it.id == selectedListId }
    val activeKeys = activeCustomList?.itemKeys ?: watchlistKeys
    val displayedItems = remember(allItems, activeKeys) {
        allItems.filter { it.key in activeKeys }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x2E3A2A48), Color.Transparent)
                    )
                )
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 76.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = activeCustomList?.name ?: "My List",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 28.sp,
                        letterSpacing = (-1.0).sp,
                        color = SevenColors.Paper
                    )

                    // List Switcher (.list-switcher)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ListSwitcherTab(
                            label = "My List",
                            count = watchlistKeys.size,
                            selected = selectedListId == "default",
                            onClick = {
                                confirmDelete = false
                                onSelectList("default")
                            }
                        )
                        customLists.forEach { list ->
                            ListSwitcherTab(
                                label = list.name,
                                count = list.itemKeys.size,
                                selected = selectedListId == list.id,
                                onClick = {
                                    confirmDelete = false
                                    onSelectList(list.id)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SevenColors.SecondaryBtnBg)
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(999.dp))
                                .clickable {
                                    newListName = ""
                                    showCreateDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = SevenColors.Paper,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "New list",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = SevenColors.Paper
                            )
                        }
                    }

                    // Custom List Toolbar (.list-toolbar)
                    if (activeCustomList != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SevenColors.Surface2)
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.clickable { onToggleShareList(activeCustomList.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = null,
                                        tint = if (activeCustomList.isShared) SevenColors.GoodGreen else SevenColors.Paper,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (activeCustomList.isShared) "Shared" else "Share",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.5.sp,
                                        color = if (activeCustomList.isShared) SevenColors.GoodGreen else SevenColors.Paper
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.clickable {
                                        renameText = activeCustomList.name
                                        showRenameDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = SevenColors.Paper,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Rename",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.Paper
                                    )
                                }
                            }

                            if (!confirmDelete) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { confirmDelete = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = SevenColors.BadRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.BadRed
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Delete list",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = SevenColors.BadRed,
                                        modifier = Modifier.clickable {
                                            confirmDelete = false
                                            onDeleteList(activeCustomList.id)
                                        }
                                    )
                                    Text(
                                        text = "Keep it",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.sp,
                                        color = SevenColors.Ink2,
                                        modifier = Modifier.clickable { confirmDelete = false }
                                    )
                                }
                            }
                        }

                        if (activeCustomList.isShared) {
                            Text(
                                text = "Public link active: grim.app/list/${activeCustomList.id}",
                                fontFamily = DmMonoFont,
                                fontSize = 11.sp,
                                color = SevenColors.GoodGreen
                            )
                        }
                    }
                }
            }

            if (displayedItems.isEmpty()) {
                item(span = { GridItemSpan(3) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = SevenColors.Ink3,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Nothing saved here yet.",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = SevenColors.Paper
                        )
                        Text(
                            text = "Save a movie or show and it will appear here.",
                            fontFamily = ManropeFont,
                            fontSize = 13.5.sp,
                            color = SevenColors.Muted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SevenColors.Paper)
                                .clickable(onClick = onExploreClick)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Browse Discover",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = SevenColors.OnPaper
                            )
                        }
                    }
                }
            } else {
                items(displayedItems, key = { "mylist_${selectedListId}_${it.key}" }) { item ->
                    MediaPosterCard(
                        item = item,
                        isSaved = true,
                        onClick = { onItemClick(item) },
                        onWatchlistClick = { onRemoveFromCurrentList(item) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = SevenColors.DialogBg,
            title = {
                Text("New list", fontFamily = SpaceGroteskFont, color = SevenColors.Paper)
            },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { if (it.length <= 40) newListName = it },
                    placeholder = { Text("Weekend sci-fi, comfort shows...", color = SevenColors.Ink3) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SevenColors.Paper,
                        unfocusedTextColor = SevenColors.Paper,
                        focusedBorderColor = SevenColors.Paper,
                        unfocusedBorderColor = SevenColors.HairlineStrong
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateList(newListName)
                        showCreateDialog = false
                    },
                    enabled = newListName.trim().isNotEmpty()
                ) {
                    Text("Create", color = SevenColors.Paper)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = SevenColors.Muted)
                }
            }
        )
    }

    if (showRenameDialog && activeCustomList != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SevenColors.DialogBg,
            title = {
                Text("Rename list", fontFamily = SpaceGroteskFont, color = SevenColors.Paper)
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { if (it.length <= 40) renameText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SevenColors.Paper,
                        unfocusedTextColor = SevenColors.Paper,
                        focusedBorderColor = SevenColors.Paper,
                        unfocusedBorderColor = SevenColors.HairlineStrong
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameList(activeCustomList.id, renameText)
                        showRenameDialog = false
                    },
                    enabled = renameText.trim().isNotEmpty()
                ) {
                    Text("Save", color = SevenColors.Paper)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = SevenColors.Muted)
                }
            }
        )
    }
}

@Composable
private fun ListSwitcherTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) SevenColors.Paper else SevenColors.Surface2)
            .border(
                1.dp,
                if (selected) SevenColors.Paper else SevenColors.Hairline,
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontFamily = ManropeFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = if (selected) SevenColors.OnPaper else SevenColors.Paper
        )
        Text(
            text = count.toString(),
            fontFamily = DmMonoFont,
            fontSize = 11.sp,
            color = if (selected) SevenColors.OnPaper.copy(alpha = 0.7f) else SevenColors.Muted
        )
    }
}
