package com.sevenmovies.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.ui.theme.DmMonoFont
import com.sevenmovies.app.ui.theme.ManropeFont
import com.sevenmovies.app.ui.theme.SevenColors
import com.sevenmovies.app.ui.theme.SevenEase
import com.sevenmovies.app.ui.theme.SevenMotion
import com.sevenmovies.app.ui.theme.SpaceGroteskFont
import com.sevenmovies.app.viewmodel.MainTab

/**
 * Top-left Grim wordmark matching .mobile-brand:
 * font: 700 20px/1 Space Grotesk; letter-spacing: -0.07em;
 * text-shadow: 0 1px 2px rgba(0,0,0,.55), 0 2px 14px rgba(0,0,0,.75)
 */
@Composable
fun MobileTopOverlayBar(
    onBrandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Grim",
            style = TextStyle(
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.07).em,
                color = Color.White,
                shadow = Shadow(
                    color = Color(0xBF000000),
                    offset = Offset(0f, 2f),
                    blurRadius = 14f
                )
            ),
            modifier = Modifier.clickable(onClick = onBrandClick)
        )
    }
}

/**
 * Floating bottom pill matching .nav-pill on mobile:
 * - 48dp height, dark glass fill rgba(8,17,24,0.95), subtle top highlight border rgba(255,255,255,0.22)
 * - Actual sliding pill indicator (38dp tall) behind the 5 tab icons using SevenEase (280ms)
 * - Exact 1dp x 20dp divider + Search & Settings buttons
 */
@Composable
fun FloatingBottomNavPill(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple(MainTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
        Triple(MainTab.MOVIES, Icons.Rounded.Movie, Icons.Outlined.Movie),
        Triple(MainTab.TV, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
        Triple(MainTab.DISCOVER, Icons.Rounded.Explore, Icons.Outlined.Explore),
        Triple(MainTab.MY_LIST, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
    )
    val selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val tabWidth = 44.dp
    val tabGap = 2.dp
    val indicatorOffset by animateDpAsState(
        targetValue = (tabWidth + tabGap) * selectedIndex,
        animationSpec = tween(durationMillis = SevenMotion.IndicatorMs, easing = SevenEase),
        label = "navPillIndicator"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(RoundedCornerShape(999.dp))
                .background(SevenColors.NavPillBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x38FFFFFF), // rgba(255,255,255,0.22) top highlight
                            Color(0x1CFFFFFF)  // subtle lower edge
                        )
                    ),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sliding indicator + 5 tab icons
            Box(
                modifier = Modifier.height(38.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // Sliding paper pill behind active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .size(width = tabWidth, height = 38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SevenColors.Paper)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(tabGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { (tab, filledIcon, outlinedIcon) ->
                        val isSelected = tab == selectedTab
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) SevenColors.OnPaper else Color(0xCCA7A4AA),
                            animationSpec = tween(SevenMotion.FastMs, easing = SevenEase),
                            label = "tabTint_${tab.name}"
                        )
                        Box(
                            modifier = Modifier
                                .size(width = tabWidth, height = 38.dp)
                                .clip(RoundedCornerShape(999.dp))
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
                }
            }

            // .nav-divider (1dp x 20dp)
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .width(1.dp)
                    .height(20.dp)
                    .background(Color(0x33FFFFFF))
            )

            // Search icon button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = SevenColors.Paper.copy(alpha = 0.86f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Settings / Profile icon button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = SevenColors.Paper.copy(alpha = 0.86f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Floating sub-page top bar matching .sn:
 * top gradient scrim + 42dp circular back button (--glass + hairline border)
 */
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xD108080A), Color.Transparent)
                )
            )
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
                    .background(SevenColors.Glass)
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
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.02).em,
                        color = SevenColors.Paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontFamily = DmMonoFont,
                            fontSize = 11.sp,
                            color = SevenColors.Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Editorial footer matching website footer styling
 */
@Composable
fun SevenFooter(
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 36.dp, bottom = 112.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SevenColors.Hairline)
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 38.dp)
                    .height(29.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(SevenColors.Paper),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "G",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.04).em,
                    color = SevenColors.OnPaper
                )
            }
            Text(
                text = "GRIM",
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                letterSpacing = 0.3.em,
                color = SevenColors.Paper
            )
        }
        Text(
            text = "Grim does not host any media files on its own servers. All content is provided by non-affiliated third parties.",
            fontFamily = ManropeFont,
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            color = SevenColors.FooterText,
            textAlign = TextAlign.Center
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("TERMS", "PRIVACY", "DMCA").forEach { label ->
                Text(
                    text = label,
                    fontFamily = DmMonoFont,
                    fontSize = 11.sp,
                    letterSpacing = 0.04.em,
                    color = SevenColors.Ink3,
                    modifier = Modifier.clickable { onLinkClick(label) }
                )
            }
        }
    }
}

/**
 * Custom pill toggle switch matching .toggle-switch (46dp x 26dp, animated thumb with SevenEase).
 */
@Composable
fun SevenToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) SevenColors.Paper else Color(0x24FFFFFF),
        animationSpec = tween(SevenMotion.NavMs, easing = SevenEase),
        label = "toggleTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF0B0B0D) else Color(0xFFD8D5D0),
        animationSpec = tween(SevenMotion.NavMs, easing = SevenEase),
        label = "toggleThumbColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = tween(SevenMotion.NavMs, easing = SevenEase),
        label = "toggleThumbOffset"
    )

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) Color.Transparent else Color(0x14FFFFFF),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
