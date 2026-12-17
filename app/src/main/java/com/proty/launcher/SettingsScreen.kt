package com.proty.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen(
    state: LauncherState, chooseWallpaper: () -> Unit, chooseForeground: () -> Unit,
    generateDepth: () -> Unit, setSystemWallpaper: () -> Unit, addSticker: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Make it yours", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(4.dp))
            Text("Settings", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
        }
        item {
            SettingCard("Default launcher", Icons.Rounded.Home, Sun) {
                Text("Set Proty as your Android home app. All launchable apps on your current profile are discovered automatically.")
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Choose home app", state::selectHome)
            }
        }
        item {
            SettingCard("Home layout", Icons.Rounded.GridView, Honey) {
                Text("Grid columns", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 3, 4, 5, 6, 8).forEach { c ->
                        FilterChip(state.columns == c, { state.changeColumns(c) }, label = { Text(if (c == 0) "Auto" else c.toString()) })
                    }
                }
                Text("Auto adapts to your screen; large choices are clamped to keep icons tappable.", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                PrecisionSlider("Icon size", state.iconSize, 36f..92f, state::resizeIcons, "${state.iconSize.toInt()} dp", delta = 4f)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Original", "Round", "Squircle", "Square").forEach { shape ->
                        FilterChip(state.iconShape == shape, { state.changeShape(shape) }, label = { Text(shape, maxLines = 1) })
                    }
                }
                ToggleRow("App names", "Show labels on the home screen", state.labels, state::toggleLabels)
                ToggleRow("Clock", "Show time and date", state.showClock, state::toggleClock)
                Divider(color = Edge)
                TextButton(onClick = state::sortApps) { Icon(Icons.Rounded.SortByAlpha, null); Spacer(Modifier.width(8.dp)); Text("Sort home apps A–Z") }
            }
        }
        item {
            SettingCard("Wallpaper & depth", Icons.Rounded.Wallpaper, Sky) {
                Box(Modifier.fillMaxWidth().height(156.dp).clip(CardShape).background(Mint), contentAlignment = Alignment.Center) {
                    if (state.wallpaper != null) {
                        Image(state.wallpaper!!, "Wallpaper preview", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.wallpaperDim)))
                        Text("09:41", color = Color.White, fontSize = 32.sp, modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
                        if (state.depthEnabled && !state.reducedEffects) state.foreground?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Landscape, null, Modifier.size(44.dp), tint = Leaf)
                        Text("Natural background")
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Choose wallpaper", chooseWallpaper, enabled = !state.busy)
                if (state.wallpaper != null) {
                    PrecisionSlider("Wallpaper dim", state.wallpaperDim * 100f, 0f..65f, { state.dim(it / 100f) }, "${(state.wallpaperDim * 100).toInt()}%", delta = 5f)
                    ToggleRow("Depth layer", "Place the cutout in front of the clock", state.depthEnabled, state::toggleDepth, enabled = state.foreground != null && !state.busy)
                    Button(onClick = generateDepth, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                        if (state.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Rounded.AutoAwesome, null)
                        Spacer(Modifier.width(8.dp)); Text(if (state.busy) "Working…" else "Detect subject")
                    }
                    if (state.busy) Text("Preparing image or subject model…", style = MaterialTheme.typography.bodyMedium)
                    Text("Optional on-device Google Play Services model. A transparent foreground PNG matching your wallpaper also works without the model.", color = SecondaryInk, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = chooseForeground, enabled = !state.busy) { Text("Import foreground PNG") }
                    TextButton(onClick = setSystemWallpaper, enabled = !state.busy) { Text("Also set Android wallpaper") }
                    TextButton(onClick = state::removeWallpaper, enabled = !state.busy) { Text("Use Natural background") }
                }
            }
        }
        item {
            SettingCard("Stickers", Icons.Rounded.EmojiEmotions, Lilac) {
                Text("Add emoji or your own images. Move and resize them in home edit mode.")
                Spacer(Modifier.height(10.dp)); PrimaryButton("Add a sticker", addSticker)
            }
        }
        item {
            SettingCard("Performance & accessibility", Icons.Rounded.Speed, Mint) {
                ToggleRow("Reduced effects", "Disable gradient washes, depth and shadows", state.reducedEffects, state::toggleEffects)
                ToggleRow("Reduced motion", "Remove tab transitions and animated recent navigation", state.reducedMotion, state::toggleMotion)
            }
        }
        item {
            SettingCard("About Proty", Icons.Rounded.Info, Peach) {
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                Text("Open-source launcher · Apache 2.0", style = MaterialTheme.typography.bodyMedium)
                Text("App layout, launch history and photos stay on your device. The recent-app deck is not Android's system task manager.", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
            }
        }
    }
}

