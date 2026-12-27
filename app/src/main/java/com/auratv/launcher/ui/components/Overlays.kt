package com.auratv.launcher.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.auratv.launcher.data.AppDiscovery
import com.auratv.launcher.data.InstalledAppInfo
import com.auratv.launcher.data.model.AppTileConfig
import com.auratv.launcher.data.model.LabelVisibility
import com.auratv.launcher.data.model.RowConfig
import com.auratv.launcher.util.QrCodeHelper

@Composable
fun QuickMenuDialog(
    panelUrl: String,
    accentColor: Color,
    installedApps: List<InstalledAppInfo>,
    appDiscovery: AppDiscovery,
    imageVersion: Long,
    onDismiss: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onPinToRow: (String, String) -> Unit,
    onPickAndroidWidget: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onOpenLocalSettings: () -> Unit,
    rows: List<RowConfig>,
    savedPresets: List<com.auratv.launcher.data.model.SavedThemePreset> = emptyList(),
    onApplyPreset: (com.auratv.launcher.data.model.SavedThemePreset) -> Unit = {}
) {
    val context = LocalContext.current
    var showDefaultHomeGuide by remember { mutableStateOf(false) }
    var showTvInputsDialog by remember { mutableStateOf(false) }
    var showProfilesDialog by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    val tvInputs = remember { com.auratv.launcher.util.TvInputHelper.getAvailableInputs(context) }
    val qrBitmap = remember(panelUrl) {
        if (panelUrl.startsWith("http://") && !panelUrl.contains("Offline")) {
            QrCodeHelper.generate(panelUrl, 240)?.asImageBitmap()
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(36.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0C1220).copy(alpha = 0.96f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Left sidebar: Remote Web Panel QR + quick actions
                Column(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Apps, null, tint = accentColor, modifier = Modifier.size(24.dp))
                        Text("Menu & All Apps", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    // Remote Panel Card with QR code
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Remote Config Panel", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "Scan to open remote panel",
                                modifier = Modifier
                                    .size(132.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Text(
                            text = panelUrl,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Open on phone or PC to arrange rows, upload banners & configure widgets.",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }

                    ActionPillButton(
                        icon = Icons.Rounded.Settings,
                        label = "Launcher Settings",
                        accentColor = accentColor,
                        onClick = {
                            onDismiss()
                            onOpenLocalSettings()
                        }
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Widgets,
                        label = "Add Android Widget",
                        accentColor = accentColor,
                        onClick = {
                            onDismiss()
                            onPickAndroidWidget()
                        }
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Refresh,
                        label = "Refresh Widgets",
                        accentColor = accentColor,
                        onClick = {
                            onRefreshWidgets()
                            onDismiss()
                        }
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Home,
                        label = "Set as Default Home",
                        accentColor = accentColor,
                        onClick = { showDefaultHomeGuide = true }
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Home,
                        label = "Open Stock Home (15s)",
                        accentColor = Color(0xFFFBBF24),
                        onClick = {
                            onDismiss()
                            com.auratv.launcher.service.HomeRedirectAccessibilityService
                                .openStockLauncherTemporarily(context)
                        }
                    )
                    if (tvInputs.isNotEmpty()) {
                        ActionPillButton(
                            icon = Icons.Rounded.Widgets,
                            label = "TV / HDMI Inputs (${tvInputs.size})",
                            accentColor = accentColor,
                            onClick = { showTvInputsDialog = true }
                        )
                    }
                    if (savedPresets.isNotEmpty()) {
                        ActionPillButton(
                            icon = Icons.Rounded.Apps,
                            label = "Switch Profile (${savedPresets.size})",
                            accentColor = accentColor,
                            onClick = { showProfilesDialog = true }
                        )
                    }
                    ActionPillButton(
                        icon = Icons.Rounded.Settings,
                        label = "TV Screen Calibration",
                        accentColor = accentColor,
                        onClick = { showCalibrationDialog = true }
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Settings,
                        label = "TV System Settings",
                        accentColor = accentColor,
                        onClick = {
                            onDismiss()
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    ActionPillButton(
                        icon = Icons.Rounded.Close,
                        label = "Close",
                        accentColor = Color.White,
                        onClick = onDismiss
                    )
                }

                // Right grid: All installed apps
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Text(
                        text = "Installed Apps (${installedApps.size})  •  Hold OK to pin",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    @OptIn(ExperimentalFoundationApi::class)
                    val tvBringIntoViewSpec = rememberTvBringIntoViewSpec()
                    @OptIn(ExperimentalFoundationApi::class)
                    CompositionLocalProvider(LocalBringIntoViewSpec provides tvBringIntoViewSpec) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp, start = 6.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(installedApps, key = { it.packageName }) { app ->
                            AppTileCard(
                                tile = AppTileConfig(packageName = app.packageName),
                                displayLabel = app.label,
                                appDiscovery = appDiscovery,
                                customBannerFile = null,
                                imageVersion = imageVersion,
                                accentColor = accentColor,
                                cornerRadiusDp = 12,
                                cardHeight = 84.dp,
                                labelVisibility = LabelVisibility.ALWAYS,
                                onClick = {
                                    onDismiss()
                                    onLaunchApp(app.packageName)
                                },
                                onLongClick = {
                                    val firstRow = rows.firstOrNull()?.id ?: return@AppTileCard
                                    onPinToRow(app.packageName, firstRow)
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    if (showDefaultHomeGuide) {
        DefaultHomeGuideDialog(
            accentColor = accentColor,
            onDismiss = { showDefaultHomeGuide = false }
        )
    }

    if (showTvInputsDialog) {
        Dialog(onDismissRequest = { showTvInputsDialog = false }) {
            Column(
                modifier = Modifier
                    .width(420.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Switch TV / HDMI Input", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                tvInputs.forEach { input ->
                    SimpleModalItem(input.label, accentColor) {
                        showTvInputsDialog = false
                        onDismiss()
                        com.auratv.launcher.util.TvInputHelper.launchInput(context, input.id)
                    }
                }
                SimpleModalItem("Cancel", Color.White.copy(alpha = 0.7f)) {
                    showTvInputsDialog = false
                }
            }
        }
    }

    if (showProfilesDialog) {
        Dialog(onDismissRequest = { showProfilesDialog = false }) {
            Column(
                modifier = Modifier
                    .width(420.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Switch Theme / Profile", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                savedPresets.forEach { preset ->
                    SimpleModalItem(preset.name, accentColor) {
                        onApplyPreset(preset)
                        showProfilesDialog = false
                        onDismiss()
                    }
                }
                SimpleModalItem("Cancel", Color.White.copy(alpha = 0.7f)) {
                    showProfilesDialog = false
                }
            }
        }
    }

    if (showCalibrationDialog) {
        CalibrationDialog(
            accentColor = accentColor,
            onDismiss = { showCalibrationDialog = false }
        )
    }
}

@Composable
private fun CalibrationDialog(
    accentColor: Color,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 = Overscan, 1 = Color & Grayscale, 2 = 4K Grid
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (ev.key) {
                        Key.DirectionRight -> { mode = (mode + 1) % 3; true }
                        Key.DirectionLeft -> { mode = (mode + 2) % 3; true }
                        Key.DirectionCenter, Key.Enter, Key.Back, Key.Escape -> { onDismiss(); true }
                        else -> false
                    }
                }
        ) {
            when (mode) {
                0 -> {
                    // Overscan & Safe Margin Check
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(4.dp, Color(0xFFEF4444))
                            .padding(24.dp)
                            .border(2.dp, accentColor)
                            .padding(24.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.4f))
                    )
                }
                1 -> {
                    // Color & Grayscale Bars
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            listOf(
                                Color.White, Color.Yellow, Color.Cyan, Color.Green,
                                Color.Magenta, Color.Red, Color.Blue, Color.Black
                            ).forEach { c ->
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(c))
                            }
                        }
                        Row(modifier = Modifier.weight(0.4f).fillMaxWidth()) {
                            (0..10).forEach { i ->
                                val v = i / 10f
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(v, v, v)))
                            }
                        }
                    }
                }
                else -> {
                    // Sharpness & Alignment Grid
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 64.dp.toPx()
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(Color.White.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1f)
                            x += step
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(Color.White.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1f)
                            y += step
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                val names = listOf("Overscan & Safe Margin", "Color & Grayscale Bars", "Alignment Grid")
                Text(
                    text = "${names[mode]}  •  ◄ ► Switch Pattern  •  OK / Back to Close",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun DefaultHomeGuideDialog(
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(500.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Home, null, tint = accentColor, modifier = Modifier.size(26.dp))
                Text(
                    text = "Set AuraTV as Default Home",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("How to switch your TV's Home app:", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("1. Click \"Open Home App Settings\" below.", color = Color.White.copy(0.88f), fontSize = 13.sp)
                Text("2. Select \"Home app\" (or \"Default home app\").", color = Color.White.copy(0.88f), fontSize = 13.sp)
                Text("3. Choose \"AuraTV Launcher\".", color = Color.White.copy(0.88f), fontSize = 13.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Nvidia Shield note: If Home app isn't listed on your firmware, open TV Settings → Apps → Special app access → Home app, or press your Home button and choose \"Always\" when prompted.",
                    color = Color.White.copy(0.60f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            ActionPillButton(
                icon = Icons.Rounded.Home,
                label = "Open Home App Settings",
                accentColor = accentColor,
                onClick = {
                    val opened = runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.isSuccess
                    if (!opened) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    onDismiss()
                }
            )
            ActionPillButton(
                icon = Icons.Rounded.Settings,
                label = "Open TV Settings",
                accentColor = accentColor,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    onDismiss()
                }
            )
            ActionPillButton(
                icon = Icons.Rounded.Close,
                label = "Close",
                accentColor = Color.White,
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun TileContextDialog(
    appLabel: String,
    packageName: String,
    rowId: String,
    index: Int,
    rowSize: Int,
    rows: List<RowConfig>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveToRow: (String) -> Unit,
    onChangeBanner: () -> Unit,
    onRemove: () -> Unit,
    onHide: () -> Unit,
    showPinLockOption: Boolean = false,
    isPinLocked: Boolean = false,
    onTogglePinLock: () -> Unit = {}
) {
    val context = LocalContext.current
    // Ignore leftover repeated KeyDown / final KeyUp from the long-press OK that opened this dialog.
    // Only allow clicks once a brand-new OK press (repeatCount == 0) happens inside the dialog.
    var hasSeenFreshOkDown by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .onPreviewKeyEvent { ev ->
                    val isOkKey = ev.key == Key.DirectionCenter ||
                        ev.key == Key.Enter ||
                        ev.key == Key.NumPadEnter
                    if (!isOkKey) return@onPreviewKeyEvent false

                    when (ev.type) {
                        KeyEventType.KeyDown -> {
                            if (ev.nativeKeyEvent.repeatCount == 0) {
                                hasSeenFreshOkDown = true
                                false
                            } else {
                                // Still holding the long-press OK from outside the dialog
                                !hasSeenFreshOkDown
                            }
                        }
                        KeyEventType.KeyUp -> {
                            if (!hasSeenFreshOkDown) {
                                true // Consume the release of the long-press OK
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(appLabel, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(packageName, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))

            if (index > 0) {
                SimpleModalItem("Move Left", accentColor) { onMoveLeft(); onDismiss() }
            }
            if (index < rowSize - 1) {
                SimpleModalItem("Move Right", accentColor) { onMoveRight(); onDismiss() }
            }
            rows.filter { it.id != rowId }.forEach { target ->
                SimpleModalItem("Move to ${target.title}", accentColor) {
                    onMoveToRow(target.id)
                    onDismiss()
                }
            }
            SimpleModalItem("Change / Reset Banner", accentColor) { onChangeBanner(); onDismiss() }
            SimpleModalItem("Remove from Row", Color(0xFFF87171)) { onRemove(); onDismiss() }
            SimpleModalItem("Hide from Home", Color(0xFFF59E0B)) { onHide(); onDismiss() }
            if (showPinLockOption) {
                SimpleModalItem(
                    if (isPinLocked) "Unlock App (PIN)" else "Lock App with PIN",
                    Color(0xFFFBBF24)
                ) {
                    onTogglePinLock()
                    onDismiss()
                }
            }
            SimpleModalItem("App Info", accentColor) {
                onDismiss()
                runCatching {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
            SimpleModalItem("Cancel", Color.White.copy(alpha = 0.7f), onDismiss)
        }
    }
}

@Composable
fun AllAppsContextDialog(
    appLabel: String,
    packageName: String,
    rows: List<RowConfig>,
    isHiddenInAllApps: Boolean = false,
    showPinLockOption: Boolean = false,
    isPinLocked: Boolean = false,
    accentColor: Color,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onAddToRow: (String) -> Unit,
    onToggleHiddenInAllApps: () -> Unit = {},
    onTogglePinLock: () -> Unit = {}
) {
    val context = LocalContext.current
    var hasSeenFreshOkDown by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .onPreviewKeyEvent { ev ->
                    val isOkKey = ev.key == Key.DirectionCenter ||
                        ev.key == Key.Enter ||
                        ev.key == Key.NumPadEnter
                    if (!isOkKey) return@onPreviewKeyEvent false
                    when (ev.type) {
                        KeyEventType.KeyDown -> {
                            if (ev.nativeKeyEvent.repeatCount == 0) {
                                hasSeenFreshOkDown = true
                                false
                            } else !hasSeenFreshOkDown
                        }
                        KeyEventType.KeyUp -> !hasSeenFreshOkDown
                        else -> false
                    }
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(appLabel, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(packageName, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))

            SimpleModalItem("Launch", accentColor) { onLaunch(); onDismiss() }
            rows.forEach { row ->
                val alreadyIn = row.items.any { it.packageName == packageName && !it.hidden }
                val label = if (alreadyIn) "In ${row.title} ✓" else "Add to ${row.title}"
                SimpleModalItem(label, accentColor) {
                    if (!alreadyIn) onAddToRow(row.id)
                    onDismiss()
                }
            }
            SimpleModalItem(
                if (isHiddenInAllApps) "Unhide in All Apps" else "Hide from All Apps",
                Color(0xFFF59E0B)
            ) {
                onToggleHiddenInAllApps()
                onDismiss()
            }
            if (showPinLockOption) {
                SimpleModalItem(
                    if (isPinLocked) "Unlock App (PIN)" else "Lock App with PIN",
                    Color(0xFFFBBF24)
                ) {
                    onTogglePinLock()
                    onDismiss()
                }
            }
            SimpleModalItem("App Info / Uninstall", accentColor) {
                onDismiss()
                runCatching {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
            SimpleModalItem("Cancel", Color.White.copy(alpha = 0.7f), onDismiss)
        }
    }
}

@Composable
fun BannerPickerDialog(
    appLabel: String,
    packageName: String,
    accentColor: Color,
    onSelectBannerUrl: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val presets = remember(packageName, appLabel) {
        val hay = "$packageName $appLabel".lowercase()
        val libraryDir = java.io.File(context.filesDir, "banner_library")
        val libItems = libraryDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.map { f ->
            val enc = java.net.URLEncoder.encode(f.name, "UTF-8")
            Triple(f.nameWithoutExtension, "/api/library/$enc", true)
        } ?: emptyList()

        val parsed = runCatching {
            val raw = context.assets.open("banners/manifest.json").bufferedReader().use { it.readText() }
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val kws = obj.optJSONArray("keywords")
                val kwList = if (kws != null) (0 until kws.length()).map { kws.optString(it) } else emptyList()
                val style = obj.optString("style").replaceFirstChar { it.uppercase() }
                val label = if (style.isNotBlank()) "${obj.optString("name")} · $style" else obj.optString("name")
                Triple(label, obj.optString("url"), kwList.any { hay.contains(it.lowercase()) })
            }.sortedByDescending { it.third }
        }.getOrDefault(emptyList())
        libItems + parsed
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Choose Banner — $appLabel", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    SimpleModalItem("Stock TV Banner (Default)", accentColor) {
                        onSelectBannerUrl(null)
                        onDismiss()
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    SimpleModalItem("Stock App Icon", accentColor) {
                        onSelectBannerUrl("stock:icon")
                        onDismiss()
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(presets, key = { it.second }) { (name, url, matched) ->
                    val src = remember { MutableInteractionSource() }
                    val focused by src.collectIsFocusedAsState()
                    val assetModel: Any = if (url.startsWith("/api/library/")) {
                        val name = java.net.URLDecoder.decode(url.removePrefix("/api/library/"), "UTF-8")
                        java.io.File(java.io.File(context.filesDir, "banner_library"), name)
                    } else {
                        "file:///android_asset/banners/${url.removePrefix("/api/presets/")}"
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(
                                width = if (focused) 2.5.dp else 1.dp,
                                color = when {
                                    focused -> accentColor
                                    matched -> Color(0xFF34D399).copy(alpha = 0.65f)
                                    else -> Color.White.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(interactionSource = src, indication = null) {
                                onSelectBannerUrl(url)
                                onDismiss()
                            }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        coil.compose.AsyncImage(
                            model = assetModel,
                            contentDescription = name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = if (matched) "$name ★" else name,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
            SimpleModalItem("Cancel", Color.White.copy(alpha = 0.7f), onDismiss)
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accentColor else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = if (focused) accentColor else Color.White.copy(0.8f), modifier = Modifier.size(18.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun SimpleModalItem(
    text: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = if (focused) 1.5.dp else 0.dp,
                color = if (focused) accentColor else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
fun PinPromptDialog(
    title: String,
    expectedPin: String,
    accentColor: Color,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0C1220).copy(alpha = 0.98f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (entered.isEmpty()) "• • • •" else entered.map { "●" }.joinToString(" "),
                color = accentColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = Color(0xFFF87171), fontSize = 12.sp)
            }
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("⌫", "0", "Cancel")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        Box(modifier = Modifier.weight(1f)) {
                            SimpleModalItem(key, accentColor) {
                                when (key) {
                                    "Cancel" -> onDismiss()
                                    "⌫" -> {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        errorMsg = null
                                    }
                                    else -> {
                                        errorMsg = null
                                        val next = entered + key
                                        if (next.length >= expectedPin.length) {
                                            if (next == expectedPin) {
                                                onSuccess()
                                            } else {
                                                entered = ""
                                                errorMsg = "Incorrect PIN"
                                            }
                                        } else {
                                            entered = next
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
