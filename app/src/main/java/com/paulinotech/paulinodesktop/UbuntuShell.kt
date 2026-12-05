package com.paulinotech.paulinodesktop

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import android.content.BroadcastReceiver
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val Orange = argb(0xE95420)
private val AccentOnDark = argb(0xFFE6D2)
private val TopBar = argb(0x1D1D1D, 0.82f)
private val DockColor = argb(0x2A2A2A, 0.88f)

@Composable
fun UbuntuDesktop(
    dark: Boolean,
    wide: Boolean,
    compact: Boolean,
    short: Boolean = false,
    hardwareKeyboard: Boolean,
    loading: Boolean,
    message: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    visible: List<LaunchableApp>,
    selectedIndex: Int,
    showProfiles: Boolean,
    favoriteKeys: Set<String>,
    dockApps: List<LaunchableApp>,
    recentApps: List<LaunchableApp>,
    workspaces: List<WorkspaceProfile>,
    shortcutSlots: List<String?>,
    overviewOpen: Boolean,
    onToggleOverview: () -> Unit,
    onLaunch: (LaunchableApp) -> Unit,
    onFavorite: (LaunchableApp) -> Unit,
    onMenu: (LaunchableApp) -> Unit,
    onMoveFavorite: (LaunchableApp, Int) -> Unit,
    onOpenWorkspace: (WorkspaceProfile) -> Unit,
    onEditWorkspaces: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onCommands: () -> Unit,
    searchFocus: FocusRequester,
    nanoStatus: String?,
    suggestion: WorkspaceProfile?,
    onOpenSuggestion: () -> Unit,
    onTryNano: () -> Unit,
    folderName: String?,
    files: List<FolderEntry>,
    onChooseFolder: () -> Unit,
    onOpenFile: (FolderEntry) -> Unit,
    onOpenFolder: () -> Unit,
    onForgetFolder: () -> Unit,
    clips: List<String>,
    notes: List<PostedNote>,
    onUseClip: (String) -> Unit,
    onClearClips: () -> Unit,
    onOpenNote: (String) -> Unit,
    onWifi: () -> Unit,
    onDisplaySettings: () -> Unit,
    onSound: () -> Unit,
    onBluetooth: () -> Unit,
    onDismissNote: (String) -> Unit,
    filesTruncated: Boolean = false,
    wallpaper: DesktopWallpaper = DesktopWallpaper.AUBERGINE,
    onMonitor: Boolean = false,
    screenMirroring: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onToggleMirroring: () -> Unit = {},
    onOpenFilesBrowser: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    activeNote: ScratchNote = ScratchpadPolicy.defaultNote,
    webShortcuts: List<WebShortcut> = emptyList(),
    onOpenWebShortcut: (WebShortcut) -> Unit = {},
    onManageWebShortcuts: () -> Unit = {},
    onOpenClipboard: () -> Unit = {},
    pinnedSnippetsCount: Int = 0,
    setupStatus: LaptopSetupStatus? = null,
    showSetupCard: Boolean = false,
    onOpenSetupGuide: () -> Unit = {},
    onOpenHelp: () -> Unit = {}
) {
    val desktop = ShellMode.showDesktop(wide, overviewOpen, query)
    val overview = wide && !desktop
    Box(Modifier.fillMaxSize().ubuntuWallpaper(dark, wallpaper).desktopPointer()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            UbuntuTopBar(
                dark = dark,
                wide = wide,
                compact = compact,
                short = short,
                overview = overview,
                onMonitor = onMonitor,
                screenMirroring = screenMirroring,
                onActivities = onToggleOverview,
                onSettings = onSettings,
                onWorkspaces = onEditWorkspaces,
                onRefresh = onRefresh,
                onCommands = onCommands,
                onOpenFilesBrowser = onOpenFilesBrowser,
                onOpenNotes = onOpenNotes,
                onManageWebShortcuts = onManageWebShortcuts,
                onOpenClipboard = onOpenClipboard,
                onOpenSetupGuide = onOpenSetupGuide,
                onOpenHelp = onOpenHelp,
                onToggleTheme = onToggleTheme,
                onToggleMirroring = onToggleMirroring,
                onWifi = onWifi,
                onDisplaySettings = onDisplaySettings,
                onSound = onSound,
                onBluetooth = onBluetooth,
                clips = clips,
                notes = notes,
                onUseClip = onUseClip,
                onClearClips = onClearClips,
                onOpenNote = onOpenNote,
                onDismissNote = onDismissNote
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (desktop) {
                    DesktopStage(
                        dark = dark,
                        short = short,
                        loading = loading,
                        message = message,
                        dockEmpty = dockApps.isEmpty(),
                        recentApps = recentApps,
                        workspaces = workspaces,
                        shortcutSlots = shortcutSlots,
                        onLaunch = onLaunch,
                        onMenu = onMenu,
                        onOpenWorkspace = onOpenWorkspace,
                        onEditWorkspaces = onEditWorkspaces,
                        nanoStatus = nanoStatus,
                        suggestion = suggestion,
                        onOpenSuggestion = onOpenSuggestion,
                        onTryNano = onTryNano,
                        folderName = folderName,
                        files = files,
                        onChooseFolder = onChooseFolder,
                        onOpenFile = onOpenFile,
                        onOpenFolder = onOpenFolder,
                        onOpenFilesBrowser = onOpenFilesBrowser,
                        onForgetFolder = onForgetFolder,
                        filesTruncated = filesTruncated,
                        activeNote = activeNote,
                        onOpenNotes = onOpenNotes,
                        webShortcuts = webShortcuts,
                        onOpenWebShortcut = onOpenWebShortcut,
                        onManageWebShortcuts = onManageWebShortcuts,
                        onOpenClipboard = onOpenClipboard,
                        pinnedSnippetsCount = pinnedSnippetsCount,
                        recentClipsCount = clips.size,
                        setupStatus = setupStatus,
                        showSetupCard = showSetupCard,
                        setupDetail = ShellMode.setupCardDetail(onMonitor),
                        onOpenSetupGuide = onOpenSetupGuide,
                        tip = ShellMode.desktopTip(onMonitor),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Overview(
                        hardwareKeyboard = hardwareKeyboard,
                        loading = loading,
                        message = message,
                        showSetupCard = showSetupCard,
                        setupStatus = setupStatus,
                        setupDetail = ShellMode.setupCardDetail(onMonitor),
                        onOpenSetupGuide = onOpenSetupGuide,
                        query = query,
                        onQueryChange = onQueryChange,
                        visible = visible,
                        selectedIndex = selectedIndex,
                        showProfiles = showProfiles,
                        favoriteKeys = favoriteKeys,
                        onLaunch = onLaunch,
                        onFavorite = onFavorite,
                        onMenu = onMenu,
                        searchFocus = searchFocus,
                        wide = wide,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Taskbar(
                pinned = dockApps,
                recent = recentApps.filter { it.key in ShellMode.taskbarRecent(dockApps.map { app -> app.key }, recentApps.map { app -> app.key }) },
                overview = overview,
                short = short,
                compact = compact,
                onLaunch = onLaunch,
                onMenu = onMenu,
                onMove = onMoveFavorite,
                onToggleOverview = onToggleOverview,
                onOpenFilesBrowser = onOpenFilesBrowser,
                onOpenNotes = onOpenNotes,
                onCommands = onCommands
            )
        }
    }
}

@Composable
private fun UbuntuTopBar(
    dark: Boolean,
    wide: Boolean,
    compact: Boolean,
    short: Boolean,
    overview: Boolean,
    onMonitor: Boolean,
    screenMirroring: Boolean,
    onActivities: () -> Unit,
    onSettings: () -> Unit,
    onWorkspaces: () -> Unit,
    onRefresh: () -> Unit,
    onCommands: () -> Unit,
    onOpenFilesBrowser: () -> Unit,
    onOpenNotes: () -> Unit,
    onManageWebShortcuts: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onOpenHelp: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleMirroring: () -> Unit,
    onWifi: () -> Unit,
    onDisplaySettings: () -> Unit,
    onSound: () -> Unit,
    onBluetooth: () -> Unit,
    clips: List<String>,
    notes: List<PostedNote>,
    onUseClip: (String) -> Unit,
    onClearClips: () -> Unit,
    onOpenNote: (String) -> Unit,
    onDismissNote: (String) -> Unit
) {
    val now = rememberNow()
    val status = rememberSessionStatus()
    var menuOpen by remember { mutableStateOf(false) }
    val day = remember { DateTimeFormatter.ofPattern("MMM d") }
    val time = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val clock = if (wide) "${now.format(day)}  ${now.format(time)}" else now.format(time)
    val barMin = if (short) 40.dp else if (compact) 44.dp else 48.dp
    val displayModeLabel = when {
        screenMirroring -> "Mirroring"
        onMonitor -> "External monitor"
        else -> "Phone screen"
    }
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = barMin).background(TopBar),
        contentAlignment = Alignment.Center
    ) {
        if (wide) {
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Activities",
                    color = if (overview) AccentOnDark else Color.White,
                    fontWeight = if (overview) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onActivities)
                        .padding(horizontal = 16.dp)
                        .heightIn(min = barMin)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .semantics { contentDescription = "Activities" }
                )
                Text(
                    "Files",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onOpenFilesBrowser)
                        .padding(horizontal = 12.dp)
                        .heightIn(min = barMin)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .semantics { contentDescription = "Open Files browser" }
                )
                Text(
                    "Notes",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onOpenNotes)
                        .padding(horizontal = 12.dp)
                        .heightIn(min = barMin)
                        .wrapContentHeight(Alignment.CenterVertically)
                        .semantics { contentDescription = "Open Notes scratchpad" }
                )
            }
        } else {
            Text(
                if (compact) "Paulino" else "Paulino Desktop",
                color = Color.White,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp)
            )
        }
        Text(clock, color = Color.White, maxLines = 1, softWrap = false)
        Box(Modifier.align(Alignment.CenterEnd)) {
            val badgeCount = notes.size
            val statusText = statusLabel(status, detailed = wide) + if (badgeCount > 0) "  ·  $badgeCount" else ""
            Text(
                statusText,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { menuOpen = true }
                    .padding(horizontal = 16.dp)
                    .heightIn(min = barMin)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .semantics { contentDescription = "Control center" }
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.widthIn(min = 296.dp, max = 340.dp).desktopPointer()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            statusLabel(status, detailed = true),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            displayModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Wi-Fi", false, Modifier.weight(1f)) { menuOpen = false; onWifi() }
                        ControlTile("Bluetooth", false, Modifier.weight(1f)) { menuOpen = false; onBluetooth() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Display", false, Modifier.weight(1f)) { menuOpen = false; onDisplaySettings() }
                        ControlTile("Sound", false, Modifier.weight(1f)) { menuOpen = false; onSound() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile(if (dark) "Dark theme" else "Light theme", dark, Modifier.weight(1f)) {
                            menuOpen = false
                            onToggleTheme()
                        }
                        ControlTile("Mirroring", screenMirroring, Modifier.weight(1f)) {
                            menuOpen = false
                            onToggleMirroring()
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Files", false, Modifier.weight(1f)) { menuOpen = false; onOpenFilesBrowser() }
                        ControlTile("Notes", false, Modifier.weight(1f)) { menuOpen = false; onOpenNotes() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Web apps", false, Modifier.weight(1f)) { menuOpen = false; onManageWebShortcuts() }
                        ControlTile("Workspaces", false, Modifier.weight(1f)) { menuOpen = false; onWorkspaces() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Commands", false, Modifier.weight(1f)) { menuOpen = false; onCommands() }
                        ControlTile("Clipboard", false, Modifier.weight(1f)) { menuOpen = false; onOpenClipboard() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("Setup guide", false, Modifier.weight(1f)) { menuOpen = false; onOpenSetupGuide() }
                        ControlTile("Settings", false, Modifier.weight(1f)) { menuOpen = false; onSettings() }
                    }
                    MediaVolumeRow()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Refresh applications",
                            style = MaterialTheme.typography.labelLarge,
                            color = readableAccent(),
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { menuOpen = false; onRefresh() }
                                .padding(vertical = 2.dp)
                        )
                        Text(
                            "Help (F1)",
                            style = MaterialTheme.typography.labelLarge,
                            color = readableAccent(),
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { menuOpen = false; onOpenHelp() }
                                .padding(vertical = 2.dp)
                        )
                    }
                    if (clips.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Clipboard", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                color = readableAccent(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { menuOpen = false; onClearClips() }
                            )
                        }
                        clips.forEach { clip ->
                            Text(
                                clip,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { menuOpen = false; onUseClip(clip) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (notes.isNotEmpty()) {
                        Text("Notifications", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        notes.forEach { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { menuOpen = false; onOpenNote(note.key) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "${note.app}: ${note.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (note.clearable && PostedNotes.canDismiss) {
                                    Text(
                                        "Dismiss",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = readableAccent(),
                                        modifier = Modifier
                                            .pointerHoverIcon(PointerIcon.Hand)
                                            .clickable { onDismissNote(note.key) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .semantics { contentDescription = "Dismiss ${note.app} notification" }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaVolumeRow() {
    val context = LocalContext.current
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val maxVolume = remember(audio) { (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1) }
    var level by remember(audio) {
        mutableStateOf(audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0)
    }
    val pct = ((level * 100f) / maxVolume).toInt().coerceIn(0, 100)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Media volume", style = MaterialTheme.typography.labelMedium)
            Text("$pct%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = level.toFloat(),
            onValueChange = { next ->
                val target = next.toInt().coerceIn(0, maxVolume)
                level = target
                try {
                    audio?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                } catch (_: SecurityException) {
                    // Do Not Disturb policies on some phones may block programmatic volume changes.
                }
            },
            valueRange = 0f..maxVolume.toFloat()
        )
    }
}

@Composable
private fun ControlTile(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun Taskbar(
    pinned: List<LaunchableApp>,
    recent: List<LaunchableApp>,
    overview: Boolean,
    short: Boolean,
    compact: Boolean,
    onLaunch: (LaunchableApp) -> Unit,
    onMenu: (LaunchableApp) -> Unit,
    onMove: (LaunchableApp, Int) -> Unit,
    onToggleOverview: () -> Unit,
    onOpenFilesBrowser: () -> Unit,
    onOpenNotes: () -> Unit,
    onCommands: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = if (short) 4.dp else 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = DockColor,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(if (short) 58.dp else 76.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShowAppsButton(active = overview, onClick = onToggleOverview)
            TaskbarDivider()
            LazyRow(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(pinned, key = { "pin:${it.key}" }) { app ->
                    TaskbarIcon(app, short, compact, pinned = true, onLaunch = { onLaunch(app) }, onMenu = { onMenu(app) }, onMove = { onMove(app, it) })
                }
                if (recent.isNotEmpty()) {
                    item(key = "recent-divider") { TaskbarDivider() }
                    items(recent, key = { "recent:${it.key}" }) { app ->
                        TaskbarIcon(app, short, compact, pinned = false, onLaunch = { onLaunch(app) }, onMenu = { onMenu(app) }, onMove = null)
                    }
                }
                if (ShellMode.showDockPinHint(pinned.isEmpty(), compact)) {
                    item(key = "pin-hint") {
                        Text(
                            ShellMode.dockPinHint(),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
            if (!compact) {
                TaskbarDivider()
                TaskbarUtilityButton("Files", "Open Files (Ctrl+E)", short, onOpenFilesBrowser)
                TaskbarUtilityButton("Notes", "Open Notes (Ctrl+N)", short, onOpenNotes)
                TaskbarUtilityButton("Search", "Open Command Palette (Ctrl+Space)", short, onCommands)
            }
        }
    }
}

@Composable
private fun TaskbarUtilityButton(label: String, description: String, short: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White.copy(alpha = 0.92f),
        style = if (short) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (short) 6.dp else 10.dp)
            .semantics { contentDescription = description }
    )
}

@Composable
private fun TaskbarDivider() {
    Box(Modifier.padding(horizontal = 8.dp).size(width = 1.dp, height = 28.dp).background(Color.White.copy(alpha = 0.28f)))
}

@Composable
private fun TaskbarIcon(
    app: LaunchableApp,
    short: Boolean,
    compact: Boolean,
    pinned: Boolean,
    onLaunch: () -> Unit,
    onMenu: () -> Unit,
    onMove: ((Int) -> Unit)?
) {
    var accum = 0f
    Column(
        modifier = Modifier
            .width(68.dp)
            .onSecondaryClick(onMenu)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(if (onMove == null) Modifier else Modifier.pointerInput(app.key) {
                detectDragGesturesAfterLongPress(
                    onDragEnd = { accum = 0f },
                    onDragCancel = { accum = 0f },
                    onDrag = { change, drag ->
                        change.consume()
                        accum += drag.x
                        val step = 56.dp.toPx()
                        when {
                            accum >= step -> { onMove?.invoke(1); accum = 0f }
                            accum <= -step -> { onMove?.invoke(-1); accum = 0f }
                        }
                    }
                )
            })
            .clickable(onClick = onLaunch)
            .padding(vertical = if (short) 1.dp else 4.dp)
            .semantics {
                contentDescription = if (pinned) "Launch ${app.label}. Pinned. Hold and drag to reorder." else "Launch ${app.label}. Opened recently."
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(app, if (short) 28.dp else 36.dp)
        if (!compact) {
            Text(app.label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        }
        Box(Modifier.padding(top = 3.dp).size(width = 16.dp, height = 3.dp).background(if (pinned) Orange else Color.Transparent, RoundedCornerShape(2.dp)))
    }
}

@Composable
private fun ShowAppsButton(active: Boolean, onClick: () -> Unit) {
    val color = if (active) AccentOnDark else Color.White
    Column(
        modifier = Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { contentDescription = "Show applications" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(Modifier.size(22.dp)) {
            val gap = size.width / 3f
            val radius = size.minDimension * 0.09f
            for (row in 0..2) {
                for (col in 0..2) {
                    drawCircle(color, radius, Offset(gap * col + gap / 2f, gap * row + gap / 2f))
                }
            }
        }
        Text("Apps", color = color, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun DesktopStage(
    dark: Boolean,
    short: Boolean,
    loading: Boolean,
    message: String?,
    dockEmpty: Boolean,
    recentApps: List<LaunchableApp>,
    workspaces: List<WorkspaceProfile>,
    shortcutSlots: List<String?>,
    onLaunch: (LaunchableApp) -> Unit,
    onMenu: (LaunchableApp) -> Unit,
    onOpenWorkspace: (WorkspaceProfile) -> Unit,
    onEditWorkspaces: () -> Unit,
    nanoStatus: String?,
    suggestion: WorkspaceProfile?,
    onOpenSuggestion: () -> Unit,
    onTryNano: () -> Unit,
    folderName: String?,
    files: List<FolderEntry>,
    onChooseFolder: () -> Unit,
    onOpenFile: (FolderEntry) -> Unit,
    onOpenFolder: () -> Unit,
    onOpenFilesBrowser: () -> Unit,
    onForgetFolder: () -> Unit,
    filesTruncated: Boolean,
    activeNote: ScratchNote,
    onOpenNotes: () -> Unit,
    webShortcuts: List<WebShortcut>,
    onOpenWebShortcut: (WebShortcut) -> Unit,
    onManageWebShortcuts: () -> Unit,
    onOpenClipboard: () -> Unit,
    pinnedSnippetsCount: Int,
    recentClipsCount: Int,
    setupStatus: LaptopSetupStatus?,
    showSetupCard: Boolean,
    setupDetail: String,
    onOpenSetupGuide: () -> Unit,
    tip: String,
    modifier: Modifier
) {
    val ink = argb(if (dark) 0xFFFFFF else 0x141210)
    val muted = argb(if (dark) 0xFFFFFF else 0x241F1C)
    val now = rememberNow()
    val time = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val date = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d") }

    @Composable
    fun PrimaryColumn(colModifier: Modifier) {
        Column(colModifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(now.format(time), color = ink, fontSize = if (short) 44.sp else 52.sp, fontWeight = FontWeight.Medium, lineHeight = if (short) 48.sp else 56.sp)
                Text(now.format(date), color = muted, style = MaterialTheme.typography.titleLarge)
            }
            Text(tip, color = muted, style = MaterialTheme.typography.bodyMedium)
            nanoStatus?.let {
                Text(
                    "$it  Try again",
                    color = ink,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onTryNano)
                )
            }
            suggestion?.let { profile ->
                Surface(
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenSuggestion),
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 8.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Gemini Nano suggests ${profile.name}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Open", color = readableAccent(), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (dockEmpty) {
                Text(ShellMode.emptyDockTip(), color = muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (loading) Text("Loading applications…", color = ink, style = MaterialTheme.typography.bodyLarge)
            StatusLine(message, ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Workspaces", color = ink, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Edit",
                    color = ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onEditWorkspaces).padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(workspaces, key = { it.id }) { profile ->
                    WorkspaceCard(profile, ShellMode.shortcutLabel(profile.id, shortcutSlots, workspaces), onClick = { if (profile.appKeys.isEmpty()) onEditWorkspaces() else onOpenWorkspace(profile) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Web apps", color = ink, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (webShortcuts.isEmpty()) "Add" else "Manage",
                    color = ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onManageWebShortcuts).padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (webShortcuts.isEmpty()) {
                Text(
                    "Pin Docs, Mail, or study sites here — zero storage needed.",
                    color = muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onManageWebShortcuts)
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    webShortcuts.forEach { shortcut ->
                        WebShortcutChip(dark, shortcut, onClick = { onOpenWebShortcut(shortcut) })
                    }
                }
            }
            Text("Recent", color = ink, style = MaterialTheme.typography.titleLarge)
            if (recentApps.isEmpty()) {
                Text("Applications you open show up here.", color = muted, style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentApps, key = { it.key }) { app ->
                        Column(
                            modifier = Modifier
                                .width(96.dp)
                                .onSecondaryClick { onMenu(app) }
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onLaunch(app) }
                                .padding(6.dp)
                                .semantics { contentDescription = "Launch ${app.label}" },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIcon(app, 48.dp)
                            Text(app.label, color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SidePanelColumn(colModifier: Modifier) {
        val cardColor = if (dark) argb(0x1B1218, 0.88f) else Color.White.copy(alpha = 0.92f)
        val cardInk = if (dark) Color.White else argb(0x141210)
        val cardMuted = if (dark) argb(0xD2C6CB) else argb(0x5E5653)
        Column(colModifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = cardColor, shadowElevation = 6.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Files", color = cardInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (folderName != null) {
                                Text(
                                    "Browse",
                                    color = readableAccent(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenFilesBrowser)
                                )
                                Text(
                                    "Open",
                                    color = cardInk,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenFolder)
                                )
                                Text(
                                    "Forget",
                                    color = cardMuted,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onForgetFolder)
                                )
                            } else {
                                Text(
                                    "Choose folder",
                                    color = readableAccent(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onChooseFolder)
                                )
                            }
                        }
                    }
                    if (folderName == null) {
                        Text(
                            "Connect Documents or Downloads to browse subfolders, open PDFs, and save notes.",
                            color = cardMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onChooseFolder)
                        )
                    } else {
                        Text(folderName, color = cardMuted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (files.isEmpty() && !filesTruncated) Text("This folder is empty.", color = cardMuted, style = MaterialTheme.typography.bodySmall)
                        val visibleFiles = files.take(ShellMode.FOLDER_VISIBLE)
                        visibleFiles.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onOpenFile(entry) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (entry.folder) "${entry.name}/" else entry.name,
                                    color = cardInk,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (entry.folder) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                FileFormatting.size(entry.sizeBytes)?.takeIf { !entry.folder }?.let { sz ->
                                    Text(sz, color = cardMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                        ShellMode.folderOverflow(visibleFiles.size, files.size, filesTruncated)?.let { overflow ->
                            Text(
                                overflow,
                                color = cardMuted,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenFilesBrowser)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenNotes),
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                shadowElevation = 6.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notes", color = cardInk, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Ctrl+N", color = readableAccent(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        activeNote.title.ifBlank { "Quick note" },
                        color = cardInk,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        ScratchpadPolicy.snippet(activeNote.body),
                        color = cardMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenClipboard),
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                shadowElevation = 6.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Clipboard & Snippets", color = cardInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$pinnedSnippetsCount pinned · $recentClipsCount recent",
                            color = cardMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text("Ctrl+Shift+V", color = readableAccent(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            if (showSetupCard && setupStatus != null && !setupStatus.allDone) {
                Surface(
                    modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenSetupGuide),
                    shape = RoundedCornerShape(16.dp),
                    color = cardColor,
                    shadowElevation = 6.dp
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Laptop setup", color = cardInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(setupStatus.progressLabel(), color = readableAccent(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            setupDetail,
                            color = cardMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.desktopScrim(dark)) {
        val twoColumn = maxWidth >= 840.dp && !short
        val padTop = if (short) 12.dp else 22.dp
        val padBottom = if (short) 10.dp else 16.dp
        if (twoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 32.dp, end = 32.dp, top = padTop, bottom = padBottom),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.Top
            ) {
                PrimaryColumn(Modifier.weight(1.2f))
                SidePanelColumn(Modifier.weight(0.8f))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = padTop, bottom = padBottom),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                PrimaryColumn(Modifier.fillMaxWidth())
                SidePanelColumn(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun WebShortcutChip(dark: Boolean, shortcut: WebShortcut, onClick: () -> Unit) {
    val cardColor = if (dark) argb(0x1B1218) else Color.White
    val cardInk = if (dark) Color.White else argb(0x141210)
    val cardMuted = if (dark) argb(0xD2C6CB) else argb(0x5E5653)
    Surface(
        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cardColor,
        shadowElevation = 6.dp
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(shortcut.title, color = cardInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(WebShortcutPolicy.hostLabel(shortcut.url), color = cardMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkspaceCard(profile: WorkspaceProfile, shortcut: String?, onClick: () -> Unit) {
    val count = when (profile.appKeys.size) {
        0 -> "No apps yet"
        1 -> "1 app"
        else -> "${profile.appKeys.size} apps"
    }
    val subtitle = if (shortcut == null) count else "$shortcut · $count"
    val onDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    val cardInk = if (onDark) Color.White else argb(0x141210)
    Surface(
        modifier = Modifier.width(196.dp).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (onDark) argb(0x1B1218) else Color.White,
        shadowElevation = 8.dp,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(profile.name, color = cardInk, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = cardInk, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (profile.appKeys.isEmpty()) "Add apps" else "Open", color = cardInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Overview(
    hardwareKeyboard: Boolean,
    loading: Boolean,
    message: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    visible: List<LaunchableApp>,
    selectedIndex: Int,
    showProfiles: Boolean,
    favoriteKeys: Set<String>,
    onLaunch: (LaunchableApp) -> Unit,
    onFavorite: (LaunchableApp) -> Unit,
    onMenu: (LaunchableApp) -> Unit,
    searchFocus: FocusRequester,
    wide: Boolean,
    showSetupCard: Boolean = false,
    setupStatus: LaptopSetupStatus? = null,
    setupDetail: String = "",
    onOpenSetupGuide: () -> Unit = {},
    modifier: Modifier
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    LaunchedEffect(selectedIndex, query, visible.size, wide) {
        if (visible.isEmpty()) return@LaunchedEffect
        val index = selectedIndex.coerceIn(0, visible.lastIndex)
        if (wide) gridState.animateScrollToItem(index) else listState.animateScrollToItem(index)
    }
    val panelColor = MaterialTheme.colorScheme.surface.copy(alpha = if (wide) 0.9f else 1f)
    Surface(
        modifier = modifier.padding(if (wide) 12.dp else 0.dp),
        shape = RoundedCornerShape(if (wide) 18.dp else 0.dp),
        color = panelColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.fillMaxSize().padding(if (wide) 16.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { onQueryChange(it) },
                placeholder = { Text(if (hardwareKeyboard) "Type to search" else "Search applications") },
                readOnly = hardwareKeyboard,
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { visible.getOrNull(selectedIndex)?.let(onLaunch) }),
                trailingIcon = if (query.isEmpty()) null else {
                    {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.semantics { contentDescription = "Clear search" }) {
                            Text("✕")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus)
            )
            if (loading) Text("Loading applications…", color = MaterialTheme.colorScheme.onSurface)
            StatusLine(message, MaterialTheme.colorScheme.onSurface)
            if (showSetupCard && setupStatus != null && !setupStatus.allDone) {
                Surface(
                    modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onOpenSetupGuide),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Laptop setup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(setupStatus.progressLabel(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Text(setupDetail, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(
                if (wide) "${visible.size} applications  ·  Pin adds one to the taskbar" else "${visible.size} applications",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
            if (!loading && visible.isEmpty()) Text("No matching applications", color = MaterialTheme.colorScheme.onSurface)
            val duplicateLabels = visible.groupingBy { it.label.lowercase() }.eachCount().filter { it.value > 1 }.keys
            if (wide) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(128.dp),
                    state = gridState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(visible, key = { _, app -> app.key }) { index, app ->
                        val packageHint = if (app.label.lowercase() in duplicateLabels) AppLabels.packageHint(app.component.packageName) else null
                        AppCard(app, index == selectedIndex, showProfiles, app.key in favoriteKeys, grid = true, packageHint = packageHint, onLaunch = { onLaunch(app) }, onFavorite = { onFavorite(app) }, onMenu = { onMenu(app) })
                    }
                }
            } else {
                LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    itemsIndexed(visible, key = { _, app -> app.key }) { index, app ->
                        val packageHint = if (app.label.lowercase() in duplicateLabels) AppLabels.packageHint(app.component.packageName) else null
                        AppCard(app, index == selectedIndex, showProfiles, app.key in favoriteKeys, grid = false, packageHint = packageHint, onLaunch = { onLaunch(app) }, onFavorite = { onFavorite(app) }, onMenu = { onMenu(app) })
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(message: String?, ink: Color) {
    message?.let {
        Text(it, color = if (it.startsWith("Could not")) MaterialTheme.colorScheme.error else ink)
    }
}

@Composable
private fun AppIcon(app: LaunchableApp, size: Dp) {
    val loader = IconSource.loader
    val icon by produceState<ImageBitmap?>(loader?.peek(app), app.key, app.iconStamp) {
        if (value == null && loader != null) value = loader.load(app)
    }
    if (icon != null) {
        Image(icon!!, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(argb(0x5E2750)), contentAlignment = Alignment.Center) {
            Text(app.label.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AppCard(
    app: LaunchableApp,
    selected: Boolean,
    showProfile: Boolean,
    favorite: Boolean,
    grid: Boolean,
    packageHint: String? = null,
    onLaunch: () -> Unit,
    onFavorite: () -> Unit,
    onMenu: () -> Unit
) {
    val interaction = remember(app.key) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val textInk = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val subInk = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = Modifier.fillMaxWidth().onSecondaryClick(onMenu),
        shape = RoundedCornerShape(if (grid) 14.dp else 10.dp),
        color = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            hovered -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        },
        contentColor = textInk
    ) {
        if (grid) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null, onClick = onLaunch)) {
                    AppIcon(app, 48.dp)
                }
                Text(
                    app.label,
                    color = textInk,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null, onClick = onLaunch)
                )
                AppLabels.rowDetail(showProfile, app.profileLabel, app.component.packageName, packageHint != null)?.let { detail ->
                    Text(detail, color = subInk, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                Text(
                    if (favorite) "Pinned" else "Pin",
                    color = readableAccent(),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onFavorite)
                        .semantics { contentDescription = if (favorite) "Unpin ${app.label}" else "Pin ${app.label} to the taskbar" }
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null, onClick = onLaunch).padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(app, 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, color = textInk, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        AppLabels.rowDetail(showProfile, app.profileLabel, app.component.packageName, packageHint != null)?.let { detail ->
                            Text(detail, color = subInk, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                IconButton(
                    onClick = onFavorite,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).semantics {
                        contentDescription = if (favorite) "Unpin ${app.label} from the taskbar" else "Pin ${app.label} to the taskbar"
                    }
                ) { Text(if (favorite) "★" else "☆", color = if (favorite) readableAccent() else textInk) }
            }
        }
    }
}

@Composable
private fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) }
    val visible = AppVisibility.started
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        while (true) {
            delay(Ticker.millisToNextMinute(System.currentTimeMillis()))
            now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        }
    }
    return now
}

@Composable
private fun rememberSessionStatus(): SessionStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readSessionStatus(context)) }
    val visible = AppVisibility.started
    // No timer: the system tells us when the battery level or the default network changes, and only while the app is visible.
    DisposableEffect(visible) {
        if (!visible) return@DisposableEffect onDispose { }
        status = readSessionStatus(context)
        val battery = object : BroadcastReceiver() {
            override fun onReceive(received: Context, intent: Intent) {
                status = readSessionStatus(context)
            }
        }
        val network = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                status = readSessionStatus(context)
            }

            override fun onLost(network: Network) {
                status = readSessionStatus(context).copy(transport = "Offline")
            }
        }
        val manager = context.getSystemService(ConnectivityManager::class.java)
        var batteryRegistered = false
        var networkRegistered = false
        try {
            context.registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryRegistered = true
        } catch (_: RuntimeException) {
            // The battery percent stays at the last value read.
        }
        try {
            manager?.registerDefaultNetworkCallback(network, Handler(Looper.getMainLooper()))
            networkRegistered = true
        } catch (_: RuntimeException) {
            // The network label stays at the last value read.
        }
        onDispose {
            if (batteryRegistered) context.unregisterReceiver(battery)
            if (networkRegistered) manager?.unregisterNetworkCallback(network)
        }
    }
    return status
}

private data class SessionStatus(val batteryPercent: Int?, val charging: Boolean, val transport: String)

private fun readSessionStatus(context: Context): SessionStatus {
    val battery = try {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: RuntimeException) {
        null
    }
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) (level * 100) / scale else null
    val batteryStatus = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING || batteryStatus == BatteryManager.BATTERY_STATUS_FULL
    val transport = try {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager?.activeNetwork?.let { manager.getNetworkCapabilities(it) }
        when {
            capabilities == null -> "Offline"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }
    } catch (_: RuntimeException) {
        "Offline"
    }
    return SessionStatus(percent, charging, transport)
}

private fun statusLabel(status: SessionStatus, detailed: Boolean): String {
    val battery = status.batteryPercent?.let { percent ->
        if (detailed && status.charging) "$percent% charging" else "$percent%"
    }
    return if (detailed) listOfNotNull(status.transport, battery).joinToString("  ·  ") else battery ?: status.transport
}

@Composable
private fun readableAccent(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.45f) argb(0x8A2E0C) else AccentOnDark

private fun Modifier.desktopScrim(dark: Boolean): Modifier = drawWithCache {
    val veil = if (dark) argb(0x12040C) else argb(0xF7F4F1)
    val brush = Brush.horizontalGradient(
        listOf(veil.copy(alpha = 0.88f), veil.copy(alpha = 0.72f), Color.Transparent),
        endX = size.width * 0.92f
    )
    onDrawBehind { drawRect(brush) }
}

/** Drawn inside this window only. The Android/Pixel system wallpaper is never read or changed. */
private fun Modifier.ubuntuWallpaper(dark: Boolean, wallpaper: DesktopWallpaper): Modifier = drawWithCache {
    val palette = WallpaperPalettes.of(wallpaper, dark)
    val colors = palette.gradient.map { argb(it) }
    val brush = Brush.linearGradient(colors, Offset.Zero, Offset(size.width, size.height))
    val orange = argb(palette.glowTop, if (dark) 0.28f else 0.18f)
    val purple = argb(palette.glowBottom, if (dark) 0.45f else 0.16f)
    onDrawBehind {
        drawRect(brush)
        drawCircle(orange, size.minDimension * 0.42f, Offset(size.width * 0.84f, size.height * 0.06f))
        drawCircle(purple, size.minDimension * 0.55f, Offset(size.width * 0.05f, size.height * 0.95f))
    }
}

private fun argb(rgb: Int, alpha: Float = 1f) = Color(
    red = ((rgb shr 16) and 0xFF) / 255f,
    green = ((rgb shr 8) and 0xFF) / 255f,
    blue = (rgb and 0xFF) / 255f,
    alpha = alpha
)

private fun Modifier.onSecondaryClick(onClick: () -> Unit): Modifier = pointerInput(onClick) {
    awaitPointerEventScope {
        var wasSecondary = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val secondary = event.buttons.isSecondaryPressed
            if (secondary && !wasSecondary) {
                event.changes.forEach { it.consume() }
                onClick()
            }
            wasSecondary = secondary
        }
    }
}

/**
 * Ctrl+Tab app switcher. Drawn inside PD's own window (not a Dialog, not an overlay over other apps) so PD's
 * existing key handling keeps receiving Tab and the Ctrl release. Lists only apps PD opened this session.
 */
@Composable
fun SessionSwitcherPanel(
    apps: List<LaunchableApp>,
    selectedIndex: Int,
    onSwitch: (LaunchableApp) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(argb(0x000000, 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(argb(0x2A2A2A, 0.96f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(SessionSwitcher.TITLE, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (apps.isEmpty()) {
                Text(SessionSwitcher.EMPTY, color = argb(0xCCCCCC), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.forEachIndexed { index, app ->
                        val selected = index == selectedIndex
                        Column(
                            modifier = Modifier
                                .width(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) argb(0xFFFFFF, 0.14f) else Color.Transparent)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onSwitch(app) }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                                .semantics { contentDescription = SessionSwitcher.tileDescription(app.label, selected) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIcon(app, 48.dp)
                            Text(
                                app.label,
                                color = if (selected) AccentOnDark else Color.White,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Box(Modifier.padding(top = 4.dp).size(width = 20.dp, height = 3.dp).background(if (selected) Orange else Color.Transparent, RoundedCornerShape(2.dp)))
                        }
                    }
                }
                Text(SessionSwitcher.NOTE, color = argb(0xCCCCCC), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Text(SessionSwitcher.KEY_HINT, color = argb(0x9A9A9A), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}
