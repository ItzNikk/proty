package com.proty.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class Tab(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home), Apps("Apps", Icons.Rounded.Apps),
    Recent("Recent", Icons.Rounded.Layers), Settings("Settings", Icons.Rounded.Settings)
}
private data class AppEdit(val app: Launchable)

@Composable
fun ProtyApp(
    state: LauncherState, onHomeReset: (() -> Unit) -> Unit,
    chooseWallpaper: () -> Unit, chooseForeground: () -> Unit, chooseSticker: () -> Unit,
    generateDepth: () -> Unit, setSystemWallpaper: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AppEdit?>(null) }
    var stickerDialog by rememberSaveable { mutableStateOf(false) }
    var editStickerId by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val homeGrid = rememberLazyGridState()
    val appsGrid = rememberLazyGridState()
    SideEffect { onHomeReset { tab = Tab.Home; editing = false; selected = null; stickerDialog = false; editStickerId = null } }
    BackHandler(tab != Tab.Home || editing) {
        if (editing) editing = false else tab = Tab.Home
    }
    LaunchedEffect(state.message) { if (state.message.isNotEmpty()) { snackbar.showSnackbar(state.message); state.clearMessage() } }
    NaturalCanvas(state.reducedEffects) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val wide = maxWidth >= 840.dp
            val widthDp = maxWidth.value.toInt()
            Row(Modifier.fillMaxSize()) {
                if (wide) Navigation(tab, editing, state, vertical = true, onSelect = { tab = it; editing = false })
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    val transitionContent: @Composable (Tab) -> Unit = { current ->
                        when (current) {
                            Tab.Home -> HomeScreen(state, homeGrid, editing, { editing = !editing }, { selected = AppEdit(it) },
                                { stickerDialog = true }, { editStickerId = it }, { tab = Tab.Apps }, widthDp - if (wide) 104 else 0)
                            Tab.Apps -> LibraryScreen(state, appsGrid, { selected = AppEdit(it) }, widthDp - if (wide) 104 else 0)
                            Tab.Recent -> RecentScreen(state)
                            Tab.Settings -> SettingsScreen(state, chooseWallpaper, chooseForeground, generateDepth, setSystemWallpaper,
                                { tab = Tab.Home; editing = true; stickerDialog = true })
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (state.reducedMotion) transitionContent(tab)
                        else Crossfade(tab, animationSpec = tween(180), label = "destinations") { transitionContent(it) }
                    }
                    if (!wide) Navigation(tab, editing, state, vertical = false, onSelect = { tab = it; editing = false })
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (wide) 16.dp else 86.dp))
        }
    }
    selected?.let { edit ->
        AppOptions(state, edit.app, onClose = { selected = null })
    }
    if (stickerDialog) StickerPicker(state, { stickerDialog = false }, { stickerDialog = false; chooseSticker() })
    editStickerId?.let { id ->
        state.stickers.find { it.id == id }?.let { sticker ->
            StickerOptions(state, sticker, { editStickerId = null })
        }
    }
}

@Composable
private fun Navigation(tab: Tab, editing: Boolean, state: LauncherState, vertical: Boolean, onSelect: (Tab) -> Unit) {
    Surface(
        color = Paper.copy(alpha = .97f), shape = RoundedCornerShape(28.dp),
        shadowElevation = if (state.reducedEffects) 0.dp else 3.dp,
        modifier = if (vertical) Modifier.padding(12.dp).width(80.dp).fillMaxHeight()
                   else Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp, top = 4.dp).fillMaxWidth()
    ) {
        if (vertical) Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Tab.entries.forEach { NavItem(it, tab == it, { onSelect(it) }, Modifier.fillMaxWidth()) }
        } else Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Tab.entries.forEach { NavItem(it, tab == it, { onSelect(it) }, Modifier.weight(1f)) }
        }
    }
}
@Composable
private fun NavItem(tab: Tab, active: Boolean, click: () -> Unit, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(if (active) Selected else Color.Transparent)
        .clickable(role = Role.Tab, onClick = click).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(tab.icon, contentDescription = null, tint = Ink, modifier = Modifier.size(23.dp))
        Text(tab.title, style = MaterialTheme.typography.labelSmall, color = Ink, maxLines = 1)
    }
}