@Composable
private fun SettingCard(title: String, icon: ImageVector, tint: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Paper, shape = CardShape, border = androidx.compose.foundation.BorderStroke(1.dp, Edge), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(tint), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = Ink, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Sun, contentColor = Ink)) { Text(text) }
}
@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, change: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
        }
        Switch(checked = checked, onCheckedChange = change, enabled = enabled)
    }
}
@Composable
private fun PrecisionSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, valueLabel: String, delta: Float) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(valueLabel, style = MaterialTheme.typography.labelLarge)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - delta).coerceIn(range)) }, enabled = value > range.start) { Icon(Icons.Rounded.Remove, "Decrease $label") }
            Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
            IconButton(onClick = { onChange((value + delta).coerceIn(range)) }, enabled = value < range.endInclusive) { Icon(Icons.Rounded.Add, "Increase $label") }
        }
    }
}

@Composable
internal fun AppOptions(state: LauncherState, app: Launchable, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose, containerColor = Paper,
        title = { Row(verticalAlignment = Alignment.CenterVertically) {
            Image(app.icon, null, Modifier.size(42.dp)); Spacer(Modifier.width(12.dp)); Text(app.name, maxLines = 2)
        } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val individual = state.sizes[app.key]
                PrecisionSlider("Icon size", individual ?: state.iconSize, 36f..92f,
                    { state.appSize(app.key, it) }, "${(individual ?: state.iconSize).toInt()} dp", 4f)
                TextButton(onClick = { state.appSize(app.key, null) }) { Text("Use global size") }
                HorizontalDivider(color = Edge)
                ActionRow(if (app.key in state.favorites) "Remove from dock" else "Pin to dock", Icons.Rounded.Star) { state.toggleFavorite(app.key); onClose() }
                ActionRow(if (app.key in state.hidden) "Show on home" else "Hide from home",
                    if (app.key in state.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff) { state.toggleHidden(app.key); onClose() }
                ActionRow("App info", Icons.Rounded.Info) { state.appInfo(app); onClose() }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
    )
}
@Composable
private fun ActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Leaf); Spacer(Modifier.width(12.dp)); Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
@Composable
internal fun StickerPicker(state: LauncherState, close: () -> Unit, chooseImage: () -> Unit) {
    val symbols = listOf("🌻", "🌿", "🌙", "✨", "☁️", "🪴", "🦋", "🍓", "⭐", "💛", "🐈", "🍄", "🎧", "🪐", "🌈", "🫧")
    var custom by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, containerColor = Paper, title = { Text("Stickers") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                symbols.chunked(4).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.forEach { emoji ->
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(Honey)
                                .clickable { state.addSticker(emoji); close() }, contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 28.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(custom, { if (it.length <= 12) custom = it }, label = { Text("Custom text / emoji") }, singleLine = true)
                TextButton(onClick = chooseImage) { Icon(Icons.Rounded.Image, null); Spacer(Modifier.width(8.dp)); Text("Import photo or PNG") }
            }
        },
        confirmButton = { TextButton(onClick = { state.addSticker(custom.trim()); close() }, enabled = custom.isNotBlank()) { Text("Add custom") } },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } }
    )
}
@Composable
internal fun StickerOptions(state: LauncherState, sticker: Sticker, close: () -> Unit) {
    AlertDialog(onDismissRequest = close, containerColor = Paper, title = { Text("Edit sticker") },
        text = {
            Column {
                PrecisionSlider("Sticker size", sticker.size, 36f..200f, { size -> state.updateSticker(sticker.id, { it.copy(size = size) }) }, "${sticker.size.toInt()} dp", 8f)
                TextButton(onClick = { state.deleteSticker(sticker.id); close() }) { Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(8.dp)); Text("Remove sticker") }
            }
        }, confirmButton = { TextButton(onClick = close) { Text("Done") } })
}
