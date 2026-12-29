package com.privacyshield.pro;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class ProPreviewView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF phoneRect = new RectF();
    private final RectF screenRect = new RectF();
    private final RectF boxRect = new RectF();
    private final Path clipPath = new Path();

    private int mode, pattern, patStrength, opacity, widthPct, softness, extraDim, windowPos, colorId;
    private boolean active = false;
    private boolean sideAngleSim = false;

    public ProPreviewView(Context context) {
        super(context);
        textPaint.setTextAlign(Paint.Align.RIGHT);
    }

    public ProPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        textPaint.setTextAlign(Paint.Align.RIGHT);
    }

    public void setSideAngleSimulation(boolean enabled) {
        this.sideAngleSim = enabled;
        invalidate();
    }

    public void updateFromPrefs(Context ctx) {
        mode = Prefs.getMode(ctx);
        pattern = Prefs.getPattern(ctx);
        patStrength = Prefs.getPatternStrength(ctx);
        opacity = Prefs.getOpacity(ctx);
        widthPct = Prefs.getWidth(ctx);
        softness = Prefs.getSoftness(ctx);
        extraDim = Prefs.getExtraDim(ctx);
        windowPos = Prefs.getWindowPos(ctx);
        colorId = Prefs.getColorId(ctx);
        active = Prefs.isActive(ctx) && !Prefs.isPaused(ctx);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;

        float phoneH = h - 6 * d;
        float phoneW = Math.min(w - 16 * d, phoneH * 1.56f);
        float left = (w - phoneW) * 0.5f;
        float top = 3 * d;

        canvas.save();
        if (sideAngleSim) {
            // Subtle perspective skew illustrating an onlooker sitting at ~45 degrees
            canvas.translate(w * 0.5f, h * 0.5f);
            canvas.scale(0.84f, 0.96f);
            canvas.skew(-0.14f, 0.03f);
            canvas.translate(-w * 0.5f, -h * 0.5f);
        }

        phoneRect.set(left, top, left + phoneW, top + phoneH);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FF080B12"));
        canvas.drawRoundRect(phoneRect, 18 * d, 18 * d, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f * d);
        paint.setColor(active ? Color.parseColor("#CC22D3EE") : Color.parseColor("#FF2A3654"));
        canvas.drawRoundRect(phoneRect, 18 * d, 18 * d, paint);
        paint.setStyle(Paint.Style.FILL);

        float pad = 4 * d;
        screenRect.set(left + pad, top + pad, left + phoneW - pad, top + phoneH - pad);

        clipPath.reset();
        clipPath.addRoundRect(screenRect, 14 * d, 14 * d, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);
        canvas.translate(screenRect.left, screenRect.top);

        int sw = Math.max(1, Math.round(screenRect.width()));
        int sh = Math.max(1, Math.round(screenRect.height()));

        // Realistic bright bank/chat screen behind shield
        paint.setColor(Color.parseColor("#FFEBF1F7"));
        canvas.drawRect(0, 0, sw, sh, paint);

        float barH = sh * 0.17f;
        paint.setColor(Color.parseColor("#FF1F2A56"));
        canvas.drawRect(0, 0, sw, barH, paint);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(10.8f * d);
        textPaint.setFakeBoldText(true);
        canvas.drawText(sideAngleSim ? "رؤية من الجنب 45° (محاكاة)" : "رسالة خاصة • البنك", sw - 11 * d, barH * 0.65f, textPaint);

        // OTP card
        float c1 = barH + sh * 0.06f;
        float ch = sh * 0.16f;
        paint.setColor(Color.WHITE);
        boxRect.set(sw * 0.08f, c1, sw * 0.88f, c1 + ch);
        canvas.drawRoundRect(boxRect, 8 * d, 8 * d, paint);
        textPaint.setFakeBoldText(false);
        textPaint.setColor(Color.parseColor("#FF1E293B"));
        textPaint.setTextSize(9.8f * d);
        canvas.drawText("رمز التحقق الخاص بك: 849201", boxRect.right - 9 * d, c1 + ch * 0.66f, textPaint);

        // Chat reply
        float c2 = c1 + ch + sh * 0.055f;
        paint.setColor(Color.parseColor("#FFDBEAFE"));
        boxRect.set(sw * 0.24f, c2, sw * 0.92f, c2 + ch);
        canvas.drawRoundRect(boxRect, 8 * d, 8 * d, paint);
        textPaint.setColor(Color.parseColor("#FF0F172A"));
        canvas.drawText("الرصيد المتاح: 14,850 ج.م", boxRect.right - 9 * d, c2 + ch * 0.66f, textPaint);

        // Keyboard grid
        float kbY = sh * 0.66f;
        paint.setColor(Color.parseColor("#FFCBD5E1"));
        canvas.drawRect(0, kbY, sw, sh, paint);
        float gap = 3 * d;
        float kh = (sh - kbY - gap * 4) / 3f;
        float kw = (sw - gap * 10) / 9f;
        paint.setColor(Color.parseColor("#FFF8FAFC"));
        for (int r = 0; r < 3; r++) {
            float ry = kbY + gap + r * (kh + gap);
            for (int c = 0; c < 9; c++) {
                float rx = gap + c * (kw + gap);
                boxRect.set(rx, ry, rx + kw, ry + kh);
                canvas.drawRoundRect(boxRect, 3 * d, 3 * d, paint);
            }
        }

        // Draw exact shield filter
        ShieldOverlayView.drawShield(
                canvas, sw, sh,
                mode, pattern, patStrength,
                opacity, widthPct, softness, extraDim, windowPos,
                colorId, 1.0f, true
        );

        // Extra contrast drop when simulating an oblique 45° onlooker glance
        if (sideAngleSim) {
            paint.setColor(Color.argb(118, 0, 0, 0));
            canvas.drawRect(0, 0, sw, sh, paint);
        }

        canvas.restore();
        canvas.restore();
    }
}
