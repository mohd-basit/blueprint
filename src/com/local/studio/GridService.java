package com.local.studio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.View;
import android.view.WindowManager;

/**
 * Draws a layout grid over every app, to check spacing and alignment in real screens.
 * Touches pass straight through it. Turned off from Studio or from its notification.
 */
public class GridService extends Service {

    static final String EXTRA_STEP = "step";       // grid step in dp (4 or 8)
    static final String EXTRA_COLUMNS = "columns"; // 0 = none, else column count
    static final String EXTRA_ALPHA = "alpha";     // 0-255
    static final String ACTION_STOP = "com.local.studio.GRID_STOP";
    static boolean running;

    private WindowManager wm;
    private GridView view;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        // Android 14+ needs the kind of foreground service: this one keeps a design grid drawn over other apps
        if (android.os.Build.VERSION.SDK_INT >= 34)
            startForeground(7, notification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(7, notification());
        int step = intent == null ? 8 : intent.getIntExtra(EXTRA_STEP, 8);
        int cols = intent == null ? 4 : intent.getIntExtra(EXTRA_COLUMNS, 4);
        int alpha = intent == null ? 90 : intent.getIntExtra(EXTRA_ALPHA, 90);
        if (wm == null) wm = getSystemService(WindowManager.class);
        if (view == null) {
            view = new GridView(this);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            lp.alpha = 0.8f; // Android only passes touches through overlays at or below 0.8
            wm.addView(view, lp);
        }
        view.set(step, cols, alpha);
        running = true;
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (view != null) {
            wm.removeView(view);
            view = null;
        }
        super.onDestroy();
    }

    private Notification notification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("grid", getString(R.string.tool_grid), NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, GridService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open = PendingIntent.getActivity(this, 2,
                new Intent(this, StudioActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "grid")
                .setSmallIcon(R.drawable.ic_studio)
                .setContentTitle(getString(R.string.gr_notif_title))
                .setContentText(getString(R.string.gr_notif_text))
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, getString(R.string.gr_notif_off), stop).build())
                .setOngoing(true)
                .build();
    }

    /** The grid: fine lines every step, stronger every 4 steps, optional columns with 16 dp margins. */
    static final class GridView extends View {
        private final Paint fine = new Paint(), strong = new Paint(), col = new Paint();
        private final float dp;
        private int step = 8, cols = 4;

        GridView(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            fine.setStrokeWidth(1);
            strong.setStrokeWidth(1);
        }

        void set(int step, int cols, int alpha) {
            this.step = step;
            this.cols = cols;
            fine.setColor(Color.argb(alpha / 2, 0, 200, 255));
            strong.setColor(Color.argb(alpha, 0, 200, 255));
            col.setColor(Color.argb(Math.min(255, alpha / 2), 255, 40, 80));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float s = step * dp;
            int i = 0;
            for (float x = 0; x < w; x += s, i++) c.drawLine(x, 0, x, h, i % 4 == 0 ? strong : fine);
            i = 0;
            for (float y = 0; y < h; y += s, i++) c.drawLine(0, y, w, y, i % 4 == 0 ? strong : fine);
            if (cols > 0) {
                float margin = 16 * dp, gutter = 16 * dp;
                float colW = (w - 2 * margin - (cols - 1) * gutter) / cols;
                for (int k = 0; k < cols; k++) {
                    float left = margin + k * (colW + gutter);
                    c.drawRect(left, 0, left + colW, h, col);
                }
            }
        }
    }
}
