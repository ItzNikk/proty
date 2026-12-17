package com.proty.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var state: LauncherState
    private var scanJob: Job? = null
    private var resetHome: (() -> Unit)? = null
    private val packageChange = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refreshApps(true)
    }
    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { lifecycleScope.launch { state.importWallpaper(it) } }
    }
    private val foregroundPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { lifecycleScope.launch { state.importForeground(it) } }
    }
    private val stickerPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { lifecycleScope.launch { state.importSticker(it) } }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = LauncherState(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(packageChange, filter, Context.RECEIVER_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(packageChange, filter)
        lifecycleScope.launch { state.loadMedia() }
        setContent {
            NaturalTheme {
                ProtyApp(
                    state = state,
                    onHomeReset = { resetHome = it },
                    chooseWallpaper = { wallpaperPicker.launch(arrayOf("image/*")) },
                    chooseForeground = { foregroundPicker.launch(arrayOf("image/png")) },
                    chooseSticker = { stickerPicker.launch(arrayOf("image/*")) },
                    generateDepth = { state.generateDepth { bitmap, generation -> lifecycleScope.launch { state.saveDepthBitmap(bitmap, generation) } } },
                    setSystemWallpaper = { lifecycleScope.launch { state.applySystemWallpaper() } }
                )
            }
        }
    }
    private fun refreshApps(invalidateIcons: Boolean = false) {
        if (!::state.isInitialized) return
        scanJob?.cancel()
        scanJob = lifecycleScope.launch { state.scan(invalidateIcons) }
    }
    override fun onResume() { super.onResume(); refreshApps() }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) resetHome?.invoke()
    }
    override fun onDestroy() { unregisterReceiver(packageChange); super.onDestroy() }
}
