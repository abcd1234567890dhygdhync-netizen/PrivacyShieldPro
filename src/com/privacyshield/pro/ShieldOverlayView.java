package com.privacyshield.pro;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

public class ShieldOverlayView extends View {
    private int mode = Prefs.MODE_SIDES;
    private int pattern = Prefs.PAT_VERTICAL;
    private int patStrength = 65;
    private int opacity = 86;
    private int widthPct = 30;
    private int softness = 50;
    private int extraDim = 10;
    private int windowPos = 52;
    private int colorId = Prefs.COL_OLED;
    private float windowAlpha = 1.0f;

    private static final Paint sPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint sPatPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static BitmapShader sGrainShader;
    private static int sGrainColor = Integer.MIN_VALUE;

    public ShieldOverlayView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    public void updateFromPrefs(Context ctx, float windowAlpha) {
        this.mode = Prefs.getMode(ctx);
        this.pattern = Prefs.getPattern(ctx);
        this.patStrength = Prefs.getPatternStrength(ctx);
        this.opacity = Prefs.getOpacity(ctx);
        this.widthPct = Prefs.getWidth(ctx);
        this.softness = Prefs.getSoftness(ctx);
        this.extraDim = Prefs.getExtraDim(ctx);
        this.windowPos = Prefs.getWindowPos(ctx);
        this.colorId = Prefs.getColorId(ctx);
        this.windowAlpha = windowAlpha;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawShield(
                canvas, getWidth(), getHeight(),
                mode, pattern, patStrength,
                opacity, widthPct, softness, extraDim, windowPos,
                colorId, windowAlpha, false
        );
    }

