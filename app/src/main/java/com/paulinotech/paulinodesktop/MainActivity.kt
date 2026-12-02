package com.paulinotech.paulinodesktop

import android.content.ComponentName
import android.content.pm.LauncherApps
import android.content.res.Configuration
import android.app.ActivityOptions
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var launcherApps: LauncherApps
    private lateinit var favoriteRepository: FavoriteRepository
    private lateinit var recentRepository: RecentRepository
    private lateinit var shortcutRepository: ShortcutRepository
    private lateinit var workspaceRepository: WorkspaceRepository
    private lateinit var appearanceRepository: AppearanceRepository
    private var apps by mutableStateOf<List<LaunchableApp>>(emptyList())
    private var favoriteKeys by mutableStateOf<List<String>>(emptyList())
    private var recentKeys by mutableStateOf<List<String>>(emptyList())
    private var shortcutSlots by mutableStateOf<List<String?>>(listOf(null, null, null))
    private var workspaceLaunchJob: Job? = null
    private var workspaceProfiles by mutableStateOf(WorkspaceCodec.defaults)
    private var workspaceOpen by mutableStateOf(false)
    private var settingsOpen by mutableStateOf(false)
    private var themeMode by mutableStateOf(ThemeMode.DARK)
    private var selectedWorkspaceId by mutableStateOf<String?>(null)
    private var loading by mutableStateOf(true)
    private var message by mutableStateOf<String?>(null)
    private var query by mutableStateOf("")
    private var selectedIndex by mutableStateOf(0)
    private var paletteOpen by mutableStateOf(false)
    private var paletteQuery by mutableStateOf("")
    private var paletteIndex by mutableStateOf(0)
    private var menuApp by mutableStateOf<LaunchableApp?>(null)
    private val searchFocus = FocusRequester()
    private val paletteFocus = FocusRequester()
    private var generation = 0

    private val changes = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            query = it.getString("query").orEmpty()
            selectedIndex = it.getInt("selectedIndex")
        }
        if (hardwareKeyboard()) {
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
        }
        launcherApps = getSystemService(LauncherApps::class.java)
        favoriteRepository = FavoriteRepository(applicationContext)
        recentRepository = RecentRepository(applicationContext)
        shortcutRepository = ShortcutRepository(applicationContext)
        workspaceRepository = WorkspaceRepository(applicationContext)
        appearanceRepository = AppearanceRepository(applicationContext)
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
                shortcutRepository.slots.collect { shortcutSlots = it }
            } catch (error: RuntimeException) {
                message = "Could not load shortcuts: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        scope.launch {
            try {
                workspaceRepository.profiles.collect { workspaceProfiles = it }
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
        setContent {
            val dark = themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
            val colors = if (dark) darkColorScheme(
                    primary = Color(0xFF85B9FF),
                    primaryContainer = Color(0xFF243D5D),
                    background = Color(0xFF15191F),
                    surface = Color(0xFF1C222B),
                    onSurface = Color(0xFFE9EDF3)
                ) else lightColorScheme(
                    primary = Color(0xFF205C9E),
                    primaryContainer = Color(0xFFD9E8FF),
                    background = Color(0xFFF7F9FC),
                    surface = Color(0xFFF7F9FC)
                )
            MaterialTheme(colorScheme = colors) {
                BoxWithConstraints {
                    val compact = maxWidth < 480.dp
                    val wide = maxWidth >= 720.dp
                    val hardwareKeyboard = LocalConfiguration.current.keyboard != Configuration.KEYBOARD_NOKEYS
                    val favoriteSet = favoriteKeys.toSet()
                    val showProfiles = apps.map { it.user }.distinct().size > 1
                    val visible = visibleApps()
                    val strip = if (wide && query.isBlank()) favoriteKeys.mapNotNull { key -> apps.find { it.key == key } } else emptyList()
                    val listState = rememberLazyListState()
                    val gridState = rememberLazyGridState()
                    LaunchedEffect(selectedIndex, query, visible.size, wide) {
                        if (visible.isEmpty()) return@LaunchedEffect
                        val index = selectedIndex.coerceIn(0, visible.lastIndex)
                        if (wide) gridState.animateScrollToItem(index) else listState.animateScrollToItem(index)
                    }
                    Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().padding(if (compact) 12.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (compact) {
                            Text("Paulino Desktop", style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { paletteOpen = true; paletteQuery = ""; paletteIndex = 0 }) { Text("Commands", maxLines = 1, softWrap = false) }
                                Button(onClick = { workspaceOpen = true }) { Text("Workspaces", maxLines = 1, softWrap = false) }
                                Button(onClick = { settingsOpen = true }) { Text("Settings", maxLines = 1, softWrap = false) }
                                Button(onClick = ::refresh) { Text("Refresh", maxLines = 1, softWrap = false) }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Paulino Desktop", style = MaterialTheme.typography.headlineMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { paletteOpen = true; paletteQuery = ""; paletteIndex = 0 }) { Text("Commands") }
                                    Button(onClick = { workspaceOpen = true }) { Text("Workspaces") }
                                    Button(onClick = { settingsOpen = true }) { Text("Settings") }
                                    Button(onClick = ::refresh) { Text("Refresh") }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it; selectedIndex = 0 },
                            placeholder = { Text(if (hardwareKeyboard) "Type to search" else "Search applications") },
                            readOnly = hardwareKeyboard,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { launchSelection() }),
                            trailingIcon = if (query.isEmpty()) null else {
                                {
                                    IconButton(
                                        onClick = { query = ""; selectedIndex = 0 },
                                        modifier = Modifier.semantics { contentDescription = "Clear search" }
                                    ) { Text("✕") }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus)
                        )
                        if (loading) Text("Loading applications…")
                        message?.let { Text(it, color = if (it.startsWith("Could not")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) }
                        if (strip.isNotEmpty()) {
                            Text("Favorites · hold and drag to reorder", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(strip, key = { it.key }) { app ->
                                    FavoriteChip(app, onLaunch = { launch(app) }, onMove = { moveFavorite(app, it) })
                                }
                            }
                        }
                        Text(
                            if (compact) "${visible.size} applications" else "${visible.size} applications  ·  Ctrl+Space for commands",
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (!loading && visible.isEmpty()) Text("No matching applications")
                        if (wide) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(148.dp),
                                state = gridState,
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(visible, key = { _, app -> app.key }) { index, app ->
                                    AppCard(
                                        app = app,
                                        selected = index == selectedIndex,
                                        showProfile = showProfiles,
                                        favorite = app.key in favoriteSet,
                                        grid = true,
                                        onLaunch = { selectedIndex = index; launch(app) },
                                        onFavorite = { toggleFavorite(app) },
                                        onMenu = { selectedIndex = index; menuApp = app }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                itemsIndexed(visible, key = { _, app -> app.key }) { index, app ->
                                    AppCard(
                                        app = app,
                                        selected = index == selectedIndex,
                                        showProfile = showProfiles,
                                        favorite = app.key in favoriteSet,
                                        grid = false,
                                        onLaunch = { selectedIndex = index; launch(app) },
                                        onFavorite = { toggleFavorite(app) },
                                        onMenu = { selectedIndex = index; menuApp = app }
                                    )
                                }
                            }
                        }
                    }
                    }
                }
                if (paletteOpen) {
                    CommandPalette(
                        query = paletteQuery,
                        onQueryChange = { paletteQuery = it; paletteIndex = 0 },
                        results = paletteResults(),
                        selectedIndex = paletteIndex,
                        onMoveSelection = { delta ->
                            paletteIndex = (paletteIndex + delta).coerceIn(0, (paletteResults().size - 1).coerceAtLeast(0))
                        },
                        focusRequester = paletteFocus,
                        onDismiss = { paletteOpen = false },
                        onSelect = ::runPaletteResult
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
                        onClose = { settingsOpen = false }
                    )
                }
                menuApp?.let { app ->
                    val favorite = app.key in favoriteKeys
                    val favoriteIndex = favoriteKeys.indexOf(app.key)
                    Dialog(onDismissRequest = { menuApp = null }) {
                        Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 8.dp) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { menuApp = null; launch(app) }, modifier = Modifier.fillMaxWidth()) { Text("Launch") }
                                TextButton(onClick = { menuApp = null; toggleFavorite(app) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (favorite) "Remove favorite" else "Add favorite")
                                }
                                if (favorite) {
                                    TextButton(onClick = { moveFavorite(app, -1) }, enabled = favoriteIndex > 0, modifier = Modifier.fillMaxWidth()) { Text("Move favorite up") }
                                    TextButton(onClick = { moveFavorite(app, 1) }, enabled = favoriteIndex < favoriteKeys.lastIndex, modifier = Modifier.fillMaxWidth()) { Text("Move favorite down") }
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_SPACE) {
                paletteOpen = !paletteOpen
                if (paletteOpen) { paletteQuery = ""; paletteIndex = 0 }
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
                        results.getOrNull(paletteIndex)?.let(::runPaletteResult)
                        return true
                    }
                    KeyEvent.KEYCODE_ESCAPE -> { paletteOpen = false; return true }
                    KeyEvent.KEYCODE_DEL -> if (paletteQuery.isNotEmpty() && hardwareKeyboard()) {
                        paletteQuery = paletteQuery.dropLast(1)
                        paletteIndex = 0
                        return true
                    }
                }
                if (hardwareKeyboard()) typedCharacter(event)?.let { character ->
                    paletteQuery += character
                    paletteIndex = 0
                    return true
                }
            }
            if (workspaceOpen || settingsOpen) return super.dispatchKeyEvent(event)
            val visible = visibleApps()
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_DOWN -> if (visible.isNotEmpty()) {
                    selectedIndex = (selectedIndex + 1).coerceAtMost(visible.lastIndex)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> if (visible.isNotEmpty()) {
                    selectedIndex = (selectedIndex - 1).coerceAtLeast(0)
                    return true
                }
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (visible.isNotEmpty()) {
                    launchSelection()
                    return true
                }
                KeyEvent.KEYCODE_ESCAPE -> if (query.isNotEmpty()) {
                    query = ""
                    selectedIndex = 0
                    return true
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("query", query)
        outState.putInt("selectedIndex", selectedIndex)
    }

    override fun onStart() {
        super.onStart()
        launcherApps.registerCallback(changes, Handler(Looper.getMainLooper()))
        refresh()
    }

    override fun onStop() {
        launcherApps.unregisterCallback(changes)
        super.onStop()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refresh() {
        val request = ++generation
        scope.launch {
            loading = true
            try {
                val loaded = withContext(Dispatchers.IO) {
                    launcherApps.profiles.flatMap { user ->
                        try {
                            launcherApps.getActivityList(null, user).map { info ->
                                val icon = try { info.getIcon(0)?.toBitmap(96, 96)?.asImageBitmap() } catch (_: RuntimeException) { null }
                                LaunchableApp(info.label.toString(), info.componentName, user, icon, profileLabel(user))
                            }
                        } catch (_: SecurityException) { emptyList() }
                    }
                }
                if (request == generation) {
                    apps = loaded.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
                    message = null
                }
            } catch (error: RuntimeException) {
                if (request == generation) message = "Could not load applications: ${error.message ?: error.javaClass.simpleName}"
            } finally {
                if (request == generation) loading = false
            }
        }
    }

    private fun profileLabel(user: UserHandle): String {
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            val type = try {
                launcherApps.getLauncherUserInfo(user)?.userType
            } catch (_: RuntimeException) {
                null
            }
            when (type) {
                UserManager.USER_TYPE_PROFILE_MANAGED -> return "Work"
                UserManager.USER_TYPE_PROFILE_PRIVATE -> return "Private"
                UserManager.USER_TYPE_PROFILE_CLONE -> return "Clone"
            }
        }
        return if (user == Process.myUserHandle()) "Personal" else "Profile"
    }

    private fun launch(app: LaunchableApp) {
        scope.launch {
            when (val outcome = openApp(app)) {
                is OpenResult.Here -> message = null
                is OpenResult.OtherDisplay -> message = "Opened ${app.label} on the phone."
                is OpenResult.Failed -> message = "Could not open ${app.label}: ${outcome.detail}"
            }
        }
    }

    private suspend fun openApp(app: LaunchableApp): OpenResult {
        val requestedDisplay = display?.displayId
        val options = if (requestedDisplay != null && requestedDisplay != Display.DEFAULT_DISPLAY) {
            ActivityOptions.makeBasic().setLaunchDisplayId(requestedDisplay).toBundle()
        } else null
        return try {
            launcherApps.startMainActivity(app.component, app.user, null, options)
            recentRepository.remember(app.key)
            OpenResult.Here
        } catch (error: RuntimeException) {
            if (options == null) OpenResult.Failed(error.message ?: error.javaClass.simpleName)
            else try {
                launcherApps.startMainActivity(app.component, app.user, null, null)
                recentRepository.remember(app.key)
                OpenResult.OtherDisplay
            } catch (fallback: RuntimeException) {
                OpenResult.Failed(fallback.message ?: fallback.javaClass.simpleName)
            }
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

    private fun launchSelection() {
        val visible = visibleApps()
        if (visible.isNotEmpty()) launch(visible[selectedIndex.coerceIn(0, visible.lastIndex)])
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

    private fun paletteResults(): List<PaletteResult> {
        val commands = listOf(
            PaletteResult("refresh", "Refresh applications", "Command") { refresh() },
            PaletteResult("catalog", "Show all applications", "Command") {
                query = ""
                selectedIndex = 0
                searchFocus.requestFocus()
            },
            PaletteResult("workspaces", "Open workspaces", "Command") { workspaceOpen = true },
            PaletteResult("settings", "Open settings", "Command") { settingsOpen = true }
        ) + workspaceProfiles.map { profile ->
            PaletteResult("workspace:${profile.id}", "Activate ${profile.name}", "Workspace") { launchWorkspace(profile) }
        }
        val launchTargets = apps.map { app ->
            PaletteResult("app:${app.key}", app.label, app.component.packageName) { launch(app) }
        }
        val pinned = favoriteKeys.toSet()
        return (
            AppSearch.filter(commands, paletteQuery, { it.title }, { it.detail }) +
                AppSearch.filter(launchTargets, paletteQuery, { it.title }, { it.detail }, { it.id.removePrefix("app:") in pinned })
            ).take(12)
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
        message = "Opening ${profile.name}…"
        workspaceLaunchJob = scope.launch {
            val onPhone = mutableListOf<String>()
            val failed = mutableListOf<String>()
            var started = 0
            profile.appKeys.forEachIndexed { index, key ->
                val app = byKey[key]
                if (app == null) failed += "unavailable app"
                else when (val outcome = openApp(app)) {
                    is OpenResult.Here -> started++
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
                if (failed.isNotEmpty()) append(" Could not open: ${failed.joinToString()}.")
            }
        }
    }
}

private sealed class OpenResult {
    data object Here : OpenResult()
    data object OtherDisplay : OpenResult()
    data class Failed(val detail: String) : OpenResult()
}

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

data class LaunchableApp(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap?,
    val profileLabel: String
) {
    val key: String get() = "${user.hashCode()}:${component.flattenToString()}"
}

@Composable
private fun FavoriteChip(app: LaunchableApp, onLaunch: () -> Unit, onMove: (Int) -> Unit) {
    var accum = 0f
    Column(
        modifier = Modifier.width(96.dp).pointerHoverIcon(PointerIcon.Hand).pointerInput(app.key) {
            detectDragGesturesAfterLongPress(
                onDragEnd = { accum = 0f },
                onDragCancel = { accum = 0f },
                onDrag = { change, drag ->
                    change.consume()
                    accum += drag.x
                    val step = 72.dp.toPx()
                    when {
                        accum >= step -> { onMove(1); accum = 0f }
                        accum <= -step -> { onMove(-1); accum = 0f }
                    }
                }
            )
        }.clickable(onClick = onLaunch).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(40.dp)) }
        Text(app.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppCard(
    app: LaunchableApp,
    selected: Boolean,
    showProfile: Boolean,
    favorite: Boolean,
    grid: Boolean,
    onLaunch: () -> Unit,
    onFavorite: () -> Unit,
    onMenu: () -> Unit
) {
    val interaction = remember(app.key) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val detail = if (showProfile) "${app.profileLabel} · ${app.component.packageName}" else app.component.packageName
    Surface(
        modifier = Modifier.fillMaxWidth().onSecondaryClick(onMenu),
        color = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            hovered -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        }
    ) {
        if (grid) {
            Column(
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(interactionSource = interaction, indication = null, onClick = onLaunch).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(48.dp)) }
                Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = onFavorite) { Text(if (favorite) "★" else "☆") }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).pointerHoverIcon(PointerIcon.Hand).clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onLaunch
                    ).padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(28.dp)) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(
                    onClick = onFavorite,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).semantics {
                        contentDescription = if (favorite) "Remove ${app.label} from favorites" else "Add ${app.label} to favorites"
                    }
                ) { Text(if (favorite) "★" else "☆") }
            }
        }
    }
}
