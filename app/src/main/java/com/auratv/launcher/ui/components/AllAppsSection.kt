package com.auratv.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auratv.launcher.AuraLauncherApp
import com.auratv.launcher.data.InstalledAppInfo
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.LabelVisibility
import com.auratv.launcher.data.model.ThemeConfig

enum class AppDrawerFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    TV("TV Apps"),
    SIDELOADED("Sideloaded"),
    UNPINNED("Unpinned"),
    HIDDEN("Hidden")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberTvBringIntoViewSpec(): BringIntoViewSpec {
    val density = LocalDensity.current
    val topMarginPx = with(density) { 14.dp.toPx() }
    val bottomMarginPx = with(density) { 36.dp.toPx() }
    return remember(topMarginPx, bottomMarginPx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                val leading = offset
                val trailing = offset + size
                val safeEnd = (containerSize - bottomMarginPx).coerceAtLeast(topMarginPx + size)
                return when {
                    leading < topMarginPx -> leading - topMarginPx
                    trailing > safeEnd -> trailing - safeEnd
                    else -> 0f
                }
            }
        }
    }
}

@Composable
fun AllAppsHeader(
    totalCount: Int,
    query: String,
    activeFilter: AppDrawerFilter,
    accentColor: Color,
    onQueryChange: (String) -> Unit,
    onFilterChange: (AppDrawerFilter) -> Unit,
    onVoiceSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "All Apps ($totalCount)",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Glass search bar
                val inputSrc = remember { MutableInteractionSource() }
                val inputFocused by inputSrc.collectIsFocusedAsState()
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.72f))
                        .border(
                            width = if (inputFocused) 2.dp else 1.dp,
                            color = if (inputFocused) accentColor else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (inputFocused) accentColor else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.fillMaxWidth(0.32f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search apps...",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                            cursorBrush = SolidColor(accentColor),
                            interactionSource = inputSrc
                        )
                    }
                    if (query.isNotEmpty()) {
                        val cSrc = remember { MutableInteractionSource() }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(interactionSource = cSrc, indication = null) { onQueryChange("") }
                        )
                    }
                }

                // Voice search button (uses native Android TV / Shield mic)
                DrawerIconPill(
                    icon = Icons.Rounded.Mic,
                    label = "Voice",
                    accentColor = accentColor,
                    onClick = onVoiceSearch
                )
            }
        }

        // Filter chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppDrawerFilter.entries.forEach { filter ->
                DrawerFilterChip(
                    label = filter.label,
                    selected = activeFilter == filter,
                    accentColor = accentColor,
                    onClick = { onFilterChange(filter) }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "Hold OK to pin to home",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
fun AllAppsGridRow(
    appsChunk: List<InstalledAppInfo>,
    columns: Int,
    app: AuraLauncherApp,
    theme: ThemeConfig,
    accentColor: Color,
    imageVersion: Long,
    firstTileFocusRequester: FocusRequester? = null,
    onLaunch: (String) -> Unit,
    onPinToFirstRow: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(theme.rowSpacingDp.coerceIn(6, 26).dp)
    ) {
        appsChunk.forEachIndexed { idx, info ->
            AppTileCard(
                tile = AppTileConfig(packageName = info.packageName),
                displayLabel = info.label,
                appDiscovery = app.appDiscovery,
                customBannerFile = app.configRepository.getCustomBannerFile(info.packageName),
                imageVersion = imageVersion,
                accentColor = accentColor,
                cornerRadiusDp = theme.cardCornerRadiusDp,
                cardEdgeStyle = theme.cardEdgeStyle,
                focusStyle = theme.focusStyle,
                focusScale = theme.focusScale,
                showCardShadow = theme.showCardShadow,
                cardHeight = 76.dp,
                labelVisibility = LabelVisibility.ALWAYS,
                onClick = { onLaunch(info.packageName) },
                onLongClick = { onPinToFirstRow(info.packageName) },
                tileFocusRequester = if (idx == 0) firstTileFocusRequester else null,
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - appsChunk.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f).height(76.dp))
        }
    }
}

@Composable
private fun DrawerFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                when {
                    focused -> accentColor.copy(alpha = 0.30f)
                    selected -> accentColor.copy(alpha = 0.20f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused || selected) accentColor else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (focused || selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun DrawerIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (focused) accentColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accentColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = if (focused) accentColor else Color.White.copy(0.85f), modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
