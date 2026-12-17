package com.proty.launcher

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.max

data class Launchable(val key: String, val name: String, val packageName: String, val icon: ImageBitmap)
data class Sticker(
    val id: String, val text: String, val image: Boolean = false,
    val x: Float = .72f, val y: Float = .18f, val size: Float = 76f
)

class LauncherState(private val context: Context) {
    private val prefs = context.getSharedPreferences("proty", Context.MODE_PRIVATE)
    var apps by mutableStateOf<List<Launchable>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set
    var order by mutableStateOf(readList("order")); private set
    var favorites by mutableStateOf(readList("favorites")); private set
    var hidden by mutableStateOf(readList("hidden")); private set
    var recent by mutableStateOf(readList("recent")); private set
    var sizes by mutableStateOf(readSizes()); private set
    var stickers by mutableStateOf(readStickers()); private set
    var columns by mutableStateOf(prefs.getInt("columns", 0)); private set
    var iconSize by mutableStateOf(prefs.getFloat("iconSize", 54f)); private set
    var iconShape by mutableStateOf(prefs.getString("iconShape", "Original") ?: "Original"); private set
    var labels by mutableStateOf(prefs.getBoolean("labels", true)); private set
    var showClock by mutableStateOf(prefs.getBoolean("clock", true)); private set
    var reducedEffects by mutableStateOf(prefs.getBoolean("reducedEffects", false)); private set
    var reducedMotion by mutableStateOf(prefs.getBoolean("reducedMotion", false)); private set
    var wallpaperDim by mutableStateOf(prefs.getFloat("wallpaperDim", .18f)); private set
    var depthEnabled by mutableStateOf(prefs.getBoolean("depth", false)); private set
    var wallpaper by mutableStateOf<ImageBitmap?>(null); private set
    var foreground by mutableStateOf<ImageBitmap?>(null); private set
    var stickerImages by mutableStateOf<Map<String, ImageBitmap>>(emptyMap()); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf(""); private set
    private var wallpaperSource: Bitmap? = null
    private var mediaGeneration = 0
    private val photoFile get() = File(context.filesDir, "wallpaper.png")
    private val foregroundFile get() = File(context.filesDir, "foreground.png")

    private fun readList(key: String): List<String> = runCatching {
        val a = JSONArray(prefs.getString(key, "[]") ?: "[]")
        List(a.length()) { a.getString(it) }
    }.getOrDefault(emptyList())
    private fun writeList(key: String, value: List<String>) {
        prefs.edit().putString(key, JSONArray(value).toString()).apply()
    }
    private fun readSizes(): Map<String, Float> = runCatching {
        val obj = JSONObject(prefs.getString("sizes", "{}") ?: "{}")
        obj.keys().asSequence().associateWith { obj.getDouble(it).toFloat() }
    }.getOrDefault(emptyMap())
    private fun readStickers(): List<Sticker> = runCatching {
        val a = JSONArray(prefs.getString("stickers", "[]") ?: "[]")
        List(a.length()) {
            val o = a.getJSONObject(it)
            Sticker(o.getString("id"), o.optString("text"), o.optBoolean("image"),
                o.optDouble("x", .72).toFloat(), o.optDouble("y", .18).toFloat(),
                o.optDouble("size", 76.0).toFloat())
        }
    }.getOrDefault(emptyList())
    private fun saveStickers() {
        val a = JSONArray()
        stickers.forEach { a.put(JSONObject().put("id", it.id).put("text", it.text).put("image", it.image)
            .put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("size", it.size.toDouble())) }
        prefs.edit().putString("stickers", a.toString()).apply()
    }

