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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.data.CustomList
import com.sevenmovies.app.data.MediaItem
import com.sevenmovies.app.ui.components.MediaPosterCard
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.PageGlowWash
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont

@Composable
fun MyListScreen(
    allItems: List<MediaItem>,
    savedItemsMap: Map<String, MediaItem>,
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
    val displayedItems = remember(allItems, savedItemsMap, activeKeys) {
        val byKey = LinkedHashMap<String, MediaItem>()
        savedItemsMap.forEach { (k, v) -> byKey[k] = v }
        allItems.forEach { byKey.putIfAbsent(it.key, it) }
        activeKeys.mapNotNull { byKey[it] }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SevenColors.Bg)
    ) {
        PageGlowWash(
            primaryColor = Color(0xFF3A2A48),
            secondaryColor = Color(0xFF283A4E),
            height = 300.dp
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 84.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Underline-style editorial list switcher matching .list-switcher / .list-tab
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        EditorialListTab(
                            label = "My List",
                            count = watchlistKeys.size,
                            selected = selectedListId == "default",
                            onClick = {
                                confirmDelete = false
                                onSelectList("default")
                            }
                        )
                        customLists.forEach { list ->
                            EditorialListTab(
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
                                .padding(bottom = 10.dp)
                                .clickable {
                                    newListName = ""
                                    showCreateDialog = true
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = SevenColors.Ink3,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New list",
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = SevenColors.Ink3
                            )
                        }
                    }

                    // Custom List Toolbar (.list-toolbar)
                    if (activeCustomList != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x08FFFFFF))
                                .border(1.dp, SevenColors.Hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.clickable { onToggleShareList(activeCustomList.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = null,
                                        tint = if (activeCustomList.isShared) SevenColors.GoodGreen else SevenColors.Ink2,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (activeCustomList.isShared) "Shared" else "Share",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = if (activeCustomList.isShared) SevenColors.GoodGreen else SevenColors.Ink2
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
                                        tint = SevenColors.Ink2,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Rename",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.Ink2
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
                                        tint = Color(0xFFFF9B8F),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFFFF9B8F)
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Delete list",
                                        fontFamily = ManropeFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.BadRed,
                                        modifier = Modifier.clickable {
                                            confirmDelete = false
                                            onDeleteList(activeCustomList.id)
                                        }
                                    )
                                    Text(
                                        text = "Keep it",
                                        fontFamily = ManropeFont,
                                        fontSize = 12.5.sp,
                                        color = SevenColors.Ink2,
                                        modifier = Modifier.clickable { confirmDelete = false }
                                    )
                                }
                            }
                        }

                        if (activeCustomList.isShared) {
                            Text(
                                text = "Public link active · grim.app/list/${activeCustomList.id}",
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
                            fontSize = 22.sp,
                            letterSpacing = (-0.04).em,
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
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SevenColors.Paper)
                                .clickable(onClick = onExploreClick)
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Browse Discover",
                                fontFamily = ManropeFont,
                                fontWeight = FontWeight.Bold,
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
            shape = RoundedCornerShape(18.dp),
            title = {
                Text("New list", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Medium, color = SevenColors.Paper)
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
            shape = RoundedCornerShape(18.dp),
            title = {
                Text("Rename list", fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Medium, color = SevenColors.Paper)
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
private fun EditorialListTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp,
                letterSpacing = (-0.045).em,
                color = if (selected) SevenColors.Paper else SevenColors.Ink3
            )
            Text(
                text = count.toString(),
                fontFamily = DmMonoFont,
                fontSize = 11.sp,
                color = SevenColors.Ink3,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) SevenColors.Accent else Color.Transparent)
        )
    }
}
