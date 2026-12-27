package com.auratv.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.auratv.launcher.data.AppDiscovery
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.BannerFitMode
import com.auratv.launcher.data.model.CardEdgeStyle
import com.auratv.launcher.data.model.FocusStyle
import com.auratv.launcher.data.model.LabelVisibility
import com.auratv.launcher.ui.theme.parseColorHex
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTileCard(
    tile: AppTileConfig,
    displayLabel: String,
    appDiscovery: AppDiscovery,
    customBannerFile: File?,
    imageVersion: Long,
    accentColor: Color,
    cornerRadiusDp: Int,
    cardEdgeStyle: CardEdgeStyle = CardEdgeStyle.GLASS,
    focusStyle: FocusStyle = FocusStyle.GLOW_BORDER,
    focusScale: Float = 1.08f,
    showCardShadow: Boolean = true,
    cardHeight: Dp,
    labelVisibility: LabelVisibility,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocused: (() -> Unit)? = null,
    tileFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var longPressHandled by remember { mutableStateOf(false) }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused?.invoke()
        } else {
            longPressJob?.cancel()
            longPressJob = null
            longPressHandled = false
        }
    }

    val effectiveFocusScale = when (focusStyle) {
        FocusStyle.BORDER_ONLY -> 1.02f
        FocusStyle.LIFT_ONLY -> (focusScale + 0.03f).coerceAtMost(1.16f)
        FocusStyle.GLOW_BORDER -> focusScale.coerceIn(1.02f, 1.14f)
    }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) effectiveFocusScale else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (!showCardShadow) 0.dp else if (isFocused) 18.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileElevation"
    )

    val borderWidth = when {
        isFocused && focusStyle == FocusStyle.LIFT_ONLY -> 1.dp
        isFocused -> 2.5.dp
        cardEdgeStyle == CardEdgeStyle.FLAT -> 0.dp
        cardEdgeStyle == CardEdgeStyle.SHARP -> 1.5.dp
        cardEdgeStyle == CardEdgeStyle.NEON -> 1.5.dp
        else -> 1.dp
    }
    val borderBrush = when {
        isFocused && focusStyle == FocusStyle.GLOW_BORDER ->
            Brush.linearGradient(listOf(accentColor, Color.White.copy(alpha = 0.85f)))
        isFocused && focusStyle == FocusStyle.BORDER_ONLY ->
            Brush.linearGradient(listOf(accentColor, accentColor))
        isFocused && focusStyle == FocusStyle.LIFT_ONLY ->
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f)))
        cardEdgeStyle == CardEdgeStyle.FLAT ->
            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        cardEdgeStyle == CardEdgeStyle.SHARP ->
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.38f)))
        cardEdgeStyle == CardEdgeStyle.NEON ->
            Brush.linearGradient(listOf(accentColor.copy(alpha = 0.55f), accentColor.copy(alpha = 0.25f)))
        else ->
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)))
    }

    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val cardBg = parseColorHex(tile.backgroundColorHex, Color(0xFF111827))

    val isStockMode = tile.customBannerUrl == "stock:icon" || tile.customBannerUrl == "stock:banner"
    val stockMode = when (tile.customBannerUrl) {
        "stock:icon" -> "icon"
        "stock:banner" -> "banner"
        else -> "auto"
    }
    val hasCustomImage = customBannerFile != null || (!tile.customBannerUrl.isNullOrBlank() && !isStockMode)
    val cachedBitmapEntry by produceState(
        initialValue = if (hasCustomImage) null else appDiscovery.getCachedVisual(tile.packageName, stockMode),
        key1 = tile.packageName,
        key2 = hasCustomImage,
        key3 = stockMode
    ) {
        if (!hasCustomImage) {
            value = appDiscovery.loadCachedVisual(tile.packageName, stockMode)
        }
    }
    val contentScale = if (tile.fitMode == BannerFitMode.CONTAIN) ContentScale.Fit else ContentScale.Crop

    val showLabel = when (labelVisibility) {
        LabelVisibility.ALWAYS -> true
        LabelVisibility.FOCUSED_ONLY -> isFocused
        LabelVisibility.NEVER -> false
    }

    val imgScale = tile.bannerScale.coerceIn(0.5f, 2.5f)
    val imgModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = imgScale
            scaleY = imgScale
            translationX = size.width * (tile.bannerOffsetX.coerceIn(-0.5f, 0.5f))
            translationY = size.height * (tile.bannerOffsetY.coerceIn(-0.5f, 0.5f))
        }
    val localCtx = androidx.compose.ui.platform.LocalContext.current

    Column(
        modifier = modifier
            .zIndex(if (isFocused) 10f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = if (isFocused) accentColor else Color.Black,
                    spotColor = if (isFocused) accentColor else Color.Black
                )
                .clip(shape)
                .background(cardBg.copy(alpha = 0.88f))
                .border(
                    width = borderWidth,
                    brush = borderBrush,
                    shape = shape
                )
                .onPreviewKeyEvent { ev ->
                    val isOkKey = ev.key == Key.DirectionCenter ||
                        ev.key == Key.Enter ||
                        ev.key == Key.NumPadEnter
                    if (!isOkKey) return@onPreviewKeyEvent false

                    when (ev.type) {
                        KeyEventType.KeyDown -> {
                            if (ev.nativeKeyEvent.repeatCount == 0 && longPressJob == null) {
                                longPressHandled = false
                                longPressJob = scope.launch {
                                    delay(500L)
                                    longPressHandled = true
                                    onLongClick()
                                }
                            }
                            if (ev.nativeKeyEvent.isLongPress && !longPressHandled) {
                                longPressJob?.cancel()
                                longPressJob = null
                                longPressHandled = true
                                onLongClick()
                                return@onPreviewKeyEvent true
                            }
                            false
                        }
                        KeyEventType.KeyUp -> {
                            longPressJob?.cancel()
                            longPressJob = null
                            if (longPressHandled) {
                                longPressHandled = false
                                true // Consume release so app doesn't launch after long-press menu opens
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
                .then(
                    if (tileFocusRequester != null) Modifier.focusRequester(tileFocusRequester)
                    else Modifier
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                customBannerFile != null -> {
                    AsyncImage(
                        model = "${customBannerFile.absolutePath}?v=$imageVersion",
                        contentDescription = displayLabel,
                        contentScale = contentScale,
                        modifier = imgModifier
                    )
                }
                !tile.customBannerUrl.isNullOrBlank() && !isStockMode -> {
                    val resolvedModel: Any = when {
                        tile.customBannerUrl.startsWith("/api/presets/") -> {
                            val raw = tile.customBannerUrl.removePrefix("/api/presets/")
                            val qIdx = raw.indexOf('?')
                            if (qIdx == -1) {
                                "file:///android_asset/banners/$raw"
                            } else {
                                val fileName = raw.substring(0, qIdx)
                                val query = raw.substring(qIdx + 1)
                                val tintParam = query.split('&')
                                    .firstOrNull { it.startsWith("tint=") }
                                    ?.removePrefix("tint=")
                                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                                remember(fileName, tintParam) {
                                    runCatching {
                                        var svg = localCtx.assets.open("banners/$fileName").bufferedReader().use { it.readText() }
                                        if (!tintParam.isNullOrBlank() && Regex("^#[0-9a-fA-F]{6}$").matches(tintParam)) {
                                            val glowRegex = Regex("""id="glow"[\s\S]*?stop-color="(#[0-9a-fA-F]{6})"""")
                                            val origAccent = glowRegex.find(svg)?.groupValues?.getOrNull(1)
                                            if (origAccent != null) {
                                                svg = svg.replace(origAccent, tintParam, ignoreCase = true)
                                            }
                                        }
                                        svg.toByteArray(Charsets.UTF_8)
                                    }.getOrElse { "file:///android_asset/banners/$fileName" }
                                }
                            }
                        }
                        tile.customBannerUrl.startsWith("/api/library/") -> {
                            val name = java.net.URLDecoder.decode(tile.customBannerUrl.removePrefix("/api/library/"), "UTF-8")
                            java.io.File(java.io.File(localCtx.filesDir, "banner_library"), name)
                        }
                        else -> tile.customBannerUrl
                    }
                    AsyncImage(
                        model = resolvedModel,
                        contentDescription = displayLabel,
                        contentScale = contentScale,
                        modifier = imgModifier
                    )
                }
                cachedBitmapEntry != null -> {
                    val (bitmap, isBanner) = cachedBitmapEntry!!
                    if (isBanner) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = displayLabel,
                            contentScale = contentScale,
                            modifier = imgModifier
                        )
                    } else {
                        // Clean glass card treatment for sideloaded apps that only have a square icon
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = displayLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(cardHeight * 0.52f)
                                    .graphicsLayer {
                                        scaleX = imgScale
                                        scaleY = imgScale
                                        translationX = size.width * (tile.bannerOffsetX.coerceIn(-0.5f, 0.5f))
                                        translationY = size.height * (tile.bannerOffsetY.coerceIn(-0.5f, 0.5f))
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = displayLabel.take(2).uppercase(),
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
            }

            // Subtle top specular highlight for glass feel
            if (!hasCustomImage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = if (isFocused) 0.12f else 0.05f),
                                0.35f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.18f)
                            )
                        )
                )
            }
        }

        if (showLabel) {
            Text(
                text = displayLabel,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        } else {
            // Reserve compact height so rows stay balanced without clipping the dock off-screen
            Box(modifier = Modifier.height(4.dp))
        }
    }
}
