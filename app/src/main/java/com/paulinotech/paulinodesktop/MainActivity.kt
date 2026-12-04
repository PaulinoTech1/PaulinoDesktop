package com.paulinotech.paulinodesktop

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.SearchManager
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.Settings
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.view.KeyEvent
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import android.content.pm.ActivityInfo
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.google.mlkit.common.MlKit
import java.util.UUID

private const val DISPLAY_SETTLE_MS = 1_000L

class MainActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var launcherApps: LauncherApps
    private lateinit var favoriteRepository: FavoriteRepository
    private lateinit var recentRepository: RecentRepository
    private lateinit var shortcutRepository: ShortcutRepository
    private lateinit var workspaceRepository: WorkspaceRepository
    private lateinit var appearanceRepository: AppearanceRepository
    private lateinit var sessionStore: SessionStore
    private var apps by mutableStateOf<List<LaunchableApp>>(emptyList())
    private var favoriteKeys by mutableStateOf<List<String>>(emptyList())
    private var recentKeys by mutableStateOf<List<String>>(emptyList())
    private var shortcutSlots by mutableStateOf<List<String?>>(listOf(null, null, null))
    private var workspaceLaunchJob: Job? = null
    private var workspaceProfiles by mutableStateOf(WorkspaceCodec.defaults)
    private var workspaceOpen by mutableStateOf(false)
    private var settingsOpen by mutableStateOf(false)
    private var themeMode by mutableStateOf(ThemeMode.DARK)
    private var wallpaper by mutableStateOf(DesktopWallpaper.AUBERGINE)
    private var accessOfferOpen by mutableStateOf(false)
    private lateinit var onboarding: OnboardingRepository
    private var overviewOpen by mutableStateOf(false)
    private var wideLayout by mutableStateOf(false)
    private var selectedWorkspaceId by mutableStateOf<String?>(null)
    private var loading by mutableStateOf(true)
    private var message by mutableStateOf<String?>(null)
    private var query by mutableStateOf("")
    private var selectedIndex by mutableStateOf(0)
    private var paletteOpen by mutableStateOf(false)
    private var paletteQuery by mutableStateOf("")
    private var paletteIndex by mutableStateOf(0)
    private var switcherOpen by mutableStateOf(false)
    private var switcherIndex by androidx.compose.runtime.mutableIntStateOf(0)
    // True when Ctrl+Tab opened the switcher, so releasing Ctrl switches. Not set when opened from Commands.
    private var switcherFromKeyboard = false
    private var fullscreenNoteShown = false
    private val nano = NanoClient()
    private val mlKitGate = MlKitInitGate()
    private val mlKitLock = Mutex()
    private var nanoEnabled by mutableStateOf(false)
    private var nanoPrepareJob: Job? = null
    private var screenMirroring by mutableStateOf(false)
    private var tierChoice by mutableStateOf(TierChoice.AUTO)
    private val detectedTier by lazy { TierClassifier.classify(HardwareReader.readSpecs(applicationContext)) }
    private var prefsLoaded = false
    // Set only when the desktop starts on the phone with a monitor attached; cleared once the move or the stay is decided.
    private var holdForMonitor by mutableStateOf(false)
    private var hardware by mutableStateOf<HardwareSnapshot?>(null)
    private val catalogCache = ConcurrentHashMap<String, CachedApp>()
    @Volatile private var iconSources: Map<String, android.content.pm.LauncherActivityInfo> = emptyMap()
    private val iconPx by lazy { ResourceBudget.iconPx(resources.displayMetrics.density) }
    private val iconLoader = IconLoader(::decodeIcon)
    private var nanoMatch by mutableStateOf<NanoMatch?>(null)
    private var nanoBusy by mutableStateOf(false)
    private var nanoJob: Job? = null
    private var runNanoWhenReady = false
    private var suggestionKey: String? = null
    private var workspaceSuggestion by mutableStateOf<WorkspaceProfile?>(null)
    private var menuApp by mutableStateOf<LaunchableApp?>(null)
    private var rememberedDisplayId by mutableStateOf<Int?>(null)
    private var connectedDisplays by mutableStateOf<Set<Int>>(emptySet())
    private var externalMissing = false
    private var sessionOn by mutableStateOf(false)
    private var sessionBlocked by mutableStateOf(false)
    private var folderUri by mutableStateOf<String?>(null)
    private var folderName by mutableStateOf<String?>(null)
    private var files by mutableStateOf<List<FolderEntry>>(emptyList())
    private var filesTruncated by mutableStateOf(false)
    private var clips by mutableStateOf<List<String>>(emptyList())
    private val clipBuffer = ClipBuffer()
    private var pendingWorkspace by mutableStateOf<Int?>(null)
    private val mainHandler = Handler(Looper.getMainLooper())
    // Android's desktop mode can put a window back on a monitor that was unplugged and plugged in again. The move check
    // waits a moment after a display appears so it sees where Android left this window and does not race that restore.
    private val deferredScan = Runnable { scanDisplays() }
    private val releaseHold = Runnable { holdForMonitor = false }
    // One check after a phone-launcher tap settles. If the desktop stayed on the monitor, the tap needs nothing more.
    private val launcherSettle = Runnable {
        scanDisplays()
        if (currentDisplayId() != Display.DEFAULT_DISPLAY) DisplayHandoff.launcherAsked = false
    }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            scanDisplays(allowMove = false)
            mainHandler.removeCallbacks(deferredScan)
            mainHandler.postDelayed(deferredScan, DISPLAY_SETTLE_MS)
        }
        override fun onDisplayRemoved(displayId: Int) = scanDisplays()
        override fun onDisplayChanged(displayId: Int) = Unit
    }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        clips = clipBuffer.add(clipboardText())
    }
    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            message = "Could not keep access to that folder."
            return@registerForActivityResult
        }
        val name = folderLabel(uri)
        scope.launch {
            try {
                sessionStore.setFolder(uri.toString(), name)
            } catch (error: RuntimeException) {
                message = "Could not save the folder: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }
    private val notifyPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch { sessionStore.setSession(true) }
        else message = "The session notification stays off until notifications are allowed."
    }
    // These are created once, so the desktop tree sees the same callback objects on every recomposition and can be skipped.
    private val stableQueryChange: (String) -> Unit = { query = it; selectedIndex = 0 }
    private val stableToggleOverview: () -> Unit = { toggleOverview() }
    private val stableFavorite: (LaunchableApp) -> Unit = { toggleFavorite(it) }
    private val stableMoveFavorite: (LaunchableApp, Int) -> Unit = { app, delta -> moveFavorite(app, delta) }
    private val stableOpenWorkspace: (WorkspaceProfile) -> Unit = { profile ->
        selectedWorkspaceId = profile.id
        if (profile.appKeys.isEmpty()) workspaceOpen = true
        else launchWorkspace(profile)
    }
    private val stableEditWorkspaces: () -> Unit = { workspaceOpen = true }
    private val stableSettings: () -> Unit = { settingsOpen = true }
    private val stableRefresh: () -> Unit = { refresh() }
    private val stableCommands: () -> Unit = { paletteOpen = true; updatePaletteQuery("") }
    private val stableOpenSuggestion: () -> Unit = { workspaceSuggestion?.let(::launchWorkspace) }
    private val stableTryNano: () -> Unit = { prepareNano(restart = true) }
    private val stableChooseFolder: () -> Unit = { folderPicker.launch(null) }
    private val stableOpenFile: (FolderEntry) -> Unit = { openFile(it) }
    private val stableOpenFolder: () -> Unit = { openFolder() }
    private val stableForgetFolder: () -> Unit = { forgetFolder() }
    private val stableWifi: () -> Unit = { openSettingsPanel(Settings.ACTION_WIFI_SETTINGS) }
    private val stableDisplaySettings: () -> Unit = { openSettingsPanel(Settings.ACTION_DISPLAY_SETTINGS) }
    private val stableSound: () -> Unit = { openSettingsPanel(Settings.ACTION_SOUND_SETTINGS) }
    private val stableBluetooth: () -> Unit = { openSettingsPanel(Settings.ACTION_BLUETOOTH_SETTINGS) }
    private val stableDismissNote: (String) -> Unit = { PostedNotes.dismiss(it) }
    private val stableUseClip: (String) -> Unit = { useClip(it) }
    private val stableClearClips: () -> Unit = { clearClips() }
    private val stableOpenNote: (String) -> Unit = { PostedNotes.open(it) }
    private val searchFocus = FocusRequester()
    private val paletteFocus = FocusRequester()
    private var generation = 0
    private var refreshJob: Job? = null
    private var orientationRequested: Int? = null
    private var sessionNames: List<String>? = null

    private val changes = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshSoon()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshSoon()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refreshSoon()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshSoon()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshSoon()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            query = it.getString("query").orEmpty()
            selectedIndex = it.getInt("selectedIndex")
            overviewOpen = it.getBoolean("overviewOpen")
            settingsOpen = it.getBoolean("settingsOpen")
        }
        if (hardwareKeyboard()) {
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
        }
        IconSource.loader = iconLoader
        window.decorView.setBackgroundColor(0xFF2C001E.toInt())
        launcherApps = getSystemService(LauncherApps::class.java)
        favoriteRepository = FavoriteRepository(applicationContext)
        recentRepository = RecentRepository(applicationContext)
        shortcutRepository = ShortcutRepository(applicationContext)
        workspaceRepository = WorkspaceRepository(applicationContext)
        appearanceRepository = AppearanceRepository(applicationContext)
        onboarding = OnboardingRepository(applicationContext)
        sessionStore = SessionStore(applicationContext)
        // The hardware scan comes first. ML Kit is initialized only after it, and only if on-device AI is turned on.
        scope.launch {
            withContext(Dispatchers.Default) { detectedTier.name }
            mlKitGate.scanFinished()
            if (nanoEnabled) prepareNano(restart = true)
        }
        scope.launch {
            try {
                favoriteRepository.favorites.collect { favoriteKeys = it }
            } catch (error: RuntimeException) {
                message = "Could not load favorites: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                recentRepository.recents.collect { recentKeys = it }
            } catch (error: RuntimeException) {
                message = "Could not load recent apps: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                shortcutRepository.slots.collect {
                    shortcutSlots = it
                    launchPendingWorkspace()
                    syncSessionNotification()
                }
            } catch (error: RuntimeException) {
                message = "Could not load shortcuts: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                workspaceRepository.profiles.collect {
                    workspaceProfiles = it
                    launchPendingWorkspace()
                    syncSessionNotification()
                }
            } catch (error: RuntimeException) {
                message = "Could not load workspaces: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                appearanceRepository.themeMode.collect { themeMode = it }
            } catch (error: RuntimeException) {
                message = "Could not load appearance: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                appearanceRepository.wallpaper.collect { wallpaper = it }
            } catch (error: RuntimeException) {
                message = "Could not load appearance: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        // First run only: offer notification access once. Nothing is granted or turned on here.
        if (savedInstanceState == null) scope.launch {
            try {
                val offered = onboarding.accessOffered.first()
                if (Onboarding.shouldOfferAccess(offered, notificationAccessAllowed())) accessOfferOpen = true
            } catch (_: RuntimeException) {
                // Without the flag, no prompt is shown; Settings still has the button.
            }
        }
        scope.launch {
            try {
                sessionStore.prefs.collect { prefs ->
                    rememberedDisplayId = prefs.displayId
                    sessionOn = prefs.sessionOn
                    applyNanoEnabled(prefs.nanoEnabled)
                    val mirrorChanged = screenMirroring != prefs.screenMirroring
                    applyScreenMirroring(prefs.screenMirroring)
                    applyTierChoice(prefs.tierChoice)
                    if (!prefsLoaded || mirrorChanged) {
                        prefsLoaded = true
                        scanDisplays()
                    }
                    val changed = folderUri != prefs.folderUri
                    folderUri = prefs.folderUri
                    folderName = prefs.folderName
                    if (changed) reloadFiles()
                    syncSessionNotification()
                }
            } catch (error: RuntimeException) {
                holdForMonitor = false
                message = "Could not load the session: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        consumeSessionIntent(intent)
        if (savedInstanceState == null) noteLauncherTap(intent)
        holdForMonitor = DisplayTarget.holdOnPhone(currentDisplayId(), connectedMonitorId(), DisplayHandoff.movedTo, DisplayHandoff.launcherAsked)
        setContent {
            // The window background (set above) shows while the desktop may still move to the monitor.
            if (holdForMonitor) return@setContent
            val dark = themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
            val colors = remember(dark) { if (dark) darkColorScheme(
                    primary = Color(0xFFE95420),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF5C2D24),
                    onPrimaryContainer = Color(0xFFFFF3EC),
                    secondary = Color(0xFFE7B5A6),
                    secondaryContainer = Color(0xFF3C2824),
                    background = Color(0xFF1A0A12),
                    surface = Color(0xFF24141C),
                    onSurface = Color(0xFFF6F5F4),
                    onSurfaceVariant = Color(0xFFD2C6CB)
                ) else lightColorScheme(
                    primary = Color(0xFFE95420),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFDBCC),
                    onPrimaryContainer = Color(0xFF3D1208),
                    secondary = Color(0xFF77216F),
                    secondaryContainer = Color(0xFFF6D8F3),
                    background = Color(0xFFF6F5F4),
                    surface = Color(0xFFFFFBFA),
                    onSurface = Color(0xFF1C1B1A),
                    onSurfaceVariant = Color(0xFF5E5653)
                ) }
            MaterialTheme(
                colorScheme = colors,
                shapes = DesktopShapes
            ) {
                BoxWithConstraints {
                    val compact = maxWidth < 480.dp
                    val wide = ScreenMirror.useDesktopLayout(maxWidth.value, maxHeight.value, screenMirroring)
                    val short = ScreenMirror.shortChrome(maxHeight.value, screenMirroring)
                    SideEffect { wideLayout = wide }
                    val hardwareKeyboard = LocalConfiguration.current.keyboard != Configuration.KEYBOARD_NOKEYS
                    val showProfiles = remember(apps) { apps.map { it.user }.distinct().size > 1 }
                    val visible = remember(apps, query, favoriteKeys, recentKeys) { visibleApps() }
                    val dockApps = remember(apps, favoriteKeys) {
                        val byKey = apps.associateBy { it.key }
                        favoriteKeys.mapNotNull { key -> byKey[key] }
                    }
                    val recentApps = remember(apps, recentKeys) {
                        val byKey = apps.associateBy { it.key }
                        recentKeys.mapNotNull { key -> byKey[key] }.take(8)
                    }
                    val favoriteSet = remember(favoriteKeys) { favoriteKeys.toSet() }
                    val launchApp = remember(visible) {
                        { app: LaunchableApp ->
                            val index = visible.indexOfFirst { it.key == app.key }
                            if (index >= 0) selectedIndex = index
                            launch(app)
                        }
                    }
                    val openMenu = remember(visible) {
                        { app: LaunchableApp ->
                            val index = visible.indexOfFirst { it.key == app.key }
                            if (index >= 0) selectedIndex = index
                            menuApp = app
                        }
                    }
                    UbuntuDesktop(
                        dark = dark,
                        wide = wide,
                        compact = compact,
                        short = short,
                        hardwareKeyboard = hardwareKeyboard,
                        loading = loading,
                        message = message ?: ScreenMirror.statusLine(screenMirroring),
                        query = query,
                        onQueryChange = stableQueryChange,
                        visible = visible,
                        selectedIndex = selectedIndex,
                        showProfiles = showProfiles,
                        favoriteKeys = favoriteSet,
                        dockApps = dockApps,
                        recentApps = recentApps,
                        workspaces = workspaceProfiles,
                        shortcutSlots = shortcutSlots,
                        overviewOpen = overviewOpen,
                        onToggleOverview = stableToggleOverview,
                        onLaunch = launchApp,
                        onFavorite = stableFavorite,
                        onMenu = openMenu,
                        onMoveFavorite = stableMoveFavorite,
                        onOpenWorkspace = stableOpenWorkspace,
                        onEditWorkspaces = stableEditWorkspaces,
                        onSettings = stableSettings,
                        onRefresh = stableRefresh,
                        onCommands = stableCommands,
                        searchFocus = searchFocus,
                        nanoStatus = nanoStatusLine(),
                        suggestion = if (nanoEnabled) workspaceSuggestion else null,
                        onOpenSuggestion = stableOpenSuggestion,
                        onTryNano = stableTryNano,
                        folderName = folderName,
                        files = files,
                        onChooseFolder = stableChooseFolder,
                        onOpenFile = stableOpenFile,
                        onOpenFolder = stableOpenFolder,
                        onForgetFolder = stableForgetFolder,
                        clips = clips,
                        notes = PostedNotes.current,
                        onUseClip = stableUseClip,
                        onClearClips = stableClearClips,
                        onOpenNote = stableOpenNote,
                        onWifi = stableWifi,
                        onDisplaySettings = stableDisplaySettings,
                        onSound = stableSound,
                        onBluetooth = stableBluetooth,
                        onDismissNote = stableDismissNote,
                        filesTruncated = filesTruncated,
                        wallpaper = wallpaper,
                        onMonitor = !screenMirroring && currentDisplayId() != Display.DEFAULT_DISPLAY
                    )
                    if (switcherOpen) {
                        val sessionApps = remember(apps, SessionApps.keys) { sessionApps() }
                        SessionSwitcherPanel(
                            apps = sessionApps,
                            selectedIndex = switcherIndex,
                            onSwitch = ::switchTo,
                            onDismiss = ::closeSwitcher
                        )
                    }
                }
                LaunchedEffect(nanoEnabled, nano.phase is NanoPhase.Ready, recentKeys, workspaceProfiles, loading) {
                    if (!NanoSwitch.maySuggest(nanoEnabled, nano.phase is NanoPhase.Ready) || loading) return@LaunchedEffect
                    val key = recentKeys.joinToString("\n") + "|" + workspaceProfiles.joinToString { it.id + it.appKeys.joinToString(",") }
                    if (key == suggestionKey || workspaceProfiles.isEmpty()) return@LaunchedEffect
                    suggestionKey = key
                    val recentLabels = recentKeys.mapNotNull { id -> apps.find { it.key == id }?.label }.take(8)
                    val choices = workspaceProfiles.map { profile ->
                        val names = profile.appKeys.mapNotNull { id -> apps.find { it.key == id }?.label }
                        NanoChoice(profile.id, if (names.isEmpty()) profile.name else "${profile.name}: ${names.joinToString()}")
                    }
                    val raw = nano.complete(NanoPrompts.suggest(choices, recentLabels)) ?: return@LaunchedEffect
                    if (suggestionKey != key) return@LaunchedEffect
                    val id = NanoCommands.suggestedWorkspace(raw, choices.map { NanoChoice(it.id, it.id) } + workspaceProfiles.map { NanoChoice(it.id, it.name) })
                    workspaceSuggestion = workspaceProfiles.firstOrNull { it.id == id && it.appKeys.isNotEmpty() }
                }
                LaunchedEffect(settingsOpen) {
                    if (settingsOpen) readHardware()
                }
                if (paletteOpen) {
                    CommandPalette(
                        query = paletteQuery,
                        onQueryChange = ::updatePaletteQuery,
                        results = paletteResults(),
                        selectedIndex = paletteIndex,
                        onMoveSelection = { delta ->
                            paletteIndex = (paletteIndex + delta).coerceIn(0, (paletteResults().size - 1).coerceAtLeast(0))
                        },
                        focusRequester = paletteFocus,
                        onDismiss = { paletteOpen = false },
                        onSelect = ::runPaletteResult,
                        footnote = nanoFootnote(),
                        nanoEnabled = nanoEnabled
                    )
                }
                if (workspaceOpen) {
                    WorkspaceDialog(
                        profiles = workspaceProfiles,
                        selectedId = selectedWorkspaceId,
                        onSelect = { selectedWorkspaceId = it },
                        apps = apps,
                        onCreate = ::createWorkspace,
                        onDuplicate = ::duplicateWorkspace,
                        onRename = { profile, name -> editWorkspaces { profiles ->
                            profiles.map { if (it.id == profile.id) it.copy(name = name) else it }
                        } },
                        onDelete = { profile ->
                            selectedWorkspaceId = workspaceProfiles.firstOrNull { it.id != profile.id }?.id
                            editWorkspaces { profiles -> profiles.filterNot { it.id == profile.id } }
                        },
                        onAdd = { profile, key -> editWorkspaces { profiles ->
                            profiles.map { if (it.id == profile.id && key !in it.appKeys) it.copy(appKeys = it.appKeys + key) else it }
                        } },
                        onRemove = { profile, key -> editWorkspaces { profiles ->
                            profiles.map { if (it.id == profile.id) it.copy(appKeys = it.appKeys - key) else it }
                        } },
                        onMove = { profile, key, delta -> editWorkspaces { profiles ->
                            profiles.map {
                                if (it.id != profile.id) it else {
                                    val keys = it.appKeys.toMutableList()
                                    val from = keys.indexOf(key)
                                    val to = from + delta
                                    if (from >= 0 && to in keys.indices) {
                                        val moved = keys.removeAt(from)
                                        keys.add(to, moved)
                                    }
                                    it.copy(appKeys = keys)
                                }
                            }
                        } },
                        onLaunch = { workspaceOpen = false; launchWorkspace(it) },
                        shortcutSlots = shortcutSlots,
                        onAssignShortcut = ::assignShortcut,
                        onClose = { workspaceOpen = false }
                    )
                }
                if (settingsOpen) {
                    SettingsDialog(
                        themeMode = themeMode,
                        onThemeChange = { mode -> scope.launch {
                            try { appearanceRepository.setTheme(mode) }
                            catch (error: RuntimeException) {
                                message = "Could not save theme: ${error.message ?: error.javaClass.simpleName}"
                            }
                        } },
                        wallpaper = wallpaper,
                        onWallpaperChange = { choice -> scope.launch {
                            try { appearanceRepository.setWallpaper(choice) }
                            catch (error: RuntimeException) {
                                message = "Could not save wallpaper: ${error.message ?: error.javaClass.simpleName}"
                            }
                        } },
                        sessionOn = sessionOn,
                        onSessionChange = ::setSession,
                        sessionHint = SessionNotice.hint(sessionOn, sessionBlocked),
                        onNotificationSettings = ::openNotificationSettings,
                        nanoEnabled = nanoEnabled,
                        onNanoChange = ::setNano,
                        screenMirroring = screenMirroring,
                        onScreenMirroringChange = ::saveScreenMirroring,
                        hardware = hardware,
                        onRefreshHardware = { scope.launch { readHardware() } },
                        tierChoice = tierChoice,
                        onTierChoice = ::saveTierChoice,
                        nanoNotRecommended = TierPolicy.nanoNotRecommended(TierPolicy.effective(tierChoice, detectedTier)),
                        folderName = folderName,
                        onChooseFolder = { settingsOpen = false; folderPicker.launch(null) },
                        onForgetFolder = ::forgetFolder,
                        onNotificationAccess = { openSettingsPanel(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                        onTryNano = { prepareNano(restart = true) },
                        onClose = { settingsOpen = false }
                    )
                }
                if (accessOfferOpen && !settingsOpen) {
                    Dialog(onDismissRequest = { finishAccessOffer(false) }) {
                        Surface(modifier = Modifier.desktopPointer(), shape = MaterialTheme.shapes.medium, tonalElevation = 8.dp) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(Onboarding.ACCESS_TITLE, style = MaterialTheme.typography.titleMedium)
                                Text(Onboarding.ACCESS_BODY, style = MaterialTheme.typography.bodyMedium)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { finishAccessOffer(false) }) { Text(Onboarding.ACCESS_LATER) }
                                    TextButton(onClick = { finishAccessOffer(true) }) { Text(Onboarding.ACCESS_ACCEPT) }
                                }
                            }
                        }
                    }
                }
                menuApp?.let { app ->
                    val favorite = app.key in favoriteKeys
                    val favoriteIndex = favoriteKeys.indexOf(app.key)
                    Dialog(onDismissRequest = { menuApp = null }) {
                        Surface(modifier = Modifier.desktopPointer(), shape = MaterialTheme.shapes.medium, tonalElevation = 8.dp) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (WindowedLaunch.wantsWindow(fullscreen = false, targetExternal = targetIsExternal(), mirroring = screenMirroring)) {
                                    TextButton(onClick = { menuApp = null; launch(app) }, modifier = Modifier.fillMaxWidth()) { Text(WindowedLaunch.OPEN_WINDOW) }
                                    TextButton(onClick = { menuApp = null; launch(app, fullscreen = true) }, modifier = Modifier.fillMaxWidth()) { Text(WindowedLaunch.OPEN_FULLSCREEN) }
                                } else {
                                    TextButton(onClick = { menuApp = null; launch(app) }, modifier = Modifier.fillMaxWidth()) { Text("Launch") }
                                }
                                TextButton(onClick = { menuApp = null; openAppInfo(app) }, modifier = Modifier.fillMaxWidth()) { Text("App info") }
                                TextButton(onClick = { menuApp = null; toggleFavorite(app) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (favorite) "Unpin from taskbar" else "Pin to taskbar")
                                }
                                if (favorite) {
                                    TextButton(onClick = { moveFavorite(app, -1) }, enabled = favoriteIndex > 0, modifier = Modifier.fillMaxWidth()) { Text("Move left") }
                                    TextButton(onClick = { moveFavorite(app, 1) }, enabled = favoriteIndex < favoriteKeys.lastIndex, modifier = Modifier.fillMaxWidth()) { Text("Move right") }
                                }
                                if (workspaceProfiles.isNotEmpty()) {
                                    Text("Workspaces", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge)
                                    workspaceProfiles.forEach { profile ->
                                        val included = app.key in profile.appKeys
                                        TextButton(
                                            onClick = { menuApp = null; addToWorkspace(profile, app) },
                                            enabled = !included,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text(if (included) "In ${profile.name}" else "Add to ${profile.name}") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Activity.dispatchKeyEvent is public. Lint flags ComponentActivity's override as RestrictedApi, but that is the
    // required super call so Compose dialogs and the default key path still receive events.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (switcherOpen && handleSwitcherKey(event)) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            // Ctrl+Tab only reaches PD while PD's window is focused; this is not a global shortcut. Alt+Tab is left to Android.
            if (event.keyCode == KeyEvent.KEYCODE_TAB && event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                openSwitcher(backward = event.isShiftPressed, fromKeyboard = true)
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_WINDOW && event.repeatCount == 0 && !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed) {
                when {
                    paletteOpen -> paletteOpen = false
                    menuApp != null -> menuApp = null
                    workspaceOpen -> workspaceOpen = false
                    settingsOpen -> settingsOpen = false
                    else -> toggleOverview()
                }
                return true
            }
            if (event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_SPACE) {
                paletteOpen = !paletteOpen
                if (paletteOpen) updatePaletteQuery("")
                return true
            }
            if (event.isCtrlPressed && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_W) {
                workspaceOpen = true
                return true
            }
            if (event.isCtrlPressed && event.keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_3) {
                val index = event.keyCode - KeyEvent.KEYCODE_1
                val profile = ShortcutSlots.resolve(shortcutSlots, workspaceProfiles, index)
                if (profile == null) message = "Ctrl+${index + 1} is not assigned to a workspace."
                else launchWorkspace(profile)
                return true
            }
            if (menuApp != null) {
                if (event.keyCode == KeyEvent.KEYCODE_ESCAPE) menuApp = null
                return true
            }
            if (paletteOpen) {
                val results = paletteResults()
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> { paletteIndex = (paletteIndex + 1).coerceAtMost((results.size - 1).coerceAtLeast(0)); return true }
                    KeyEvent.KEYCODE_DPAD_UP -> { paletteIndex = (paletteIndex - 1).coerceAtLeast(0); return true }
                    KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        val selected = results.getOrNull(paletteIndex)
                        // When web search is the only row, give Gemini Nano its answer first; it falls back to the web.
                        val onlyWeb = results.size == 1 && selected?.id?.startsWith("web:") == true
                        if ((selected == null || onlyWeb) && nanoBusy) runNanoWhenReady = true
                        else selected?.let(::runPaletteResult)
                        return true
                    }
                    KeyEvent.KEYCODE_ESCAPE -> { paletteOpen = false; return true }
                    KeyEvent.KEYCODE_DEL -> if (paletteQuery.isNotEmpty() && hardwareKeyboard()) {
                        updatePaletteQuery(paletteQuery.dropLast(1))
                        return true
                    }
                }
                if (hardwareKeyboard()) typedCharacter(event)?.let { character ->
                    updatePaletteQuery(paletteQuery + character)
                    return true
                }
            }
            if (workspaceOpen || settingsOpen) return super.dispatchKeyEvent(event)
            val visible = visibleApps()
            val desktopHome = ShellMode.showDesktop(wideLayout, overviewOpen, query)
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_DOWN -> if (desktopHome) {
                    overviewOpen = true
                    return true
                } else if (visible.isNotEmpty()) {
                    selectedIndex = (selectedIndex + 1).coerceAtMost(visible.lastIndex)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> if (desktopHome) {
                    overviewOpen = true
                    return true
                } else if (visible.isNotEmpty()) {
                    selectedIndex = (selectedIndex - 1).coerceAtLeast(0)
                    return true
                }
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (desktopHome) {
                    overviewOpen = true
                    return true
                } else if (visible.isNotEmpty()) {
                    launchSelection(fullscreen = event.isShiftPressed)
                    return true
                }
                KeyEvent.KEYCODE_ESCAPE -> when {
                    query.isNotEmpty() -> {
                        query = ""
                        selectedIndex = 0
                        return true
                    }
                    overviewOpen -> {
                        overviewOpen = false
                        return true
                    }
                }
                KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_F10 -> if (event.isShiftPressed || event.keyCode == KeyEvent.KEYCODE_MENU) {
                    visible.getOrNull(selectedIndex)?.let { menuApp = it }
                    return true
                }
                KeyEvent.KEYCODE_DEL -> if (query.isNotEmpty() && hardwareKeyboard()) {
                    query = query.dropLast(1)
                    selectedIndex = 0
                    return true
                }
            }
            if (hardwareKeyboard()) typedCharacter(event)?.let { character ->
                query += character
                selectedIndex = 0
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun hardwareKeyboard(): Boolean =
        resources.configuration.keyboard != Configuration.KEYBOARD_NOKEYS

    private fun typedCharacter(event: KeyEvent): Char? {
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null
        val code = event.unicodeChar
        if (code == 0 || Character.isISOControl(code)) return null
        return code.toChar()
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.started = true
        PostedNotes.refreshIfStale()
        getSystemService(DisplayManager::class.java)?.registerDisplayListener(displayListener, mainHandler)
        scanDisplays()
        applyMonitorKeepScreenOn()
        getSystemService(ClipboardManager::class.java)?.addPrimaryClipChangedListener(clipListener)
        clips = clipBuffer.add(clipboardText())
        launcherApps.registerCallback(changes, mainHandler)
        refresh()
    }

    override fun onStop() {
        AppVisibility.started = false
        applyMonitorKeepScreenOn()
        closeSwitcher()
        getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(displayListener)
        mainHandler.removeCallbacks(deferredScan)
        getSystemService(ClipboardManager::class.java)?.removePrimaryClipChangedListener(clipListener)
        launcherApps.unregisterCallback(changes)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        applyMonitorKeepScreenOn()
        if (NanoSwitch.mayPrepareOnResume(nanoEnabled, nano.phase is NanoPhase.Ready)) prepareNano(restart = false)
        consumeSessionIntent(intent)
        syncSessionNotification()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeSessionIntent(intent)
        if (noteLauncherTap(intent)) {
            // Android may still be moving the task to the phone, so check now and once more after it settles.
            scanDisplays()
            mainHandler.removeCallbacks(launcherSettle)
            mainHandler.postDelayed(launcherSettle, DISPLAY_SETTLE_MS)
        }
    }

    /** Remembers a phone-launcher tap so the desktop goes back to the monitor. Returns true when one was remembered. */
    private fun noteLauncherTap(source: Intent?): Boolean {
        source ?: return false
        val tap = DisplayTarget.isLauncherTap(
            source.action,
            source.hasCategory(Intent.CATEGORY_LAUNCHER),
            source.getBooleanExtra(DisplayHandoff.EXTRA_SELF_MOVE, false)
        )
        if (!DisplayTarget.rememberLauncherTap(tap, connectedMonitorId(), screenMirroring)) return false
        DisplayHandoff.launcherAsked = true
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("query", query)
        outState.putInt("selectedIndex", selectedIndex)
        outState.putBoolean("overviewOpen", overviewOpen)
        outState.putBoolean("settingsOpen", settingsOpen)
    }

    override fun onDestroy() {
        if (IconSource.loader === iconLoader) IconSource.loader = null
        mainHandler.removeCallbacks(releaseHold)
        mainHandler.removeCallbacks(launcherSettle)
        scope.cancel()
        super.onDestroy()
    }

    private fun refresh() = load(0L)

    /** Package callbacks often arrive in bursts, so they wait briefly and replace any load still running. */
    private fun refreshSoon() = load(300L)

    private fun load(debounceMs: Long) {
        val request = ++generation
        refreshJob?.cancel()
        refreshJob = scope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            if (apps.isEmpty()) loading = true
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val seen = HashSet<String>()
                    val sources = HashMap<String, android.content.pm.LauncherActivityInfo>()
                    val list = launcherApps.profiles.flatMap { user ->
                        try {
                            val profile = profileLabel(user)
                            launcherApps.getActivityList(null, user).map { info ->
                                val key = "${user.hashCode()}:${info.componentName.flattenToString()}"
                                val stamp = apkStamp(info)
                                seen += key
                                sources[key] = info
                                val cached = catalogCache[key]
                                if (cached != null && cached.stamp == stamp) cached.app
                                else {
                                    val app = LaunchableApp(info.label.toString(), info.componentName, user, stamp, profile)
                                    catalogCache[key] = CachedApp(stamp, app)
                                    app
                                }
                            }
                        } catch (_: SecurityException) { emptyList() }
                    }
                    catalogCache.keys.retainAll(seen)
                    Catalog(list, sources)
                }
                if (request == generation) {
                    iconSources = loaded.sources
                    val sorted = loaded.apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
                    if (sorted != apps) apps = sorted
                    message = null
                }
            } catch (error: RuntimeException) {
                if (request == generation) message = "Could not load applications: ${error.message ?: error.javaClass.simpleName}"
            } finally {
                if (request == generation) loading = false
            }
        }
    }

    /** Runs off the main thread. The bitmap is cached by the icon loader, not kept on the app. */
    private fun decodeIcon(app: LaunchableApp): ImageBitmap? {
        val info = iconSources[app.key] ?: return null
        val px = iconPx
        return try {
            info.getIcon(0)?.toBitmap(px, px)?.asImageBitmap()
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun apkStamp(info: android.content.pm.LauncherActivityInfo): Long = try {
        File(info.applicationInfo.sourceDir).lastModified()
    } catch (_: RuntimeException) {
        0L
    }

    private fun applyTierChoice(choice: TierChoice) {
        tierChoice = choice
    }

    private fun saveTierChoice(choice: TierChoice) {
        scope.launch {
            try {
                sessionStore.setTierChoice(choice)
            } catch (error: RuntimeException) {
                message = "Could not save the hardware tier: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun applyScreenMirroring(on: Boolean) {
        screenMirroring = on
        val wanted = if (on) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (orientationRequested != wanted) {
            orientationRequested = wanted
            requestedOrientation = wanted
        }
    }

    private fun saveScreenMirroring(on: Boolean) {
        scope.launch {
            try {
                sessionStore.setScreenMirroring(on)
            } catch (error: RuntimeException) {
                message = "Could not save the screen mirroring setting: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private suspend fun readHardware() {
        val currentDisplay = currentDisplayId()
        hardware = withContext(Dispatchers.IO) { HardwareReader.read(applicationContext, currentDisplay) }
    }

    private fun profileLabel(user: UserHandle): String {
        val type = if (Build.VERSION.SDK_INT >= 35) {
            try {
                launcherApps.getLauncherUserInfo(user)?.userType
            } catch (_: RuntimeException) {
                null
            }
        } else {
            null
        }
        return PlatformGuards.profileLabel(Build.VERSION.SDK_INT, type, user == Process.myUserHandle())
    }

    private fun launch(app: LaunchableApp, fullscreen: Boolean = false) {
        scope.launch {
            val bounds = if (WindowedLaunch.wantsWindow(fullscreen, targetIsExternal(), screenMirroring)) centeredBounds() else null
            when (val outcome = openApp(app, bounds)) {
                is OpenResult.Here -> message =
                    if (WindowedLaunch.showFullscreenNote(bounds != null, isInMultiWindowMode, fullscreenNoteShown)) {
                        fullscreenNoteShown = true
                        WindowedLaunch.fullscreenNote(app.label)
                    } else null
                is OpenResult.BoundsRejected -> message = null
                is OpenResult.OtherDisplay -> message = "Opened ${app.label} on the phone."
                is OpenResult.Failed -> message = "Could not open ${app.label}: ${outcome.detail}"
            }
        }
    }

    private suspend fun openApp(app: LaunchableApp, bounds: Rect? = null): OpenResult {
        val requestedDisplay = targetDisplayId()
        val onExternal = requestedDisplay != Display.DEFAULT_DISPLAY
        fun options(includeDisplay: Boolean, includeBounds: Boolean): android.os.Bundle? {
            if (!includeDisplay && !includeBounds) return null
            val built = ActivityOptions.makeBasic()
            if (includeDisplay && onExternal) built.setLaunchDisplayId(requestedDisplay)
            if (includeBounds && bounds != null) built.setLaunchBounds(bounds)
            return built.toBundle()
        }
        suspend fun start(bundle: android.os.Bundle?, withBounds: Boolean = false): RuntimeException? = try {
            if (WindowedLaunch.viaDesktopActivity(withBounds, app.user == Process.myUserHandle())) {
                // Same intent and flags LauncherApps builds, but started from PD's activity so PD is the source task.
                startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(app.component)
                        .setPackage(app.component.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
                    bundle
                )
            } else {
                launcherApps.startMainActivity(app.component, app.user, null, bundle)
            }
            SessionApps.record(app.key)
            recentRepository.remember(app.key)
            null
        } catch (error: RuntimeException) {
            error
        }
        var last: RuntimeException? = null
        if (bounds != null) {
            last = start(options(includeDisplay = onExternal, includeBounds = true), withBounds = true)
            if (last == null) return OpenResult.Here
        }
        if (onExternal) {
            last = start(options(includeDisplay = true, includeBounds = false))
            if (last == null) return if (bounds != null) OpenResult.BoundsRejected else OpenResult.Here
            last = start(null)
            if (last == null) return OpenResult.OtherDisplay
        } else if (bounds != null) {
            last = start(null)
            if (last == null) return OpenResult.BoundsRejected
        } else {
            last = start(null)
            if (last == null) return OpenResult.Here
        }
        return OpenResult.Failed(last?.message ?: "Could not start ${app.label}")
    }

    private fun displayTiles(count: Int): List<Rect> {
        if (screenMirroring) return emptyList()
        val frame = frameOf(targetDisplayId()) ?: return emptyList()
        return WindowLayout.tiles(frame.left, frame.top, frame.right, frame.bottom, count).map {
            Rect(it.left, it.top, it.right, it.bottom)
        }
    }

    private fun centeredBounds(): Rect? {
        if (screenMirroring) return null
        val frame = frameOf(targetDisplayId()) ?: return null
        val tile = WindowLayout.centered(frame.left, frame.top, frame.right, frame.bottom)
        return Rect(tile.left, tile.top, tile.right, tile.bottom)
    }

    private fun targetDisplayId(): Int = DisplayTarget.choose(
        currentDisplayId(),
        rememberedDisplayId,
        connectedDisplays,
        screenMirroring
    )

    private fun targetIsExternal(): Boolean = targetDisplayId() != Display.DEFAULT_DISPLAY

    private fun frameOf(displayId: Int): Rect? {
        val manager = getSystemService(DisplayManager::class.java) ?: return null
        val target = manager.getDisplay(displayId) ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= 30) {
                createDisplayContext(target).getSystemService(WindowManager::class.java)?.maximumWindowMetrics?.bounds
            } else {
                val point = Point()
                @Suppress("DEPRECATION")
                target.getRealSize(point)
                Rect(0, 0, point.x, point.y)
            }
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun scanDisplays(allowMove: Boolean = true) {
        val manager = getSystemService(DisplayManager::class.java) ?: return
        try {
        val displays = manager.displays.toList()
        connectedDisplays = displays.map { it.displayId }.toSet()
        if (screenMirroring) {
            // Mirroring never uses the monitor as a second screen, so unplugging it then is not news.
            DisplayHandoff.lastMonitor = null
            DisplayHandoff.launcherAsked = false
            holdForMonitor = DisplayTarget.stillHold(holdForMonitor, mirroring = true, willMove = false)
        }
        if (screenMirroring || !prefsLoaded) return
        // A physical monitor is preferred over a Cast or virtual display when both are connected.
        val monitor = displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY && isMonitor(it) }
        val external = monitor ?: displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
        if (external != null) {
            if (externalMissing) message = "The monitor is back."
            externalMissing = false
            if (rememberedDisplayId != external.displayId) {
                rememberedDisplayId = external.displayId
                scope.launch {
                    try {
                        sessionStore.setDisplay(external.displayId)
                    } catch (_: RuntimeException) {
                        // The next launch still uses the id kept in memory.
                    }
                }
            }
        } else {
            externalMissing = rememberedDisplayId != null
        }
        if (DisplayTarget.monitorLost(DisplayHandoff.lastMonitor, monitor?.displayId)) {
            message = "The monitor was disconnected."
        }
        DisplayHandoff.lastMonitor = monitor?.displayId
        // The desktop can reach the monitor without a move by this process: Android restores it after an update or a
        // replug. Remember that, so a later launch on the phone keeps it there instead of opening a second copy.
        DisplayHandoff.movedTo = DisplayTarget.seenOnMonitor(currentDisplayId(), monitor?.displayId, DisplayHandoff.movedTo)
        if (monitor == null) {
            DisplayHandoff.movedTo = null
            DisplayHandoff.launcherAsked = false
            holdForMonitor = DisplayTarget.stillHold(holdForMonitor, mirroring = false, willMove = false)
        } else if (allowMove) {
            // A launcher tap pulled the desktop to the phone: keep the phone blank while it goes back to the monitor.
            val launcherMove = DisplayHandoff.launcherAsked && currentDisplayId() == Display.DEFAULT_DISPLAY
            holdForMonitor = DisplayTarget.stillHold(holdForMonitor || launcherMove, mirroring = false, willMove = moveToMonitor(monitor.displayId))
        }
        } finally {
            applyMonitorKeepScreenOn()
        }
    }

    /** Keeps the monitor awake only while this activity is started on that display and the phone is unlocked. Never holds the phone screen, and never bypasses the keyguard. */
    private fun applyMonitorKeepScreenOn() {
        val keep = DisplayTarget.keepScreenOn(
            currentDisplayId(),
            AppVisibility.started,
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        )
        if (keep) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun connectedMonitorId(): Int? = getSystemService(DisplayManager::class.java)?.displays
        ?.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY && isMonitor(it) }?.displayId

    /** The display this activity is on. Activity.getDisplay() is API 30; on Android 10 the window manager's display is the activity's own. */
    @Suppress("DEPRECATION")
    private fun currentDisplayId(): Int =
        PlatformGuards.displayId(Build.VERSION.SDK_INT, if (Build.VERSION.SDK_INT >= 30) display?.displayId else null, windowManagerDisplayId())

    @Suppress("DEPRECATION")
    private fun windowManagerDisplayId(): Int = windowManager.defaultDisplay.displayId

    /** A real monitor reports EDID product info. Cast and app-made virtual displays do not, so they never pull the desktop over. */
    private fun isMonitor(target: Display): Boolean = Build.VERSION.SDK_INT >= 31 && target.deviceProductInfo != null

    /**
     * Moves the desktop from the phone to the monitor once per connection. See [DisplayTarget.handoff].
     * Returns true while a move is under way or still waiting for this activity to start, false when it stays put.
     *
     * MainActivity is singleTask, so this start reuses this task and Android moves it to the monitor. Nothing is finished
     * and no second desktop is created. Because the start comes from the same fullscreen task, Android keeps it fullscreen
     * on a desktop-first monitor instead of opening it as a window.
     */
    private fun moveToMonitor(monitorId: Int): Boolean {
        if (isFinishing) return true
        val here = currentDisplayId()
        val target = DisplayTarget.handoff(here, monitorId, screenMirroring, DisplayHandoff.movedTo, DisplayHandoff.launcherAsked) ?: return false
        if (!AppVisibility.started) return true
        DisplayHandoff.movedTo = target
        DisplayHandoff.launcherAsked = false
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(target)
        val move = Intent(this, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(DisplayHandoff.EXTRA_SELF_MOVE, true)
        if (paletteOpen) move.putExtra("session", "commands")
        return try {
            startActivity(move, options.toBundle())
            // If Android keeps the desktop on the phone after all, stop holding the drawing.
            mainHandler.removeCallbacks(releaseHold)
            mainHandler.postDelayed(releaseHold, DISPLAY_SETTLE_MS)
            true
        } catch (_: RuntimeException) {
            // The monitor refused the window, so the desktop stays on the phone. The guard keeps this from retrying.
            false
        }
    }

    private fun consumeSessionIntent(source: Intent?) {
        when (source?.getStringExtra("session")) {
            "commands" -> {
                paletteOpen = true
                updatePaletteQuery("")
                source.removeExtra("session")
            }
            "workspace" -> {
                pendingWorkspace = source.getIntExtra(SessionActions.EXTRA_INDEX, 0)
                source.removeExtra("session")
                launchPendingWorkspace()
            }
        }
    }

    private fun launchPendingWorkspace() {
        val index = pendingWorkspace ?: return
        if (workspaceProfiles.isEmpty()) return
        pendingWorkspace = null
        val profile = ShortcutSlots.resolve(shortcutSlots, workspaceProfiles, index)
        if (profile == null) message = "Ctrl+${index + 1} is not assigned to a workspace."
        else launchWorkspace(profile)
    }

    private fun syncSessionNotification() {
        if (!sessionOn) {
            if (sessionNames != null) SessionActions.cancel(applicationContext)
            sessionNames = null
            sessionBlocked = false
            return
        }
        val names = (0..2).map { index ->
            ShortcutSlots.resolve(shortcutSlots, workspaceProfiles, index)?.name ?: "Ctrl+${index + 1}"
        }
        // While Android hides the notification it is posted again on each check, so allowing it in system settings brings it back.
        if (names != sessionNames || sessionBlocked) {
            sessionNames = names
            SessionActions.show(applicationContext, names)
        }
        sessionBlocked = SessionActions.blocked(applicationContext)
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        try {
            startActivity(intent)
        } catch (_: RuntimeException) {
            message = "Could not open notification settings."
        }
    }

    private fun openAppInfo(app: LaunchableApp) {
        try {
            val options = if (targetIsExternal()) ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId()).toBundle() else null
            launcherApps.startAppDetailsActivity(app.component, app.user, null, options)
        } catch (_: RuntimeException) {
            message = "Could not open info for ${app.label}."
        }
    }

    private fun clearClips() {
        clips = clipBuffer.clear()
        try {
            getSystemService(ClipboardManager::class.java)?.clearPrimaryClip()
        } catch (_: RuntimeException) {
            // The list is already empty; the system clipboard keeps its last clip.
        }
        message = "Clipboard cleared."
    }

    private fun setSession(on: Boolean) {
        if (!on) {
            scope.launch { sessionStore.setSession(false) }
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            scope.launch { sessionStore.setSession(true) }
        }
    }

    private fun reloadFiles() {
        val uri = folderUri
        if (uri == null) {
            files = emptyList()
            filesTruncated = false
            return
        }
        scope.launch {
            try {
                val contents = withContext(Dispatchers.IO) { FolderListing.list(applicationContext, uri) }
                files = contents.entries
                filesTruncated = contents.truncated
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = "Could not read the folder."
                files = emptyList()
                filesTruncated = false
            }
        }
    }

    private fun forgetFolder() {
        folderUri?.let { uri ->
            try {
                contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // The grant is already gone.
            }
        }
        scope.launch { sessionStore.setFolder(null, null) }
    }

    private fun openFile(entry: FolderEntry) {
        val uri = Uri.parse(entry.uri)
        // A subfolder opens in the Files app like the chosen folder does; it is not listed here (one level only).
        val view = if (entry.folder) {
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
        } else {
            Intent(Intent.ACTION_VIEW).setData(uri)
        }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            val options = if (targetIsExternal()) ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId()) else null
            startActivity(view, options?.toBundle())
        } catch (_: RuntimeException) {
            message = "No application opened ${entry.name}."
        }
    }

    private fun openFolder() {
        val uri = folderUri ?: return
        val tree = Uri.parse(uri)
        val document = try {
            DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        } catch (_: RuntimeException) {
            tree
        }
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(document, DocumentsContract.Document.MIME_TYPE_DIR)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            val options = if (targetIsExternal()) ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId()) else null
            startActivity(view, options?.toBundle())
        } catch (_: RuntimeException) {
            message = "No application opened the folder."
        }
    }

    private fun notificationAccessAllowed(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    /** Any answer, including dismissing, counts: the offer never comes back on its own. */
    private fun finishAccessOffer(accept: Boolean) {
        accessOfferOpen = false
        scope.launch {
            try { onboarding.markAccessOffered() } catch (_: RuntimeException) { }
        }
        if (accept) openSettingsPanel(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun searchWeb(query: String) {
        val options = if (targetIsExternal()) ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId()).toBundle() else null
        val search = Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, query)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(search, options)
            return
        } catch (_: RuntimeException) {
            // No app handles web search; fall back to a browser below.
        }
        val url = Uri.Builder().scheme("https").authority("www.google.com").path("search")
            .appendQueryParameter("q", query).build()
        val browse = Intent(Intent.ACTION_VIEW, url)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(browse, options)
        } catch (_: RuntimeException) {
            message = "No application could search the web."
        }
    }

    private fun openSettingsPanel(action: String) {
        val view = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            val options = if (targetIsExternal()) ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplayId()) else null
            startActivity(view, options?.toBundle())
        } catch (_: RuntimeException) {
            message = "Could not open system settings."
        }
    }

    private fun useClip(text: String) {
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Paulino Desktop", text))
        message = "Copied."
    }

    private fun clipboardText(): String {
        val clip = getSystemService(ClipboardManager::class.java)?.primaryClip ?: return ""
        if (clip.itemCount == 0) return ""
        return clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
    }

    private fun folderLabel(uri: Uri): String {
        return try {
            contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Folder"
        } catch (_: RuntimeException) {
            "Folder"
        }
    }

    private fun visibleApps(): List<LaunchableApp> {
        val byKey = apps.associateBy { it.key }
        val orderedKeys = if (query.isBlank()) {
            CatalogOrder.arrange(apps.map { it.key }, favoriteKeys, recentKeys)
        } else {
            apps.map { it.key }
        }
        val ordered = orderedKeys.mapNotNull(byKey::get)
        val pinned = favoriteKeys.toSet()
        return AppSearch.filter(ordered, query, { it.label }, { it.component.packageName }, { it.key in pinned })
    }

    /** Apps PD opened this session that are still launchable, most recent first. Read on demand; nothing polls. */
    private fun sessionApps(): List<LaunchableApp> {
        val byKey = apps.associateBy { it.key }
        return SessionSwitcher.available(SessionApps.keys, byKey.keys).mapNotNull(byKey::get)
    }

    private fun openSwitcher(backward: Boolean, fromKeyboard: Boolean) {
        val size = sessionApps().size
        paletteOpen = false
        menuApp = null
        // With nothing to switch to, the panel stays up with its empty text until Esc or a click, so Ctrl+Tab
        // visibly does something instead of only changing the status line.
        switcherFromKeyboard = fromKeyboard && size > 0
        switcherIndex = SessionSwitcher.firstIndex(size, backward)
        switcherOpen = true
    }

    private fun closeSwitcher() {
        switcherOpen = false
        switcherFromKeyboard = false
    }

    private fun commitSwitcher() {
        val app = sessionApps().getOrNull(switcherIndex)
        closeSwitcher()
        app?.let(::switchTo)
    }

    /** Keys while the switcher is open. Everything is consumed so typing does not search behind it. */
    private fun handleSwitcherKey(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP) {
            val ctrl = event.keyCode == KeyEvent.KEYCODE_CTRL_LEFT || event.keyCode == KeyEvent.KEYCODE_CTRL_RIGHT
            if (ctrl && switcherFromKeyboard) {
                commitSwitcher()
                return true
            }
            return false
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false
        val size = sessionApps().size
        when (event.keyCode) {
            KeyEvent.KEYCODE_TAB -> switcherIndex = SessionSwitcher.step(switcherIndex, size, backward = event.isShiftPressed)
            KeyEvent.KEYCODE_DPAD_RIGHT -> switcherIndex = SessionSwitcher.step(switcherIndex, size, backward = false)
            KeyEvent.KEYCODE_DPAD_LEFT -> switcherIndex = SessionSwitcher.step(switcherIndex, size, backward = true)
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_SPACE -> commitSwitcher()
            KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_WINDOW -> closeSwitcher()
        }
        return true
    }

    /**
     * Brings an app PD already opened back to the front. LauncherApps.startMainActivity adds NEW_TASK and
     * RESET_TASK_IF_NEEDED (as a launcher tap does), so Android resumes the existing task or starts it again if it
     * was closed. Same display target as a launch; no bounds, so an existing window keeps its size. PD stays put.
     */
    private fun switchTo(app: LaunchableApp) {
        closeSwitcher()
        scope.launch {
            when (val outcome = openApp(app)) {
                is OpenResult.Here, OpenResult.BoundsRejected -> message = null
                is OpenResult.OtherDisplay -> message = "Opened ${app.label} on the phone."
                is OpenResult.Failed -> {
                    SessionApps.forget(app.key)
                    message = "Could not switch to ${app.label}: ${outcome.detail}"
                }
            }
        }
    }

    private fun toggleOverview() {
        if (!wideLayout) return
        if (overviewOpen || query.isNotEmpty()) {
            overviewOpen = false
            query = ""
            selectedIndex = 0
        } else {
            overviewOpen = true
        }
    }

    private fun launchSelection(fullscreen: Boolean = false) {
        val visible = visibleApps()
        if (visible.isNotEmpty()) launch(visible[selectedIndex.coerceIn(0, visible.lastIndex)], fullscreen)
    }

    private fun assignShortcut(slot: Int, workspaceId: String) {
        scope.launch {
            try {
                shortcutRepository.assign(slot - 1, workspaceId)
                val name = workspaceProfiles.firstOrNull { it.id == workspaceId }?.name ?: "workspace"
                message = "Ctrl+$slot launches $name."
            } catch (error: RuntimeException) {
                message = "Could not save shortcut: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun moveFavorite(app: LaunchableApp, delta: Int) {
        scope.launch {
            try {
                favoriteRepository.move(app.key, delta)
            } catch (error: RuntimeException) {
                message = "Could not reorder favorite: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun toggleFavorite(app: LaunchableApp) {
        scope.launch {
            try {
                favoriteRepository.toggle(app.key)
            } catch (error: RuntimeException) {
                message = "Could not save favorite: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun applyNanoEnabled(on: Boolean) {
        val was = nanoEnabled
        nanoEnabled = on
        mlKitGate.setOptedIn(on)
        if (on) {
            if (!was) prepareNano(restart = true)
        } else if (was) {
            stopNano()
        }
    }

    private fun prepareNano(restart: Boolean) {
        if (!NanoSwitch.mayPrepare(nanoEnabled) || !mlKitGate.mayInitialize()) return
        if (!restart && nanoPrepareJob?.isActive == true) return
        nanoPrepareJob?.cancel()
        nanoPrepareJob = scope.launch {
            if (ensureMlKit()) nano.prepare()
        }
    }

    /** ML Kit has no automatic start-up here. This is the only place it is initialized, once, off the main thread. */
    private suspend fun ensureMlKit(): Boolean = mlKitLock.withLock {
        if (!mlKitGate.mayInitialize()) return@withLock false
        if (mlKitGate.shouldInitializeNow()) {
            try {
                withContext(Dispatchers.Default) { MlKit.initialize(applicationContext) }
                mlKitGate.markInitialized()
            } catch (error: CancellationException) {
                throw error
            } catch (error: RuntimeException) {
                nano.markFailed(error.message ?: error.javaClass.simpleName)
                return@withLock false
            }
        }
        true
    }

    private fun stopNano() {
        nanoPrepareJob?.cancel()
        nanoPrepareJob = null
        nanoJob?.cancel()
        nanoJob = null
        nanoBusy = false
        runNanoWhenReady = false
        nanoMatch = null
        workspaceSuggestion = null
        suggestionKey = null
        nano.reset()
    }

    private fun setNano(on: Boolean) {
        scope.launch {
            try {
                sessionStore.setNano(on)
            } catch (error: RuntimeException) {
                message = "Could not save the Gemini Nano setting: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun paletteResults(): List<PaletteResult> {
        val nano = if (nanoEnabled) nanoMatch?.takeIf { it.query == paletteQuery.trim() }?.result else null
        val web = webResult(paletteQuery) ?: return (lexicalPalette(paletteQuery) + listOfNotNull(nano)).take(12)
        return (lexicalPalette(paletteQuery) + listOfNotNull(nano)).take(11) + web
    }

    private var webCache: PaletteResult? = null

    /** Last row for any typed query; never on the empty palette. Kept outside the lexical list so Nano's gate is unchanged. */
    private fun webResult(query: String): PaletteResult? {
        val asked = query.trim()
        if (asked.isEmpty()) return null
        webCache?.takeIf { it.id == "web:$asked" }?.let { return it }
        return PaletteResult("web:$asked", "Search the web for \u201C$asked\u201D", "Web") { searchWeb(asked) }.also { webCache = it }
    }

    private var lexQuery: String? = null
    private var lexApps: List<LaunchableApp>? = null
    private var lexFavorites: List<String>? = null
    private var lexProfiles: List<WorkspaceProfile>? = null
    private var lexSlots: List<String?>? = null
    private var lexResult: List<PaletteResult> = emptyList()

    /** Building every row allocates a closure per app, so the last answer is reused until an input changes. */
    private fun lexicalPalette(query: String): List<PaletteResult> {
        val currentApps = apps
        val currentFavorites = favoriteKeys
        val currentProfiles = workspaceProfiles
        val currentSlots = shortcutSlots
        if (query == lexQuery && currentApps === lexApps && currentFavorites === lexFavorites && currentProfiles === lexProfiles && currentSlots === lexSlots) return lexResult
        val built = buildLexicalPalette(query)
        lexQuery = query
        lexApps = currentApps
        lexFavorites = currentFavorites
        lexProfiles = currentProfiles
        lexSlots = currentSlots
        lexResult = built
        return built
    }

    private fun buildLexicalPalette(query: String): List<PaletteResult> {
        val primary = listOf(
            PaletteResult("refresh", "Refresh applications", "Command") { refresh() },
            PaletteResult("desktop", "Show desktop", "Command") {
                this.query = ""
                selectedIndex = 0
                overviewOpen = false
            },
            PaletteResult("catalog", "Show all applications", "Command") {
                this.query = ""
                selectedIndex = 0
                overviewOpen = true
            },
            PaletteResult("workspaces", "Open workspaces", "Command") { workspaceOpen = true },
            PaletteResult("switch", SessionSwitcher.TITLE, "Ctrl+Tab") { openSwitcher(backward = false, fromKeyboard = false) },
            PaletteResult("settings", "Open settings", "Command") { settingsOpen = true }
        )
        val typedCommands = listOf(
            PaletteResult("shortcuts", "Keyboard shortcuts", "Command") { settingsOpen = true },
            PaletteResult("wifi", "Wi-Fi settings", "Command") { openSettingsPanel(Settings.ACTION_WIFI_SETTINGS) },
            PaletteResult("display", "Display settings", "Command") { openSettingsPanel(Settings.ACTION_DISPLAY_SETTINGS) },
            PaletteResult("sound", "Sound settings", "Command") { openSettingsPanel(Settings.ACTION_SOUND_SETTINGS) },
            PaletteResult("bluetooth", "Bluetooth settings", "Command") { openSettingsPanel(Settings.ACTION_BLUETOOTH_SETTINGS) }
        )
        val commands = (if (query.isBlank()) primary else primary + typedCommands) + workspaceProfiles.map { profile ->
            val shortcut = ShellMode.shortcutLabel(profile.id, shortcutSlots, workspaceProfiles)
            PaletteResult("workspace:${profile.id}", "Activate ${profile.name}", shortcut ?: "Workspace") { launchWorkspace(profile) }
        }
        val pinned = favoriteKeys.toSet()
        // Still matched by package name, but shown with the same detail as the application rows.
        val matches = AppSearch.filter(apps, query, { it.label }, { it.component.packageName }, { it.key in pinned })
        val showProfiles = apps.asSequence().map { it.user }.distinct().take(2).count() > 1
        val duplicateLabels = apps.groupingBy { it.label.lowercase() }.eachCount().filter { it.value > 1 }.keys
        val launchTargets = matches.map { app ->
            val detail = AppLabels.rowDetail(showProfiles, app.profileLabel, app.component.packageName, app.label.lowercase() in duplicateLabels)
            PaletteResult("app:${app.key}", app.label, detail ?: "Application") { launch(app) }
        }
        return AppSearch.filter(commands, query, { it.title }, { it.detail }) + launchTargets
    }

    private fun updatePaletteQuery(value: String) {
        paletteQuery = value
        paletteIndex = 0
        runNanoWhenReady = false
        scheduleNano()
    }

    private fun scheduleNano() {
        nanoJob?.cancel()
        nanoMatch = null
        val asked = paletteQuery.trim()
        if (!nanoEnabled || !NanoSwitch.mayAsk(true, nano.phase is NanoPhase.Ready, asked, lexicalPalette(asked).size)) {
            nanoBusy = false
            return
        }
        nanoBusy = true
        val appChoices = NanoCatalog.selectApps(
            asked,
            apps.map { NanoChoice(it.key, it.label) },
            favoriteKeys.toSet()
        )
        val appTokens = appChoices.mapIndexed { index, choice ->
            (index + 1).toString() to apps.first { it.key == choice.id }
        }.toMap()
        val workspaceTokens = workspaceProfiles.associateBy { it.id }
        nanoJob = scope.launch {
            delay(450)
            val raw = nano.complete(
                NanoPrompts.route(
                    asked,
                    appTokens.map { NanoChoice(it.key, it.value.label) },
                    workspaceProfiles.map { NanoChoice(it.id, it.name) }
                )
            )
            if (paletteQuery.trim() != asked) return@launch
            nanoBusy = false
            val parsed = raw?.let(NanoCommands::parse)
            val command = parsed?.let { NanoCommands.resolve(it, appTokens.map { token -> NanoChoice(token.key, token.value.label) }, workspaceProfiles.map { NanoChoice(it.id, it.name) }) }
            val result = command?.let { paletteResultFor(it, appTokens, workspaceTokens) }
            nanoMatch = result?.let { NanoMatch(asked, it) }
            if (runNanoWhenReady && paletteOpen) {
                runNanoWhenReady = false
                (result ?: webResult(asked))?.let(::runPaletteResult)
            }
        }
    }

    private fun paletteResultFor(
        command: NanoCommand,
        appTokens: Map<String, LaunchableApp>,
        workspaceTokens: Map<String, WorkspaceProfile>
    ): PaletteResult? = when (command) {
        is NanoCommand.LaunchApp -> appTokens[command.id]?.let { app ->
            PaletteResult("nano-app:${app.key}", "Open ${app.label}", "Gemini Nano") { launch(app) }
        }
        is NanoCommand.LaunchWorkspace -> workspaceTokens[command.id]?.let { profile ->
            PaletteResult("nano-workspace:${profile.id}", "Open ${profile.name}", "Gemini Nano") { launchWorkspace(profile) }
        }
        is NanoCommand.Pin -> appTokens[command.id]?.let { app ->
            if (app.key in favoriteKeys) PaletteResult("nano-pin:${app.key}", "${app.label} is already pinned", "Gemini Nano") {
                message = "${app.label} is already pinned."
            } else PaletteResult("nano-pin:${app.key}", "Pin ${app.label}", "Gemini Nano") { toggleFavorite(app) }
        }
        is NanoCommand.Unpin -> appTokens[command.id]?.let { app ->
            PaletteResult("nano-unpin:${app.key}", "Unpin ${app.label}", "Gemini Nano") {
                if (app.key in favoriteKeys) toggleFavorite(app) else message = "${app.label} is not pinned."
            }
        }
        NanoCommand.Refresh -> PaletteResult("nano-refresh", "Refresh applications", "Gemini Nano") { refresh() }
        NanoCommand.ShowApps -> PaletteResult("nano-catalog", "Show all applications", "Gemini Nano") {
            query = ""
            selectedIndex = 0
            overviewOpen = true
        }
        NanoCommand.OpenWorkspaces -> PaletteResult("nano-workspaces", "Open workspaces", "Gemini Nano") { workspaceOpen = true }
        NanoCommand.OpenSettings -> PaletteResult("nano-settings", "Open settings", "Gemini Nano") { settingsOpen = true }
    }

    private fun nanoFootnote(): String? = if (!nanoEnabled) null else when {
        nanoBusy -> "Asking Gemini Nano on this device…"
        NanoGate.shouldAsk(paletteQuery, lexicalPalette(paletteQuery).size) && nano.phase !is NanoPhase.Ready -> when (nano.phase) {
            NanoPhase.Checking -> "Checking Gemini Nano…"
            is NanoPhase.Downloading -> "Gemini Nano is still downloading."
            NanoPhase.Unavailable -> "Gemini Nano is not available on this device."
            is NanoPhase.Failed -> "Gemini Nano is unavailable."
            NanoPhase.Ready -> null
        }
        else -> null
    }

    private fun nanoStatusLine(): String? = if (!nanoEnabled) null else when (val phase = nano.phase) {
        NanoPhase.Checking -> "Checking Gemini Nano…"
        is NanoPhase.Downloading -> if (phase.bytes > 0) "Downloading Gemini Nano… ${phase.bytes / 1_000_000} MB" else "Downloading Gemini Nano…"
        NanoPhase.Unavailable -> "Gemini Nano is not available on this device."
        is NanoPhase.Failed -> "Gemini Nano: ${phase.detail}"
        NanoPhase.Ready -> null
    }

    private fun runPaletteResult(result: PaletteResult) {
        paletteOpen = false
        result.action()
    }

    private fun editWorkspaces(change: (List<WorkspaceProfile>) -> List<WorkspaceProfile>) {
        scope.launch {
            try {
                workspaceRepository.update(change)
            } catch (error: RuntimeException) {
                message = "Could not save workspace: ${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun createWorkspace() {
        val id = UUID.randomUUID().toString()
        selectedWorkspaceId = id
        editWorkspaces { it + WorkspaceProfile(id, "New workspace", emptyList()) }
    }

    private fun duplicateWorkspace(profile: WorkspaceProfile) {
        val id = UUID.randomUUID().toString()
        selectedWorkspaceId = id
        editWorkspaces { it + profile.copy(id = id, name = "${profile.name} copy") }
    }

    private fun addToWorkspace(profile: WorkspaceProfile, app: LaunchableApp) {
        if (app.key in profile.appKeys) return
        editWorkspaces { profiles ->
            profiles.map { if (it.id == profile.id) it.copy(appKeys = it.appKeys + app.key) else it }
        }
        message = "Added ${app.label} to ${profile.name}."
    }

    private fun launchWorkspace(profile: WorkspaceProfile) {
        if (profile.appKeys.isEmpty()) {
            message = "${profile.name} has no applications yet."
            return
        }
        if (workspaceLaunchJob?.isActive == true) {
            message = "A workspace is already opening."
            return
        }
        val byKey = apps.associateBy { it.key }
        val tiles = displayTiles(profile.appKeys.size)
        message = "Opening ${profile.name}…"
        workspaceLaunchJob = scope.launch {
            val onPhone = mutableListOf<String>()
            val failed = mutableListOf<String>()
            val rejected = mutableListOf<String>()
            var started = 0
            profile.appKeys.forEachIndexed { index, key ->
                val app = byKey[key]
                if (app == null) failed += "unavailable app"
                else when (val outcome = openApp(app, tiles.getOrNull(index))) {
                    is OpenResult.Here -> started++
                    is OpenResult.BoundsRejected -> {
                        started++
                        rejected += app.label
                    }
                    is OpenResult.OtherDisplay -> {
                        started++
                        onPhone += app.label
                    }
                    is OpenResult.Failed -> failed += app.label
                }
                if (index < profile.appKeys.lastIndex) delay(400)
            }
            message = buildString {
                append("Started $started of ${profile.appKeys.size}.")
                if (onPhone.isNotEmpty()) append(" Opened on the phone: ${onPhone.joinToString()}.")
                if (rejected.isNotEmpty()) append(" Android did not accept the requested window size for ${rejected.joinToString()}.")
                if (tiles.isNotEmpty() && started > 0 && !isInMultiWindowMode) append(" ${WindowedLaunch.WORKSPACE_NOTE}")
                if (failed.isNotEmpty()) append(" Could not open: ${failed.joinToString()}.")
            }
        }
    }
}

private sealed class OpenResult {
    data object Here : OpenResult()
    data object BoundsRejected : OpenResult()
    data object OtherDisplay : OpenResult()
    data class Failed(val detail: String) : OpenResult()
}

private data class NanoMatch(val query: String, val result: PaletteResult)

private val DesktopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp)
)

private data class CachedApp(val stamp: Long, val app: LaunchableApp)

private class Catalog(val apps: List<LaunchableApp>, val sources: Map<String, android.content.pm.LauncherActivityInfo>)

data class LaunchableApp(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val iconStamp: Long,
    val profileLabel: String
) {
    val key: String get() = "${user.hashCode()}:${component.flattenToString()}"
}