    suspend fun scan(invalidateIcons: Boolean = false) {
        val cached = if (invalidateIcons) emptyMap() else apps.associateBy { it.key }
        val found = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0).mapNotNull { info ->
                runCatching {
                    val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                    if (component.packageName == context.packageName) return@mapNotNull null
                    cached[component.flattenToString()]?.let { return@mapNotNull it }
                    val drawable = info.loadIcon(pm)
                    val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
                    drawable.setBounds(0, 0, 144, 144)
                    drawable.draw(Canvas(bitmap))
                    Launchable(component.flattenToString(), info.loadLabel(pm).toString(),
                        component.packageName, bitmap.asImageBitmap())
                }.getOrNull()
            }.distinctBy { it.key }.sortedBy { it.name.lowercase() }
        }
        if (apps != found) apps = found
        order = LayoutRules.reconcile(order, found.map { it.key })
        writeList("order", order)
        val installed = found.map { it.key }.toSet()
        hidden = hidden.filter { it in installed }; writeList("hidden", hidden)
        favorites = favorites.filter { it in installed }; writeList("favorites", favorites)
        recent = recent.filter { it in installed }; writeList("recent", recent)
        loaded = true
    }

    fun homeApps(): List<Launchable> {
        val byKey = apps.associateBy { it.key }
        return order.filter { it !in hidden }.mapNotNull(byKey::get)
    }
    fun favoriteApps(): List<Launchable> = favorites.mapNotNull { id -> apps.find { it.key == id } }
    fun recentApps(): List<Launchable> = recent.mapNotNull { id -> apps.find { it.key == id } }
    fun launch(app: Launchable) {
        try {
            val component = ComponentName.unflattenFromString(app.key) ?: return
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            recent = LayoutRules.recent(recent, app.key); writeList("recent", recent)
        } catch (_: Exception) { message = "This app could not be opened." }
    }
    fun appInfo(app: Launchable) {
        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.packageName))) }
    }
    fun selectHome() {
        runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            .onFailure { message = "Open Android Settings and select Default apps → Home app." }
    }
    fun toggleFavorite(key: String) {
        if (key !in favorites && favorites.size >= 5) { message = "The dock fits five apps. Remove one first."; return }
        favorites = if (key in favorites) favorites - key else favorites + key
        writeList("favorites", favorites)
    }
    fun toggleHidden(key: String) {
        hidden = if (key in hidden) hidden - key else hidden + key
        if (key in hidden) { favorites = favorites - key; writeList("favorites", favorites) }
        writeList("hidden", hidden)
    }
    fun move(from: String, to: String) { order = LayoutRules.move(order, from, to); writeList("order", order) }
    fun sortApps() { order = apps.map { it.key }; writeList("order", order) }
    fun dismissRecent(key: String) { recent = recent - key; writeList("recent", recent) }
    fun clearRecents() { recent = emptyList(); writeList("recent", recent) }
    fun appSize(key: String, size: Float?) {
        sizes = if (size == null) sizes - key else sizes + (key to size.coerceIn(36f, 92f))
        val obj = JSONObject(); sizes.forEach { (k, v) -> obj.put(k, v.toDouble()) }
        prefs.edit().putString("sizes", obj.toString()).apply()
    }
    fun changeColumns(n: Int) { columns = n; prefs.edit().putInt("columns", n).apply() }
    fun resizeIcons(n: Float) { iconSize = n.coerceIn(36f, 92f); prefs.edit().putFloat("iconSize", iconSize).apply() }
    fun changeShape(s: String) { iconShape = s; prefs.edit().putString("iconShape", s).apply() }
    fun toggleLabels(v: Boolean) { labels = v; prefs.edit().putBoolean("labels", v).apply() }
    fun toggleClock(v: Boolean) { showClock = v; prefs.edit().putBoolean("clock", v).apply() }
    fun toggleEffects(v: Boolean) { reducedEffects = v; prefs.edit().putBoolean("reducedEffects", v).apply() }
    fun toggleMotion(v: Boolean) { reducedMotion = v; prefs.edit().putBoolean("reducedMotion", v).apply() }
    fun dim(v: Float) { wallpaperDim = v; prefs.edit().putFloat("wallpaperDim", v).apply() }
    fun toggleDepth(v: Boolean) { depthEnabled = v; prefs.edit().putBoolean("depth", v).apply() }
    fun notify(text: String) { message = text }
    fun clearMessage() { message = "" }

    fun addSticker(text: String) {
        if (stickers.size >= 24) { message = "Up to 24 stickers keep your home screen light."; return }
        stickers = stickers + Sticker(UUID.randomUUID().toString(), text, x = .18f + (stickers.size % 4) * .19f)
        saveStickers()
    }
    fun updateSticker(id: String, transform: (Sticker) -> Sticker, persist: Boolean = true) {
        stickers = stickers.map { if (it.id == id) transform(it) else it }
        if (persist) saveStickers()
    }
    fun finishStickerMove() { saveStickers() }
    fun deleteSticker(id: String) {
        stickers = stickers.filter { it.id != id }
        stickerImages = stickerImages - id
        File(context.filesDir, "sticker-$id.png").delete()
        saveStickers()
    }
    private fun decode(uri: Uri, maxSide: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                val scale = minOf(1f, maxSide.toFloat() / max(info.size.width, info.size.height))
                decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
        return requireNotNull(context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        })
    }
    private fun saveBitmap(file: File, bitmap: Bitmap) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        check(temp.renameTo(file)) { "Could not save image" }
    }
    suspend fun loadMedia() {
        val files = stickers.filter { it.image }
        val result = withContext(Dispatchers.IO) {
            Triple(BitmapFactory.decodeFile(photoFile.path), BitmapFactory.decodeFile(foregroundFile.path),
                files.mapNotNull { s -> BitmapFactory.decodeFile(File(context.filesDir, "sticker-${s.id}.png").path)?.let { s.id to it.asImageBitmap() } }.toMap())
        }
        wallpaperSource = result.first
        wallpaper = result.first?.asImageBitmap()
        foreground = result.second?.asImageBitmap()
        stickerImages = result.third
    }
    suspend fun importWallpaper(uri: Uri) {
        if (busy) return
        busy = true; mediaGeneration++
        try {
            val bitmap = withContext(Dispatchers.IO) {
                decode(uri, 2048).also { saveBitmap(photoFile, it); foregroundFile.delete() }
            }
            wallpaperSource = bitmap; wallpaper = bitmap.asImageBitmap(); foreground = null; toggleDepth(false)
            message = "Wallpaper applied to Proty."
        } catch (_: Exception) { message = "Could not read that image." } finally { busy = false }
    }
    suspend fun importForeground(uri: Uri) {
        if (busy || wallpaper == null) return
        busy = true
        try {
            val bitmap = withContext(Dispatchers.IO) { decode(uri, 2048).also { saveBitmap(foregroundFile, it) } }
            foreground = bitmap.asImageBitmap(); toggleDepth(true); message = "Foreground layer applied."
        } catch (_: Exception) { message = "Could not read foreground." } finally { busy = false }
    }
    suspend fun importSticker(uri: Uri) {
        if (stickers.size >= 24) { message = "Sticker limit reached."; return }
        val id = UUID.randomUUID().toString()
        try {
            val bitmap = withContext(Dispatchers.IO) { decode(uri, 512).also { saveBitmap(File(context.filesDir, "sticker-$id.png"), it) } }
            stickerImages = stickerImages + (id to bitmap.asImageBitmap())
            stickers = stickers + Sticker(id, "", true); saveStickers()
        } catch (_: Exception) { message = "Could not import sticker." }
    }
    fun removeWallpaper() {
        if (busy) return
        mediaGeneration++
        photoFile.delete(); foregroundFile.delete()
        wallpaperSource = null; wallpaper = null; foreground = null; toggleDepth(false)
    }
    suspend fun applySystemWallpaper() {
        val bitmap = wallpaperSource ?: return
        try {
            withContext(Dispatchers.IO) { WallpaperManager.getInstance(context).setBitmap(bitmap) }
            message = "System wallpaper updated."
        } catch (_: Exception) { message = "Android did not allow changing the wallpaper." }
    }
    suspend fun saveDepthBitmap(bitmap: Bitmap, generation: Int) {
        if (generation != mediaGeneration) return
        try {
            withContext(Dispatchers.IO) { saveBitmap(foregroundFile, bitmap) }
            foreground = bitmap.asImageBitmap(); toggleDepth(true)
            message = "Depth layer ready."
        } catch (_: Exception) { message = "Could not save depth layer." } finally { busy = false }
    }
    // The optional Play Services model isolates subjects on device. No images are uploaded.
    fun generateDepth(onResult: (Bitmap, Int) -> Unit) {
        val bitmap = wallpaperSource ?: return
        if (busy) return
        busy = true
        val generation = mediaGeneration
        try {
            val segmenter = SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
            segmenter.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    val cutout = result.foregroundBitmap
                    if (cutout == null) { busy = false; message = "No subject detected. Try a photo with a distinct subject." }
                    else onResult(cutout, generation)
                }
                .addOnFailureListener { busy = false; message = "Depth model unavailable. Try again after the Play Services download or import a cutout PNG." }
                .addOnCompleteListener { segmenter.close() }
        } catch (_: Exception) { busy = false; message = "Depth generation is not available on this device." }
    }
}
