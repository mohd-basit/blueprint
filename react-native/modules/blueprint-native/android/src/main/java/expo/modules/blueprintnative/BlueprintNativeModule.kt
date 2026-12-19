package expo.modules.blueprintnative

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.WindowManager
import android.webkit.WebView
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.net.Inet4Address

/** Android-only parts of Blueprint: the grid overlay and the facts a JavaScript app can't read. */
class BlueprintNativeModule : Module() {
  private val context: Context
    get() = requireNotNull(appContext.reactContext) { "React context is not available" }

  override fun definition() = ModuleDefinition {
    Name("BlueprintNative")

    Function("canDrawOverlays") { Settings.canDrawOverlays(context) }

    Function("openOverlaySettings") {
      context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Function("openDeveloperOptions") {
      context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Function("isGridRunning") { GridService.running }

    Function("startGrid") { step: Int, columns: Int, alpha: Int, title: String, text: String, off: String ->
      context.startForegroundService(Intent(context, GridService::class.java)
        .putExtra(GridService.EXTRA_STEP, step)
        .putExtra(GridService.EXTRA_COLUMNS, columns)
        .putExtra(GridService.EXTRA_ALPHA, alpha)
        .putExtra(GridService.EXTRA_TITLE, title)
        .putExtra(GridService.EXTRA_TEXT, text)
        .putExtra(GridService.EXTRA_OFF, off))
    }

    Function("stopGrid") { context.stopService(Intent(context, GridService::class.java)) }

    Function("deviceFacts") {
      val ctx = context
      val cfg = ctx.resources.configuration
      val m = ctx.resources.displayMetrics
      val mi = ActivityManager.MemoryInfo().also { ctx.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
      val fs = StatFs(Environment.getDataDirectory().path)
      val bm = ctx.getSystemService(BatteryManager::class.java)
      val cm = ctx.getSystemService(ConnectivityManager::class.java)
      // Guarded so a missing network permission can never take the whole screen down.
      val net = runCatching { cm.activeNetwork }.getOrNull()
      val lp = net?.let { runCatching { cm.getLinkProperties(it) }.getOrNull() }
      val ip = lp?.linkAddresses?.map { it.address }?.lastOrNull { it is Inet4Address }?.hostAddress
      val wm = ctx.getSystemService(WindowManager::class.java)
      @Suppress("DEPRECATION")
      val refresh = wm.defaultDisplay.refreshRate
      mapOf(
        "manufacturer" to Build.MANUFACTURER,
        "model" to Build.MODEL,
        "release" to Build.VERSION.RELEASE,
        "sdk" to Build.VERSION.SDK_INT,
        "securityPatch" to Build.VERSION.SECURITY_PATCH,
        "hardware" to Build.HARDWARE,
        "cores" to Runtime.getRuntime().availableProcessors(),
        "abis" to Build.SUPPORTED_ABIS.joinToString(", "),
        "webview" to (WebView.getCurrentWebViewPackage()?.versionName ?: "-"),
        "memoryFree" to mi.availMem.toDouble(),
        "memoryTotal" to mi.totalMem.toDouble(),
        "storageFree" to fs.availableBytes.toDouble(),
        "storageTotal" to fs.totalBytes.toDouble(),
        "battery" to bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
        "charging" to bm.isCharging,
        "connected" to (net != null),
        "interface" to (lp?.interfaceName ?: ""),
        "ip" to (ip ?: "-"),
        "devOptions" to (Settings.Global.getInt(ctx.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1),
        "usbDebugging" to (Settings.Global.getInt(ctx.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1),
        "densityDpi" to m.densityDpi,
        "smallestWidthDp" to cfg.smallestScreenWidthDp,
        "refreshRate" to refresh.toDouble(),
        "dark" to ((cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES),
      )
    }
  }
}