@Composable
private fun TopTitle(title: String, detail: String? = null, action: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            if (detail != null) Text(detail, color = SecondaryInk, style = MaterialTheme.typography.bodyMedium)
        }
        action()
    }
}
@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit, sunny: Boolean = false) {
    Surface(shape = CircleShape, color = if (sunny) Sun else Paper, modifier = Modifier.size(48.dp), onClick = onClick) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, description, tint = Ink, modifier = Modifier.size(23.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    state: LauncherState, grid: LazyGridState, editing: Boolean, toggleEdit: () -> Unit,
    onAppOptions: (Launchable) -> Unit, onSticker: () -> Unit, onStickerEdit: (String) -> Unit,
    onApps: () -> Unit, width: Int
) {
    val homeApps = state.homeApps()
    val cols = LayoutRules.columns(width, state.columns)
    var time by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { time = LocalDateTime.now(); delay(15_000) } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("proty.", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), color = Leaf)
            if (editing) RoundAction(Icons.Rounded.Add, "Add sticker", onSticker, sunny = true)
            if (editing) Spacer(Modifier.width(8.dp))
            RoundAction(if (editing) Icons.Rounded.Check else Icons.Rounded.Edit, if (editing) "Finish editing" else "Edit home", toggleEdit, sunny = editing)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(28.dp))) {
            val photo = state.wallpaper
            val compactHeight = maxHeight < 440.dp
            val heroHeight = if (!state.showClock) 0.dp else if (compactHeight) 88.dp else 144.dp
            if (photo != null) {
                Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.wallpaperDim)))
            } else {
                Box(Modifier.fillMaxSize().background(Paper.copy(alpha = .42f)))
            }
            if (state.showClock) {
                Column(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    val photoColor = if (photo == null) Ink else Color.White
                    Text(time.format(DateTimeFormatter.ofPattern("EEE, d MMM")), color = photoColor, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                    Text(time.format(DateTimeFormatter.ofPattern("HH:mm")), color = photoColor,
                        fontSize = if (compactHeight) 34.sp else 58.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, lineHeight = if (compactHeight) 40.sp else 66.sp)
                    if (!compactHeight) Text(if (time.hour < 12) "Good morning" else if (time.hour < 18) "Good afternoon" else "Good evening",
                        color = photoColor.copy(alpha = .92f), style = MaterialTheme.typography.bodyMedium)
                }
            }
            // Render the isolated subject over the clock, below interactive icons.
            if (photo != null && state.depthEnabled && !state.reducedEffects) {
                state.foreground?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(heroHeight))
                if (editing) Surface(color = Honey, shape = RoundedCornerShape(12.dp), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Drag icons to reorder • tap an icon for options", Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
                }
                if (!state.loaded) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else if (homeApps.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(onClick = onApps) { Text("Browse installed apps") }
                } else AppGrid(state, homeApps, grid, cols, editing, false, onAppOptions, Modifier.weight(1f), photo != null)
            }
            // Stickers are decorative when not editing; only edit mode intercepts touch.
            val density = LocalDensity.current
            val areaW = with(density) { maxWidth.toPx() }
            val areaH = with(density) { maxHeight.toPx() }
            state.stickers.forEach { sticker ->
                key(sticker.id) {
                    val size = sticker.size.dp.coerceAtMost(maxWidth).coerceAtMost(maxHeight)
                    val sizePx = with(density) { size.toPx() }
                    val rangeW = (areaW - sizePx).coerceAtLeast(1f)
                    val rangeH = (areaH - sizePx).coerceAtLeast(1f)
                    var dragPosition by remember(sticker.id) { mutableStateOf<Offset?>(null) }
                    val current = dragPosition ?: Offset(sticker.x * rangeW, sticker.y * rangeH)
                    val latestSticker by rememberUpdatedState(sticker)
                    val interaction = if (editing) Modifier.border(1.dp, Leaf, RoundedCornerShape(12.dp))
                        .pointerInput(sticker.id, rangeW, rangeH) {
                            detectDragGestures(
                                onDragStart = { dragPosition = Offset(latestSticker.x * rangeW, latestSticker.y * rangeH) },
                                onDragEnd = {
                                    dragPosition?.let { p -> state.updateSticker(sticker.id, { it.copy(x = p.x / rangeW, y = p.y / rangeH) }) }
                                    dragPosition = null
                                }, onDragCancel = { dragPosition = null }
                            ) { change, amount ->
                                change.consume()
                                val p = (dragPosition ?: current) + amount
                                dragPosition = Offset(p.x.coerceIn(0f, rangeW), p.y.coerceIn(0f, rangeH))
                            }
                        }.clickable { onStickerEdit(sticker.id) } else Modifier
                    Box(Modifier.offset { IntOffset(current.x.roundToInt(), current.y.roundToInt()) }.size(size).then(interaction),
                        contentAlignment = Alignment.Center) {
                        if (sticker.image) state.stickerImages[sticker.id]?.let { Image(it, "Photo sticker", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                        else Text(sticker.text, fontSize = (sticker.size * .68f).sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (state.favoriteApps().isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clip(CardShape).background(Paper.copy(alpha = .95f)).padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                state.favoriteApps().forEach { app ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AppTile(state, app, 44f, editing, false, false, { onAppOptions(app) }, Modifier, maxAllowed = 54f)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGrid(
    state: LauncherState, apps: List<Launchable>, grid: LazyGridState, cols: Int, editing: Boolean,
    library: Boolean, onOptions: (Launchable) -> Unit, modifier: Modifier = Modifier, photo: Boolean = false
) {
    LazyVerticalGrid(columns = GridCells.Fixed(cols), state = grid, modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items(apps, key = { it.key }) { app ->
            var translation by remember { mutableStateOf(Offset.Zero) }
            var dragging by remember { mutableStateOf(false) }
            val drag = if (editing && !library) Modifier.pointerInput(app.key) {
                detectDragGestures(
                    onDragStart = { translation = Offset.Zero; dragging = true },
                    onDragCancel = { translation = Offset.Zero; dragging = false },
                    onDragEnd = {
                        val own = grid.layoutInfo.visibleItemsInfo.find { it.key == app.key }
                        if (own != null) {
                            val p = Offset(own.offset.x + own.size.width / 2f, own.offset.y + own.size.height / 2f) + translation
                            val target = grid.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                p.x >= item.offset.x && p.x < item.offset.x + item.size.width &&
                                    p.y >= item.offset.y && p.y < item.offset.y + item.size.height
                            }
                            (target?.key as? String)?.let { state.move(app.key, it) }
                        }
                        translation = Offset.Zero; dragging = false
                    }
                ) { change, amount -> change.consume(); translation += amount }
            } else Modifier
            BoxWithConstraints(Modifier.fillMaxWidth().zIndex(if (dragging) 2f else 0f)
                .graphicsLayer { translationX = translation.x; translationY = translation.y; if (dragging) { scaleX = 1.05f; scaleY = 1.05f } }.then(drag)) {
                AppTile(state, app, state.sizes[app.key] ?: state.iconSize, editing, library, photo,
                    { onOptions(app) }, Modifier.fillMaxWidth(), maxAllowed = (maxWidth.value - 8f).coerceAtLeast(36f))
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppTile(state: LauncherState, app: Launchable, size: Float, editing: Boolean, library: Boolean, photo: Boolean,
                    options: () -> Unit, modifier: Modifier, maxAllowed: Float) {
    val shape = when (state.iconShape) {
        "Round" -> CircleShape
        "Squircle" -> RoundedCornerShape(24)
        "Square" -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(0.dp)
    }
    Column(modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(
        onClick = { if (editing) options() else state.launch(app) }, onLongClick = options
    ).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size.coerceAtMost(maxAllowed).dp.coerceAtLeast(36.dp)), contentAlignment = Alignment.Center) {
            Image(app.icon, app.name, Modifier.fillMaxSize().clip(shape), contentScale = ContentScale.Fit)
            if (editing) Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Sun), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(12.dp), tint = Ink)
            }
        }
        if (state.labels || library) {
            Text(app.name, Modifier.padding(top = 3.dp).then(if (photo) Modifier.clip(RoundedCornerShape(6.dp)).background(Paper.copy(alpha=.94f)).padding(horizontal=3.dp) else Modifier),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ink)
        }
        if (library && app.key in state.hidden) Text("Hidden", color = SecondaryInk, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun LibraryScreen(state: LauncherState, grid: LazyGridState, onOptions: (Launchable) -> Unit, width: Int) {
    var query by rememberSaveable { mutableStateOf("") }
    var hiddenOnly by rememberSaveable { mutableStateOf(false) }
    val result = state.apps.filter { (!hiddenOnly || it.key in state.hidden) && it.name.contains(query, ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        TopTitle("All apps", "${state.apps.size} installed")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            singleLine = true, placeholder = { Text("Search apps") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Clear search") } },
            shape = RoundedCornerShape(20.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Paper, focusedContainerColor = Paper))
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !hiddenOnly, onClick = { hiddenOnly = false }, label = { Text("All") })
            FilterChip(selected = hiddenOnly, onClick = { hiddenOnly = true }, label = { Text("Hidden (${state.hidden.size})") })
        }
        if (result.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(if (hiddenOnly) "No hidden apps" else "No matching apps")
        } else AppGrid(state, result, grid, LayoutRules.columns(width, state.columns), false, true, onOptions,
            Modifier.weight(1f).padding(horizontal = 12.dp))
    }
}

@Composable
private fun RecentScreen(state: LauncherState) {
    val recent = state.recentApps()
    val pager = rememberPagerState(pageCount = { recent.size })
    val scope = rememberCoroutineScope()
    val colors = listOf(Mint, Lilac, Sky, Peach, Honey)
    Column(Modifier.fillMaxSize()) {
        TopTitle("Recent", "Apps opened through Proty") {
            if (recent.isNotEmpty()) RoundAction(Icons.Rounded.DeleteSweep, "Clear recent history", state::clearRecents)
        }
        if (recent.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(color = Sun, shape = CircleShape, modifier = Modifier.size(80.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Layers, null, Modifier.size(36.dp)) }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Nothing recent yet", style = MaterialTheme.typography.headlineSmall)
                    Text("Open an app from Proty to see it here.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            }
        } else {
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 34.dp),
                pageSpacing = 18.dp, key = { recent[it].key }) { index ->
                val app = recent[index]
                Box(Modifier.fillMaxWidth().heightIn(max = 440.dp).fillMaxHeight().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().offset(x = 11.dp, y = 12.dp).clip(RoundedCornerShape(34.dp)).background(colors[(index + 2) % colors.size]))
                    Box(Modifier.fillMaxSize().offset(x = 5.dp, y = 6.dp).clip(RoundedCornerShape(34.dp)).background(colors[(index + 1) % colors.size]))
                    Surface(onClick = { state.launch(app) }, color = Paper, shape = RoundedCornerShape(34.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Edge),
                        shadowElevation = if (state.reducedEffects) 0.dp else 3.dp, modifier = Modifier.fillMaxSize()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Image(app.icon, null, Modifier.size(34.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(app.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton({ state.dismissRecent(app.key) }) { Icon(Icons.Rounded.Close, "Remove from history") }
                            }
                            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors[index % colors.size]), contentAlignment = Alignment.Center) {
                                Image(app.icon, app.name, Modifier.size(100.dp))
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Open app", style = MaterialTheme.typography.labelLarge)
                                Icon(Icons.Rounded.ArrowForward, null, Modifier.padding(start = 8.dp).size(20.dp))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                IconButton(onClick = { scope.launch { if (state.reducedMotion) pager.scrollToPage((pager.currentPage-1).coerceAtLeast(0)) else pager.animateScrollToPage((pager.currentPage-1).coerceAtLeast(0)) } }, enabled = pager.currentPage > 0) { Icon(Icons.Rounded.ChevronLeft, "Previous app") }
                Text("${(pager.currentPage + 1).coerceAtMost(recent.size)} / ${recent.size}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = { scope.launch { if (state.reducedMotion) pager.scrollToPage((pager.currentPage+1).coerceAtMost(recent.lastIndex)) else pager.animateScrollToPage((pager.currentPage+1).coerceAtMost(recent.lastIndex)) } }, enabled = pager.currentPage < recent.lastIndex) { Icon(Icons.Rounded.ChevronRight, "Next app") }
            }
        }
        Text("Android keeps its own system Recents separate.", Modifier.fillMaxWidth().padding(12.dp), color = SecondaryInk, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
    }
}
