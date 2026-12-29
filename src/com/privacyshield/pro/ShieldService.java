package com.privacyshield.pro;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class ShieldService extends Service {
    public static final String CMD_START = "CMD_START";
    public static final String CMD_STOP = "CMD_STOP";
    public static final String CMD_UPDATE = "CMD_UPDATE";
    public static final String CMD_TOGGLE_PAUSE = "CMD_TOGGLE_PAUSE";
    public static final String CMD_TOGGLE_PANIC = "CMD_TOGGLE_PANIC";
    public static final String ACTION_STATE = "com.privacyshield.pro.STATE_CHANGED";

    private static final String CH_ID = "shield_pro_channel";
    private static final int NOTIF_ID = 2001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;

    private ShieldOverlayView overlayView;
    private WindowManager.LayoutParams overlayLp;
    private boolean overlayAdded = false;

    private ImageView bubbleView;
    private WindowManager.LayoutParams bubbleLp;
    private boolean bubbleAdded = false;
    private long lastBubbleTapTime = 0;
    private Runnable singleTapTask;

    private View handleView;
    private WindowManager.LayoutParams handleLp;
    private boolean handleAdded = false;

    private FrameLayout panicView;
    private WindowManager.LayoutParams panicLp;
    private boolean panicAdded = false;
    private long lastPanicTapTime = 0;

    public static void send(Context ctx, String cmd) {
        if (CMD_STOP.equals(cmd)) {
            Intent i = new Intent(ctx, ShieldService.class);
            i.setAction(CMD_STOP);
            try { ctx.startService(i); } catch (Throwable t) { ctx.stopService(new Intent(ctx, ShieldService.class)); }
            return;
        }
        if (!Settings.canDrawOverlays(ctx)) {
            Prefs.setActive(ctx, false);
            Prefs.setPanic(ctx, false);
            return;
        }
        Intent i = new Intent(ctx, ShieldService.class);
        i.setAction(cmd);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && (CMD_START.equals(cmd) || CMD_TOGGLE_PANIC.equals(cmd))) {
                ctx.startForegroundService(i);
            } else {
                ctx.startService(i);
            }
        } catch (Throwable t) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i);
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String cmd = (intent != null && intent.getAction() != null) ? intent.getAction() : CMD_START;

        if (CMD_STOP.equals(cmd)) {
            Prefs.setActive(this, false);
            Prefs.setPaused(this, false);
            Prefs.setPanic(this, false);
            removeAllViews();
            notifyChanged();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!Settings.canDrawOverlays(this)) {
            Prefs.setActive(this, false);
            Prefs.setPanic(this, false);
            notifyChanged();
            stopSelf();
            return START_NOT_STICKY;
        }

        if (CMD_START.equals(cmd)) {
            Prefs.setActive(this, true);
            Prefs.setPaused(this, false);
            Prefs.setPanic(this, false);
        } else if (CMD_TOGGLE_PAUSE.equals(cmd)) {
            if (!Prefs.isActive(this)) {
                Prefs.setActive(this, true);
                Prefs.setPaused(this, false);
                Prefs.setPanic(this, false);
            } else {
                boolean p = !Prefs.isPaused(this);
                Prefs.setPaused(this, p);
                Prefs.setPanic(this, false);
                Toast.makeText(this, p ? R.string.toast_paused : R.string.toast_resumed, Toast.LENGTH_SHORT).show();
            }
        } else if (CMD_TOGGLE_PANIC.equals(cmd)) {
            Prefs.setActive(this, true);
            boolean panic = !Prefs.isPanic(this);
            Prefs.setPanic(this, panic);
            if (!panic) {
                Toast.makeText(this, R.string.toast_panic_off, Toast.LENGTH_SHORT).show();
            }
        } else if (CMD_UPDATE.equals(cmd)) {
            if (!Prefs.isActive(this)) return START_NOT_STICKY;
        }

        startFgCompat(buildNotification());
        syncAllViews();
        notifyChanged();
        return START_STICKY;
    }

    private void startFgCompat(Notification notif) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, notif);
            }
        } catch (Throwable t) {
            try { startForeground(NOTIF_ID, notif); } catch (Throwable ignored) {}
        }
    }

    private void syncAllViews() {
        boolean active = Prefs.isActive(this);
        boolean paused = Prefs.isPaused(this);
        boolean panic = Prefs.isPanic(this);

        if (active && panic) {
            removeOverlay();
            removeHandle();
            removeBubble();
            ensurePanicAdded();
        } else {
            removePanic();
            if (active && !paused) {
                ensureOverlayAdded();
                updateOverlay();

                int mode = Prefs.getMode(this);
                boolean needsHandle = Prefs.isHandleEnabled(this)
                        && (mode == Prefs.MODE_BAND || mode == Prefs.MODE_SPOTLIGHT);
                if (needsHandle) {
                    ensureHandleAdded();
                    updateHandlePosition();
                } else {
                    removeHandle();
                }
            } else {
                removeOverlay();
                removeHandle();
            }

            if (active && Prefs.isBubbleEnabled(this)) {
                ensureBubbleAdded();
                updateBubbleVisuals();
            } else {
                removeBubble();
            }
        }

        updateNotification();
    }

    private int[] screenSize() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics m = wm.getCurrentWindowMetrics();
            Rect b = m.getBounds();
            return new int[]{b.width(), b.height()};
        } else {
            DisplayMetrics dm = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            return new int[]{dm.widthPixels, dm.heightPixels};
        }
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private float safeWindowAlpha() {
        if (!Prefs.isSafeTouch(this)) return 1.0f;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                InputManager im = (InputManager) getSystemService(INPUT_SERVICE);
                if (im != null) {
                    return Math.max(0.5f, Math.min(0.79f, im.getMaximumObscuringOpacityForTouch()));
                }
            } catch (Throwable ignored) {}
            return 0.78f;
        }
        return 1.0f;
    }

    // ---- Main Privacy Overlay ----
    private void ensureOverlayAdded() {
        if (overlayAdded) return;
        overlayView = new ShieldOverlayView(this);
        int[] sc = screenSize();
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        overlayLp = new WindowManager.LayoutParams(sc[0], sc[1], overlayType(), flags, PixelFormat.TRANSLUCENT);
        overlayLp.gravity = Gravity.TOP | Gravity.START;
        overlayLp.alpha = safeWindowAlpha();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            overlayLp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            wm.addView(overlayView, overlayLp);
            overlayAdded = true;
        } catch (Throwable ignored) { overlayAdded = false; }
    }

    private void updateOverlay() {
        if (!overlayAdded || overlayView == null || overlayLp == null) return;
        int[] sc = screenSize();
        overlayLp.width = sc[0];
        overlayLp.height = sc[1];
        overlayLp.alpha = safeWindowAlpha();
        overlayView.updateFromPrefs(this, overlayLp.alpha);
        try { wm.updateViewLayout(overlayView, overlayLp); } catch (Throwable ignored) {}
    }

    private void removeOverlay() {
        if (overlayAdded && overlayView != null) {
            try { wm.removeView(overlayView); } catch (Throwable ignored) {}
        }
        overlayView = null;
        overlayAdded = false;
    }

    // ---- Movable Peek Window Handle ----
    private void ensureHandleAdded() {
        if (handleAdded) return;
        final float d = getResources().getDisplayMetrics().density;
        final int hw = Math.round(18 * d);
        final int hh = Math.round(66 * d);

        handleView = new View(this);
        handleView.setBackgroundResource(R.drawable.bg_handle);
        handleView.setElevation(10 * d);

        int[] sc = screenSize();
        handleLp = new WindowManager.LayoutParams(
                hw, hh, overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        handleLp.gravity = Gravity.TOP | Gravity.START;
        handleLp.x = sc[0] - hw - Math.round(2 * d);
        handleLp.y = Math.max(0, Math.round(sc[1] * (Prefs.getWindowPos(this) / 100f)) - hh / 2);
        handleLp.alpha = 0.85f;

        handleView.setOnTouchListener(new View.OnTouchListener() {
            private int startY;
            private float downRawY;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int[] size = screenSize();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startY = handleLp.y;
                        downRawY = e.getRawY();
                        v.setAlpha(1.0f);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int ny = Math.round(startY + (e.getRawY() - downRawY));
                        int minY = Math.round(size[1] * 0.10f) - hh / 2;
                        int maxY = Math.round(size[1] * 0.90f) - hh / 2;
                        handleLp.y = Math.max(minY, Math.min(maxY, ny));
                        int pct = Math.round(((handleLp.y + hh / 2f) / Math.max(1f, size[1])) * 100f);
                        Prefs.setWindowPos(ShieldService.this, pct);
                        try { wm.updateViewLayout(handleView, handleLp); } catch (Throwable ignored) {}
                        if (overlayView != null) overlayView.updateFromPrefs(ShieldService.this, overlayLp.alpha);
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(0.85f);
                        notifyChanged();
                        return true;
                }
                return false;
            }
        });

        try {
            wm.addView(handleView, handleLp);
            handleAdded = true;
        } catch (Throwable ignored) { handleAdded = false; }
    }

    private void updateHandlePosition() {
        if (!handleAdded || handleView == null || handleLp == null) return;
        float d = getResources().getDisplayMetrics().density;
        int[] sc = screenSize();
        handleLp.x = sc[0] - handleLp.width - Math.round(2 * d);
        handleLp.y = Math.max(0, Math.round(sc[1] * (Prefs.getWindowPos(this) / 100f)) - handleLp.height / 2);
        try { wm.updateViewLayout(handleView, handleLp); } catch (Throwable ignored) {}
    }

    private void removeHandle() {
        if (handleAdded && handleView != null) {
            try { wm.removeView(handleView); } catch (Throwable ignored) {}
        }
        handleView = null;
        handleAdded = false;
    }

    // ---- Smart Floating Bubble (1 tap pause, double tap PANIC, long press open app) ----
    private void ensureBubbleAdded() {
        if (bubbleAdded) return;
        final float d = getResources().getDisplayMetrics().density;
        final int sz = Math.round(44 * d);
        final int pad = Math.round(10 * d);

        bubbleView = new ImageView(this);
        bubbleView.setPadding(pad, pad, pad, pad);
        bubbleView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bubbleView.setElevation(10 * d);

        int[] sc = screenSize();
        int defY = Math.round(sc[1] * 0.34f);
        int savedY = Math.max(Math.round(52 * d), Math.min(sc[1] - sz - Math.round(52 * d), Prefs.getBubbleY(this, defY)));
        boolean left = Prefs.isBubbleLeft(this);

        bubbleLp = new WindowManager.LayoutParams(
                sz, sz, overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = left ? Math.round(8 * d) : sc[0] - sz - Math.round(8 * d);
        bubbleLp.y = savedY;
        bubbleLp.alpha = 0.88f;

        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        bubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int sx, sy;
            private float drx, dry;
            private boolean moved;
            private long downMs;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int[] size = screenSize();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = bubbleLp.x; sy = bubbleLp.y;
                        drx = e.getRawX(); dry = e.getRawY();
                        downMs = System.currentTimeMillis();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - drx;
                        float dy = e.getRawY() - dry;
                        if (Math.hypot(dx, dy) > slop) moved = true;
                        if (moved) {
                            bubbleLp.x = Math.max(0, Math.min(size[0] - sz, Math.round(sx + dx)));
                            bubbleLp.y = Math.max(Math.round(28 * d), Math.min(size[1] - sz - Math.round(28 * d), Math.round(sy + dy)));
                            try { wm.updateViewLayout(bubbleView, bubbleLp); } catch (Throwable ignored) {}
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        long held = System.currentTimeMillis() - downMs;
                        if (!moved) {
                            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                            if (held >= 560) {
                                Intent open = new Intent(ShieldService.this, MainActivity.class);
                                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                startActivity(open);
                            } else {
                                long now = System.currentTimeMillis();
                                if (now - lastBubbleTapTime < 280) {
                                    // Double tap -> Panic Blackout!
                                    if (singleTapTask != null) handler.removeCallbacks(singleTapTask);
                                    lastBubbleTapTime = 0;
                                    Prefs.setPanic(ShieldService.this, true);
                                    syncAllViews();
                                    notifyChanged();
                                } else {
                                    lastBubbleTapTime = now;
                                    singleTapTask = () -> {
                                        boolean p = !Prefs.isPaused(ShieldService.this);
                                        Prefs.setPaused(ShieldService.this, p);
                                        syncAllViews();
                                        notifyChanged();
                                    };
                                    handler.postDelayed(singleTapTask, 280);
                                }
                            }
                        } else {
                            boolean snapLeft = (bubbleLp.x + sz / 2) < (size[0] / 2);
                            bubbleLp.x = snapLeft ? Math.round(8 * d) : size[0] - sz - Math.round(8 * d);
                            Prefs.setBubbleLeft(ShieldService.this, snapLeft);
                            Prefs.setBubbleY(ShieldService.this, bubbleLp.y);
                            try { wm.updateViewLayout(bubbleView, bubbleLp); } catch (Throwable ignored) {}
                        }
                        return true;
                    }
                }
                return false;
            }
        });

        try {
            wm.addView(bubbleView, bubbleLp);
            bubbleAdded = true;
        } catch (Throwable ignored) { bubbleAdded = false; }
    }

    private void updateBubbleVisuals() {
        if (!bubbleAdded || bubbleView == null) return;
        boolean paused = Prefs.isPaused(this);
        bubbleView.setBackgroundResource(paused ? R.drawable.bg_bubble_paused : R.drawable.bg_bubble);
        bubbleView.setImageResource(paused ? R.drawable.ic_eye_off : R.drawable.ic_shield_cyan);
    }

    private void removeBubble() {
        if (singleTapTask != null) handler.removeCallbacks(singleTapTask);
        if (bubbleAdded && bubbleView != null) {
            try { wm.removeView(bubbleView); } catch (Throwable ignored) {}
        }
        bubbleView = null;
        bubbleAdded = false;
    }

    // ---- Panic Blackout Stealth Screen ----
    private void ensurePanicAdded() {
        if (panicAdded) return;
        panicView = new FrameLayout(this);
        panicView.setBackgroundColor(Color.BLACK);

        TextView hint = new TextView(this);
        hint.setText("اضغط مرتين للعودة");
        hint.setTextColor(Color.parseColor("#33FFFFFF"));
        hint.setTextSize(12f);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
        );
        hlp.bottomMargin = Math.round(42 * getResources().getDisplayMetrics().density);
        panicView.addView(hint, hlp);

        panicView.setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (now - lastPanicTapTime < 380) {
                lastPanicTapTime = 0;
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                Prefs.setPanic(ShieldService.this, false);
                syncAllViews();
                notifyChanged();
            } else {
                lastPanicTapTime = now;
            }
        });

        int[] sc = screenSize();
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        panicLp = new WindowManager.LayoutParams(sc[0], sc[1], overlayType(), flags, PixelFormat.TRANSLUCENT);
        panicLp.gravity = Gravity.TOP | Gravity.START;
        panicLp.alpha = 0.99f;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            panicLp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            wm.addView(panicView, panicLp);
            panicAdded = true;
        } catch (Throwable ignored) { panicAdded = false; }
    }

    private void removePanic() {
        if (panicAdded && panicView != null) {
            try { wm.removeView(panicView); } catch (Throwable ignored) {}
        }
        panicView = null;
        panicAdded = false;
    }

    private void removeAllViews() {
        removePanic();
        removeHandle();
        removeBubble();
        removeOverlay();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (overlayAdded) updateOverlay();
        if (handleAdded) updateHandlePosition();
        if (panicAdded && panicView != null && panicLp != null) {
            int[] sc = screenSize();
            panicLp.width = sc[0];
            panicLp.height = sc[1];
            try { wm.updateViewLayout(panicView, panicLp); } catch (Throwable ignored) {}
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CH_ID, getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW);
            ch.setDescription(getString(R.string.notif_channel_desc));
            ch.setSound(null, null);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) piFlags |= PendingIntent.FLAG_IMMUTABLE;

        Intent openI = new Intent(this, MainActivity.class);
        openI.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentPI = PendingIntent.getActivity(this, 0, openI, piFlags);

        PendingIntent pausePI = PendingIntent.getBroadcast(this, 1,
                new Intent(this, ActionReceiver.class).setAction(ActionReceiver.ACTION_PAUSE), piFlags);
        PendingIntent panicPI = PendingIntent.getBroadcast(this, 2,
                new Intent(this, ActionReceiver.class).setAction(ActionReceiver.ACTION_PANIC), piFlags);
        PendingIntent stopPI = PendingIntent.getBroadcast(this, 3,
                new Intent(this, ActionReceiver.class).setAction(ActionReceiver.ACTION_STOP), piFlags);

        boolean panic = Prefs.isPanic(this);
        boolean paused = Prefs.isPaused(this);
        int titleRes = panic ? R.string.notif_title_panic : (paused ? R.string.notif_title_paused : R.string.notif_title_active);
        int textRes = panic ? R.string.notif_text_panic : (paused ? R.string.notif_text_paused : R.string.notif_text_active);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CH_ID)
                : new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_tile_shield)
                .setContentTitle(getString(titleRes))
                .setContentText(getString(textRes))
                .setContentIntent(contentPI)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, getString(paused ? R.string.action_resume : R.string.action_pause), pausePI)
                .addAction(0, getString(R.string.action_panic), panicPI)
                .addAction(0, getString(R.string.action_stop), stopPI)
                .build();
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification());
        } catch (Throwable ignored) {}
    }

    private void notifyChanged() {
        sendBroadcast(new Intent(ACTION_STATE).setPackage(getPackageName()));
        ShieldTileService.requestUpdate(this);
        PanicTileService.requestUpdate(this);
    }

    @Override
    public void onDestroy() {
        removeAllViews();
        Prefs.setActive(this, false);
        Prefs.setPaused(this, false);
        Prefs.setPanic(this, false);
        notifyChanged();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
