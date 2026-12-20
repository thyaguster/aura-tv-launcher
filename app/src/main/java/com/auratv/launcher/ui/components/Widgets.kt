package com.auratv.launcher.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.auratv.launcher.data.FootballMatch
import com.auratv.launcher.data.WeatherSnapshot
import com.auratv.launcher.data.model.AndroidWidgetSettings
import com.auratv.launcher.data.model.ThemeConfig
import com.auratv.launcher.data.weatherCodeDescription
import com.auratv.launcher.util.DeviceInfoHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GlassPanel(
    glassOpacity: Float,
    showFrame: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val bgAlpha = glassOpacity.coerceIn(0f, 0.90f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0F172A).copy(alpha = if (showFrame) bgAlpha else 0f))
            .then(
                if (showFrame && bgAlpha > 0.02f) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                } else if (showFrame) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = if (showFrame) 16.dp else 4.dp,
                vertical = if (showFrame) 10.dp else 4.dp
            )
    ) {
        content()
    }
}

@Composable
fun ClockWidget(
    theme: ThemeConfig,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(theme.showSeconds) {
        while (true) {
            now = System.currentTimeMillis()
            delay(if (theme.showSeconds) 1000L else 10_000L)
        }
    }

    val timePattern = buildString {
        append(if (theme.use24HourClock) "HH:mm" else "h:mm")
        if (theme.showSeconds) append(":ss")
    }
    val timeStr = remember(now / 1000, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(now))
    }
    val amPmStr = remember(now / 60000, theme.use24HourClock) {
        if (theme.use24HourClock) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(now))
    }
    val dateStr = remember(now / 60000, theme.datePattern) {
        runCatching {
            SimpleDateFormat(theme.datePattern.ifBlank { "EEE, d MMMM" }, Locale.getDefault()).format(Date(now))
        }.getOrElse {
            SimpleDateFormat("EEE, d MMMM", Locale.getDefault()).format(Date(now))
        }
    }

    val clockFontWeight = when (theme.clockWeight.uppercase()) {
        "NORMAL" -> FontWeight.Normal
        "MEDIUM" -> FontWeight.Medium
        "SEMIBOLD" -> FontWeight.SemiBold
        "BOLD" -> FontWeight.Bold
        else -> FontWeight.ExtraBold
    }
    val clockColor = com.auratv.launcher.ui.theme.parseColorHex(theme.clockColorHex, Color.White)
    val clockSize = theme.clockSizeSp.coerceIn(48, 128)
    val dateSize = theme.dateSizeSp.coerceIn(14, 38)

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = timeStr,
                color = clockColor,
                fontSize = clockSize.sp,
                fontWeight = clockFontWeight,
                letterSpacing = (-3).sp,
                lineHeight = clockSize.sp
            )
            if (amPmStr.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = amPmStr,
                    color = clockColor.copy(alpha = 0.65f),
                    fontSize = (clockSize * 0.25f).coerceIn(16f, 28f).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = (clockSize * 0.16f).dp)
                )
            }
        }
        if (theme.showDate) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateStr,
                color = clockColor.copy(alpha = 0.85f),
                fontSize = dateSize.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun WeatherWidget(
    cityName: String,
    weather: WeatherSnapshot?,
    glassOpacity: Float,
    accentColor: Color,
    showFrame: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val clickMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (focused) Modifier.border(2.dp, accentColor, RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
    } else Modifier

    GlassPanel(glassOpacity = glassOpacity, showFrame = showFrame, modifier = modifier.then(clickMod)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (weather?.weatherCode in listOf(0, 1)) Icons.Rounded.WbSunny else Icons.Rounded.WbCloudy,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(
                    text = if (weather != null) {
                        "${weather.temperature.toInt()}${weather.unitLabel}  •  $cityName"
                    } else {
                        cityName
                    },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (weather != null) {
                        "${weatherCodeDescription(weather.weatherCode)}  •  Feels ${weather.apparentTemperature.toInt()}${weather.unitLabel}"
                    } else {
                        "Loading forecast..."
                    },
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun SystemStatusWidget(
    serverPort: Int,
    glassOpacity: Float,
    accentColor: Color,
    showPanelBadge: Boolean,
    showFrame: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var snap by remember { mutableStateOf(DeviceInfoHelper.getSystemStatus(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            snap = DeviceInfoHelper.getSystemStatus(context)
            delay(15_000L)
        }
    }

    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val clickMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (focused) Modifier.border(2.dp, accentColor, RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
    } else Modifier

    GlassPanel(glassOpacity = glassOpacity, showFrame = showFrame, modifier = modifier.then(clickMod)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Wifi, null, tint = accentColor, modifier = Modifier.size(14.dp))
                Text(
                    text = if (showPanelBadge && snap.ipAddress != "Offline") {
                        "${snap.ipAddress}:$serverPort"
                    } else {
                        snap.ipAddress
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Memory, null, tint = Color.White.copy(0.65f), modifier = Modifier.size(14.dp))
                Text(
                    text = "${snap.ramUsedMb}/${snap.ramTotalMb} MB",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Storage, null, tint = Color.White.copy(0.65f), modifier = Modifier.size(14.dp))
                Text(
                    text = "${snap.storageFreeGb} GB free",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun FootballFixturesWidget(
    matches: List<FootballMatch>,
    loading: Boolean,
    glassOpacity: Float,
    accentColor: Color,
    showFrame: Boolean = true,
    showRowBg: Boolean = true,
    showHeader: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val clickMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .then(if (focused) Modifier.border(2.dp, accentColor, RoundedCornerShape(20.dp)) else Modifier)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
    } else Modifier

    GlassPanel(glassOpacity = glassOpacity, showFrame = showFrame, modifier = modifier.fillMaxWidth().then(clickMod)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsSoccer,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Fixtures",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Text(
                        text = when {
                            loading -> "Updating..."
                            matches.isEmpty() -> "No matches"
                            else -> "${matches.size} games"
                        },
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
            }

            if (matches.isEmpty()) {
                Text(
                    text = if (loading) "Loading upcoming matches..." else "No upcoming matches found for your selected teams/leagues.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    matches.forEach { match ->
                        FootballMatchRow(match = match, accentColor = accentColor, showRowBg = showRowBg)
                    }
                }
            }
        }
    }
}

@Composable
private fun FootballMatchRow(match: FootballMatch, accentColor: Color, showRowBg: Boolean = true) {
    val isLive = match.state == "in"
    val isPost = match.state == "post"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isLive -> Color.White.copy(alpha = 0.09f)
                    showRowBg -> Color.White.copy(alpha = 0.04f)
                    else -> Color.Transparent
                }
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Home team
        Text(
            text = match.homeName,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        TeamCrest(url = match.homeLogo)

        // Center score or kickoff time
        Column(
            modifier = Modifier
                .width(86.dp)
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLive || isPost) {
                Text(
                    text = "${match.homeScore} - ${match.awayScore}",
                    color = if (isLive) accentColor else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                    }
                    Text(
                        text = match.statusText,
                        color = if (isLive) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = match.statusText,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Away team
        TeamCrest(url = match.awayLogo)
        Spacer(Modifier.width(8.dp))
        Text(
            text = match.awayName,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TeamCrest(url: String) {
    if (url.isNotBlank()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(26.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )
    }
}

@Composable
fun FixturesDetailDialog(
    matches: List<FootballMatch>,
    leagues: List<String>,
    favoritesOnly: Boolean,
    loading: Boolean,
    accentColor: Color,
    onToggleFavoritesOnly: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(580.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.SportsSoccer, null, tint = accentColor, modifier = Modifier.size(26.dp))
                    Column {
                        Text("Fixtures & Live Scores", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Leagues: ${leagues.joinToString(", ")}",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    text = if (loading) "Updating..." else "${matches.size} games",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (matches.isEmpty()) {
                    Text(
                        text = if (loading) "Loading fixtures..." else "No matches found in the next 6 days for the current filter.",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    matches.forEach { m ->
                        FootballMatchRow(match = m, accentColor = accentColor, showRowBg = true)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DialogPillBtn(
                    text = if (favoritesOnly) "Filter: Favorites" else "Filter: All Teams",
                    highlighted = false,
                    accentColor = accentColor,
                    onClick = onToggleFavoritesOnly
                )
                DialogPillBtn(
                    text = "Refresh",
                    highlighted = false,
                    accentColor = accentColor,
                    onClick = onRefresh
                )
                DialogPillBtn(
                    text = "Close",
                    highlighted = true,
                    accentColor = accentColor,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun DialogPillBtn(
    text: String,
    highlighted: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    focused -> accentColor
                    highlighted -> accentColor.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.08f)
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused || highlighted) accentColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            color = if (focused) Color(0xFF061019) else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun WeatherDetailDialog(
    cityName: String,
    weather: WeatherSnapshot?,
    accentColor: Color,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0C1220).copy(alpha = 0.97f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (weather?.weatherCode in listOf(0, 1)) Icons.Rounded.WbSunny else Icons.Rounded.WbCloudy,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(42.dp)
                    )
                    Column {
                        Text(cityName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = weather?.let { weatherCodeDescription(it.weatherCode) } ?: "Loading...",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                }
                if (weather != null) {
                    Text(
                        text = "${weather.temperature.toInt()}${weather.unitLabel}",
                        color = Color.White,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (weather != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeatherStatItem("Feels Like", "${weather.apparentTemperature.toInt()}${weather.unitLabel}")
                    WeatherStatItem("Humidity", "${weather.humidity}%")
                    WeatherStatItem("Wind", "${weather.windSpeed.toInt()} ${weather.windUnitLabel}")
                }

                if (weather.daily.isNotEmpty()) {
                    Text(
                        text = "5-Day Forecast",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        weather.daily.forEach { day ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(day.dayLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Icon(
                                    imageVector = if (day.weatherCode in listOf(0, 1)) Icons.Rounded.WbSunny else Icons.Rounded.WbCloudy,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "${day.tempMax.toInt()}° / ${day.tempMin.toInt()}°",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                val rSrc = remember { MutableInteractionSource() }
                val rFocused by rSrc.collectIsFocusedAsState()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (rFocused) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                        .border(if (rFocused) 2.dp else 1.dp, if (rFocused) accentColor else Color.White.copy(0.14f), RoundedCornerShape(10.dp))
                        .clickable(interactionSource = rSrc, indication = null, onClick = onRefresh)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Refresh", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                val cSrc = remember { MutableInteractionSource() }
                val cFocused by cSrc.collectIsFocusedAsState()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (cFocused) accentColor else accentColor.copy(alpha = 0.20f))
                        .border(if (cFocused) 2.dp else 1.dp, accentColor, RoundedCornerShape(10.dp))
                        .clickable(interactionSource = cSrc, indication = null, onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        "Close",
                        color = if (cFocused) Color(0xFF061019) else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NativeAndroidWidgetView(
    settings: AndroidWidgetSettings,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    glassOpacity: Float,
    modifier: Modifier = Modifier
) {
    val providerInfo = remember(settings.appWidgetId) {
        if (settings.appWidgetId != -1) {
            appWidgetManager.getAppWidgetInfo(settings.appWidgetId)
        } else {
            null
        }
    }

    if (providerInfo == null) {
        GlassPanel(glassOpacity = glassOpacity, modifier = modifier.fillMaxWidth()) {
            Text(
                text = "No Android widget bound yet. Open the Menu on TV to pick a widget.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp
            )
        }
        return
    }

    GlassPanel(glassOpacity = glassOpacity, modifier = modifier.fillMaxWidth()) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(settings.heightDp.coerceIn(100, 340).dp),
            factory = { ctx ->
                val hostView = appWidgetHost.createView(ctx, settings.appWidgetId, providerInfo)
                hostView.setAppWidget(settings.appWidgetId, providerInfo)
                hostView.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                hostView
            },
            update = { view ->
                view.setAppWidget(settings.appWidgetId, providerInfo)
            }
        )
    }
}
