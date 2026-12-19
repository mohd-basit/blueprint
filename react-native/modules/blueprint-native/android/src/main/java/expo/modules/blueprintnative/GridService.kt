package expo.modules.blueprintnative

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.View
import android.view.WindowManager

/**
 * Draws a layout grid over every app, to check spacing and alignment on real screens.
 * Touches pass straight through it. Turned off from Blueprint or from its notification.
 */
class GridService : Service() {
  companion object {
    const val EXTRA_STEP = "step"        // grid step in dp (4 or 8)
    const val EXTRA_COLUMNS = "columns"  // 0 = none, else column count
    const val EXTRA_ALPHA = "alpha"      // 0-255
    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"
    const val EXTRA_OFF = "off"
    const val ACTION_STOP = "com.local.blueprint.GRID_STOP"
    @Volatile var running = false
  }

  private var wm: WindowManager? = null
  private var view: GridView? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopSelf()
      return START_NOT_STICKY
    }
    val n = notification(
      intent?.getStringExtra(EXTRA_TITLE) ?: "Grid overlay is on",
      intent?.getStringExtra(EXTRA_TEXT) ?: "",
      intent?.getStringExtra(EXTRA_OFF) ?: "Turn off",
    )
    // Android 14+ needs the kind of foreground service: this one keeps a design grid drawn over other apps.
    if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    else startForeground(7, n)
    val step = intent?.getIntExtra(EXTRA_STEP, 8) ?: 8
    val cols = intent?.getIntExtra(EXTRA_COLUMNS, 4) ?: 4
    val alpha = intent?.getIntExtra(EXTRA_ALPHA, 90) ?: 90
    if (wm == null) wm = getSystemService(WindowManager::class.java)
    if (view == null) {
      val v = GridView(this)
      val lp = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
      )
      lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      lp.alpha = 0.8f // Android only passes touches through overlays at or below 0.8
      wm!!.addView(v, lp)
      view = v
    }
    view!!.set(step, cols, alpha)
    running = true
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    running = false
    view?.let { wm?.removeView(it) }
    view = null
    super.onDestroy()
  }

  private fun notification(title: String, text: String, off: String): Notification {
    val nm = getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("grid", title, NotificationManager.IMPORTANCE_LOW))
    val stop = PendingIntent.getService(this, 1, Intent(this, GridService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
    val launch = packageManager.getLaunchIntentForPackage(packageName)
    val open = launch?.let { PendingIntent.getActivity(this, 2, it, PendingIntent.FLAG_IMMUTABLE) }
    return Notification.Builder(this, "grid")
      .setSmallIcon(R.drawable.bp_grid_notification)
      .setContentTitle(title)
      .setContentText(text)
      .setContentIntent(open)
      .addAction(Notification.Action.Builder(null, off, stop).build())
      .setOngoing(true)
      .build()
  }

  /** Fine lines every step, stronger every 4 steps, optional columns with 16 dp margins and gutters. */
  private class GridView(c: Context) : View(c) {
    private val fine = Paint().apply { strokeWidth = 1f }
    private val strong = Paint().apply { strokeWidth = 1f }
    private val col = Paint()
    private val dp = c.resources.displayMetrics.density
    private var step = 8
    private var cols = 4

    fun set(step: Int, cols: Int, alpha: Int) {
      this.step = step
      this.cols = cols
      fine.color = Color.argb(alpha / 2, 0, 200, 255)
      strong.color = Color.argb(alpha, 0, 200, 255)
      col.color = Color.argb(minOf(255, alpha / 2), 255, 40, 80)
      invalidate()
    }

    override fun onDraw(c: Canvas) {
      val w = width.toFloat()
      val h = height.toFloat()
      val s = step * dp
      var i = 0
      var x = 0f
      while (x < w) { c.drawLine(x, 0f, x, h, if (i % 4 == 0) strong else fine); x += s; i++ }
      i = 0
      var y = 0f
      while (y < h) { c.drawLine(0f, y, w, y, if (i % 4 == 0) strong else fine); y += s; i++ }
      if (cols > 0) {
        val margin = 16 * dp
        val gutter = 16 * dp
        val colW = (w - 2 * margin - (cols - 1) * gutter) / cols
        for (k in 0 until cols) {
          val left = margin + k * (colW + gutter)
          c.drawRect(left, 0f, left + colW, h, col)
        }
      }
    }
  }
}