    public static void drawShield(
            Canvas canvas, int w, int h,
            int mode, int pattern, int patStrengthPct,
            int opacityPct, int widthPct, int softnessPct,
            int extraDimPct, int windowPosPct,
            int colorId, float windowAlpha, boolean isPreview
    ) {
        if (w <= 0 || h <= 0) return;

        int rgb = Prefs.getBaseRgb(colorId);
        int r = Color.red(rgb), g = Color.green(rgb), b = Color.blue(rgb);

        float denom = Math.max(0.25f, windowAlpha);
        int fullAlpha = Math.min(255, Math.round(255f * (opacityPct / 100f) / denom));
        int dimAlpha = Math.min(255, Math.round(255f * (extraDimPct / 100f) / denom));
        int solidColor = Color.argb(fullAlpha, r, g, b);
        int zeroColor = Color.argb(0, r, g, b);
        float softFrac = Math.max(0.03f, softnessPct / 100f);

        // Layer 1: Global Ultra-Dimmer / Night Armor (reduces light bleed from all angles)
        if (dimAlpha > 0) {
            sPaint.setShader(null);
            sPaint.setColor(Color.argb(dimAlpha, r, g, b));
            canvas.drawRect(0, 0, w, h, sPaint);
        }

        // Layer 2: Directional Privacy Mask
        if (mode == Prefs.MODE_SIDES || mode == Prefs.MODE_MESH) {
            float curtainW = w * (widthPct / 100f);
            float feather = curtainW * softFrac;
            float innerStop = Math.max(0f, curtainW - feather);
            float fadeEnd = Math.min(w * 0.495f, curtainW + feather * 0.55f);

            LinearGradient leftG = new LinearGradient(
                    0, 0, Math.max(1f, fadeEnd), 0,
                    new int[]{solidColor, solidColor, zeroColor},
                    new float[]{0f, fadeEnd > 0 ? Math.min(0.92f, innerStop / fadeEnd) : 0f, 1f},
                    Shader.TileMode.CLAMP
            );
            sPaint.setShader(leftG);
            canvas.drawRect(0, 0, fadeEnd + 1f, h, sPaint);

            float rightStart = w - fadeEnd;
            LinearGradient rightG = new LinearGradient(
                    w, 0, Math.min(w - 1f, rightStart), 0,
                    new int[]{solidColor, solidColor, zeroColor},
                    new float[]{0f, fadeEnd > 0 ? Math.min(0.92f, innerStop / fadeEnd) : 0f, 1f},
                    Shader.TileMode.CLAMP
            );
            sPaint.setShader(rightG);
            canvas.drawRect(rightStart - 1f, 0, w, h, sPaint);

            // In Dual-Mesh mode, also add subtle top & bottom edge darkening for 360° side protection
            if (mode == Prefs.MODE_MESH) {
                float tbH = h * 0.14f;
                int tbCol = Color.argb(Math.round(fullAlpha * 0.72f), r, g, b);
                LinearGradient topG = new LinearGradient(0, 0, 0, tbH, tbCol, zeroColor, Shader.TileMode.CLAMP);
                sPaint.setShader(topG);
                canvas.drawRect(0, 0, w, tbH, sPaint);
                LinearGradient botG = new LinearGradient(0, h, 0, h - tbH, tbCol, zeroColor, Shader.TileMode.CLAMP);
                sPaint.setShader(botG);
                canvas.drawRect(0, h - tbH, w, h, sPaint);
            }
            sPaint.setShader(null);
        } else if (mode == Prefs.MODE_BAND) {
            float clearHalfH = h * (0.45f - (widthPct / 100f) * 0.80f);
            clearHalfH = Math.max(h * 0.065f, Math.min(h * 0.36f, clearHalfH));
            float cy = h * (windowPosPct / 100f);
            float clearTop = Math.max(0f, cy - clearHalfH);
            float clearBot = Math.min(h, cy + clearHalfH);
            float feather = Math.max(4f, h * 0.10f * softFrac);

            if (clearTop > 0f) {
                float end = Math.min(h, clearTop + feather * 0.4f);
                float stop = Math.max(0f, Math.min(0.95f, (clearTop - feather * 0.6f) / Math.max(1f, end)));
                LinearGradient gT = new LinearGradient(0, 0, 0, Math.max(1f, end),
                        new int[]{solidColor, solidColor, zeroColor}, new float[]{0f, stop, 1f}, Shader.TileMode.CLAMP);
                sPaint.setShader(gT);
                canvas.drawRect(0, 0, w, end + 1f, sPaint);
            }
            if (clearBot < h) {
                float start = Math.max(0f, clearBot - feather * 0.4f);
                float span = h - start;
                float stop = Math.max(0f, Math.min(0.95f, (h - (clearBot + feather * 0.6f)) / Math.max(1f, span)));
                LinearGradient gB = new LinearGradient(0, h, 0, Math.min(h - 1f, start),
                        new int[]{solidColor, solidColor, zeroColor}, new float[]{0f, stop, 1f}, Shader.TileMode.CLAMP);
                sPaint.setShader(gB);
                canvas.drawRect(0, start - 1f, w, h, sPaint);
            }
            // Add subtle side edge curtains inside band mode too
            float sideW = w * 0.12f;
            int sideCol = Color.argb(Math.round(fullAlpha * 0.60f), r, g, b);
            sPaint.setShader(new LinearGradient(0, 0, sideW, 0, sideCol, zeroColor, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, sideW, h, sPaint);
            sPaint.setShader(new LinearGradient(w, 0, w - sideW, 0, sideCol, zeroColor, Shader.TileMode.CLAMP));
            canvas.drawRect(w - sideW, 0, w, h, sPaint);
            sPaint.setShader(null);
        } else if (mode == Prefs.MODE_SPOTLIGHT) {
            float cx = w * 0.5f;
            float cy = h * (windowPosPct / 100f);
            float maxR = (float) Math.hypot(w * 0.72f, h * 0.65f);
            float clearR = Math.max(0.14f, 0.54f - (widthPct / 100f) * 0.78f);
            float midStop = Math.min(0.95f, clearR + (1f - clearR) * (1f - softFrac * 0.7f));
            RadialGradient rg = new RadialGradient(
                    cx, cy, Math.max(1f, maxR),
                    new int[]{zeroColor, Color.argb(Math.round(fullAlpha * 0.3f), r, g, b), solidColor},
                    new float[]{clearR, midStop, 1f},
                    Shader.TileMode.CLAMP
            );
            sPaint.setShader(rg);
            canvas.drawRect(0, 0, w, h, sPaint);
            sPaint.setShader(null);
        } else if (mode == Prefs.MODE_KEYBOARD) {
            // Heavy privacy mask covering the bottom keyboard region (~30-46% of screen height)
            float kbHeight = h * (0.20f + (widthPct / 100f) * 0.58f);
            float kbTop = h - kbHeight;
            float feather = Math.max(8f, h * 0.08f * softFrac);
            float gradStart = Math.max(0f, kbTop - feather);
            float span = h - gradStart;
            float solidStop = Math.max(0.05f, Math.min(0.9f, (feather * 1.1f) / Math.max(1f, span)));
            LinearGradient kbG = new LinearGradient(
                    0, gradStart, 0, h,
                    new int[]{zeroColor, solidColor, solidColor},
                    new float[]{0f, solidStop, 1f},
                    Shader.TileMode.CLAMP
            );
            sPaint.setShader(kbG);
            canvas.drawRect(0, gradStart, w, h, sPaint);

            // Soft side framing on upper chat portion
            float sideW = w * 0.22f;
            int sideCol = Color.argb(Math.round(fullAlpha * 0.78f), r, g, b);
            sPaint.setShader(new LinearGradient(0, 0, sideW, 0, sideCol, zeroColor, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, sideW, kbTop + feather, sPaint);
            sPaint.setShader(new LinearGradient(w, 0, w - sideW, 0, sideCol, zeroColor, Shader.TileMode.CLAMP));
            canvas.drawRect(w - sideW, 0, w, kbTop + feather, sPaint);
            sPaint.setShader(null);
        } else if (mode == Prefs.MODE_GLOBAL_DIM) {
            sPaint.setShader(null);
            sPaint.setColor(Color.argb(Math.round(fullAlpha * 0.85f), r, g, b));
            canvas.drawRect(0, 0, w, h, sPaint);
        }

        // Layer 3: Optical Micro-Pattern / Louver Texture Overlay
        if (pattern != Prefs.PAT_NONE && patStrengthPct > 0) {
            float patAlphaNorm = (patStrengthPct / 100f) * 0.55f * (opacityPct / 100f);
            int pAlpha = Math.min(220, Math.round(255f * patAlphaNorm / denom));
            int pColor = Color.argb(pAlpha, r, g, b);

            if (pattern == Prefs.PAT_VERTICAL) {
                float step = isPreview ? 4.5f : Math.max(6f, w / 92f);
                sPatPaint.setShader(null);
                sPatPaint.setColor(pColor);
                sPatPaint.setStrokeWidth(isPreview ? 1.3f : Math.max(1.8f, step * 0.36f));
                for (float x = 0; x <= w; x += step) {
                    canvas.drawLine(x, 0, x, h, sPatPaint);
                }
            } else if (pattern == Prefs.PAT_DIAGONAL) {
                float step = isPreview ? 7f : Math.max(10f, w / 56f);
                sPatPaint.setShader(null);
                sPatPaint.setColor(pColor);
                sPatPaint.setStrokeWidth(isPreview ? 1.2f : Math.max(1.8f, step * 0.24f));
                for (float d = -h; d < w + h; d += step) {
                    canvas.drawLine(d, 0, d + h, h, sPatPaint);
                }
            } else if (pattern == Prefs.PAT_GRID) {
                float step = isPreview ? 6.5f : Math.max(9f, w / 64f);
                sPatPaint.setShader(null);
                sPatPaint.setColor(Color.argb(Math.round(pAlpha * 0.8f), r, g, b));
                sPatPaint.setStrokeWidth(isPreview ? 1.0f : Math.max(1.5f, step * 0.20f));
                for (float x = 0; x <= w; x += step) {
                    canvas.drawLine(x, 0, x, h, sPatPaint);
                }
                for (float y = 0; y <= h; y += step) {
                    canvas.drawLine(0, y, w, y, sPatPaint);
                }
            } else if (pattern == Prefs.PAT_GRAIN) {
                int targetRgb = Color.rgb(r, g, b);
                if (sGrainShader == null || sGrainColor != targetRgb) {
                    Bitmap tile = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
                    Random rng = new Random(1337);
                    for (int y = 0; y < 32; y++) {
                        for (int x = 0; x < 32; x++) {
                            if (rng.nextInt(100) < 48) {
                                int a = 90 + rng.nextInt(140);
                                tile.setPixel(x, y, Color.argb(a, r, g, b));
                            }
                        }
                    }
                    sGrainShader = new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                    sGrainColor = targetRgb;
                }
                sPatPaint.setShader(sGrainShader);
                sPatPaint.setAlpha(Math.min(220, Math.round(pAlpha * 1.4f)));
                canvas.drawRect(0, 0, w, h, sPatPaint);
                sPatPaint.setShader(null);
                sPatPaint.setAlpha(255);
            }
        }
    }
}
