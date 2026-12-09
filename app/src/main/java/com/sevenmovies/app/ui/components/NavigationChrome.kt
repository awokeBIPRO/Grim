package com.sevenmovies.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.viewmodel.MainTab

@Composable
fun MobileTopOverlayBar(
    onBrandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Grim",
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            letterSpacing = (-1.2).sp,
            color = Color.White,
            modifier = Modifier.clickable(onClick = onBrandClick)
        )
    }
}

@Composable
fun FloatingBottomNavPill(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(RoundedCornerShape(999.dp))
                .background(SevenColors.NavPillBg)
                .border(1.dp, SevenColors.PillBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val tabs = listOf(
                Triple(MainTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
                Triple(MainTab.MOVIES, Icons.Rounded.Movie, Icons.Outlined.Movie),
                Triple(MainTab.TV, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
                Triple(MainTab.DISCOVER, Icons.Rounded.Explore, Icons.Outlined.Explore),
                Triple(MainTab.MY_LIST, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
            )

            tabs.forEach { (tab, filledIcon, outlinedIcon) ->
                val isSelected = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) SevenColors.Paper else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tabBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) SevenColors.OnPaper else SevenColors.Paper.copy(alpha = 0.78f),
                    animationSpec = tween(220),
                    label = "tabTint"
                )
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // .nav-divider
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(20.dp)
                    .background(Color(0x33FFFFFF))
            )

            // Search icon button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = SevenColors.Paper.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Settings / Profile icon button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = SevenColors.Paper.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SubPageTopBar(
    onBack: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(SevenColors.SecondaryBtnBg)
                    .border(1.dp, SevenColors.SecondaryBtnBorder, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = SevenColors.Paper,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (title != null) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = SevenColors.Paper,
                        maxLines = 1
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            color = SevenColors.Muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun SevenFooter(
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 36.dp, bottom = 110.dp, start = 20.dp, end = 20.dp)
            .border(width = 0.dp, color = Color.Transparent),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SevenColors.Hairline)
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 42.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SevenColors.Paper),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "G",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = SevenColors.OnPaper
                )
            }
            Text(
                text = "GRIM",
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                letterSpacing = 3.6.sp,
                color = SevenColors.Paper
            )
        }
        Text(
            text = "Grim does not host any media files on its own servers. All content is provided by non-affiliated third parties.",
            fontFamily = ManropeFont,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = SevenColors.FooterText
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Official domains", "Terms", "Privacy", "DMCA").forEach { label ->
                Text(
                    text = label,
                    fontFamily = ManropeFont,
                    fontSize = 12.sp,
                    color = SevenColors.Ink3,
                    modifier = Modifier.clickable { onLinkClick(label) }
                )
            }
        }
    }
}

@Composable
fun SevenToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = SevenColors.OnPaper,
            checkedTrackColor = SevenColors.Paper,
            uncheckedThumbColor = SevenColors.Paper,
            uncheckedTrackColor = SevenColors.Surface2,
            uncheckedBorderColor = SevenColors.HairlineStrong
        )
    )
}
