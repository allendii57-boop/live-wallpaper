package com.vanimo.germanylivewallpaper;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Shows a different image on each home-screen page (detected via the wallpaper
 * scroll offset), crossfading when the page changes, with a slow Ken Burns
 * zoom/parallax so it feels "live". Images live in assets/wallpapers and are
 * loaded in filename order. Animation runs only while the wallpaper is visible.
 */
public class GermanyWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new GermanyEngine();
    }

    private class GermanyEngine extends Engine {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final List<Bitmap> frames = new ArrayList<>();
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

        private int width = 0, height = 0;
        private boolean visible = false;

        private float xOffset = 0.5f;
        private int curIndex = 0;
        private int prevIndex = 0;
        private float fade = 1f;        // 0..1 crossfade progress toward curIndex
        private float t = 0f;           // animation clock (seconds)
        private long lastFrame = 0L;

        private final Runnable drawRunner = new Runnable() {
            @Override public void run() { drawFrame(); }
        };

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            setOffsetNotificationsEnabled(true);  // ensure onOffsetsChanged fires
        }

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            if (v) {
                lastFrame = System.currentTimeMillis();
                drawFrame();
            } else {
                handler.removeCallbacks(drawRunner);
            }
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            boolean sizeChanged = (w != width || h != height);
            width = w;
            height = h;
            if (sizeChanged) {
                recycleFrames();
            }
            loadFrames();
            drawFrame();
        }

        @Override
        public void onOffsetsChanged(float xOff, float yOff, float xStep, float yStep,
                                     int xPixels, int yPixels) {
            xOffset = xOff;
            int target = 0;
            if (!frames.isEmpty()) {
                if (xStep > 0f) {
                    int page = Math.round(xOff / xStep);
                    if (page < 0) page = 0;
                    target = page % frames.size();
                } else {
                    target = 0;
                }
            }
            if (target != curIndex) {
                prevIndex = curIndex;
                curIndex = target;
                fade = 0f;  // begin crossfade
            }
            if (visible) drawFrame();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(drawRunner);
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            handler.removeCallbacks(drawRunner);
            recycleFrames();
            super.onDestroy();
        }

        // ---------- loading ----------

        private void recycleFrames() {
            for (Bitmap b : frames) {
                if (b != null && !b.isRecycled()) b.recycle();
            }
            frames.clear();
        }

        private void loadFrames() {
            if (!frames.isEmpty() || width <= 0 || height <= 0) return;
            AssetManager am = getAssets();
            try {
                String[] files = am.list("wallpapers");
                if (files != null) {
                    Arrays.sort(files);
                    for (String f : files) {
                        String lower = f.toLowerCase();
                        if (!(lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                                || lower.endsWith(".png") || lower.endsWith(".webp"))) continue;
                        Bitmap raw = decodeAsset(am, "wallpapers/" + f,
                                Math.round(width * 1.3f), Math.round(height * 1.3f));
                        if (raw != null) frames.add(coverBounded(raw, width, height));
                    }
                }
            } catch (IOException ignored) {
            }
            if (frames.isEmpty()) {
                Bitmap b = Bitmap.createBitmap(Math.max(1, width), Math.max(1, height),
                        Bitmap.Config.RGB_565);
                b.eraseColor(0xFF111113);
                frames.add(b);
            }
            if (curIndex >= frames.size()) curIndex = 0;
            prevIndex = curIndex;
            fade = 1f;
        }

        private Bitmap decodeAsset(AssetManager am, String path, int reqW, int reqH)
                throws IOException {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream is = am.open(path);
            BitmapFactory.decodeStream(is, null, o);
            is.close();
            o.inSampleSize = calcInSample(o.outWidth, o.outHeight, reqW, reqH);
            o.inJustDecodeBounds = false;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            is = am.open(path);
            Bitmap b = BitmapFactory.decodeStream(is, null, o);
            is.close();
            return b;
        }

        private int calcInSample(int w, int h, int reqW, int reqH) {
            int sample = 1;
            while (w / (sample * 2) >= reqW && h / (sample * 2) >= reqH) sample *= 2;
            return sample;
        }

        /** Scale to cover the screen, then crop to ~1.15x width (parallax slack) x screen height. */
        private Bitmap coverBounded(Bitmap src, int w, int h) {
            if (w <= 0 || h <= 0) return src;
            float scale = Math.max((float) w / src.getWidth(), (float) h / src.getHeight());
            int sw = Math.max(w, Math.round(src.getWidth() * scale));
            int sh = Math.max(h, Math.round(src.getHeight() * scale));
            Bitmap scaled = Bitmap.createScaledBitmap(src, sw, sh, true);
            if (scaled != src) src.recycle();
            int targetW = Math.min(sw, Math.round(w * 1.15f));
            int targetH = Math.min(sh, h);
            int x = (sw - targetW) / 2;
            int y = (sh - targetH) / 2;
            Bitmap cropped = Bitmap.createBitmap(scaled, x, y, targetW, targetH);
            if (cropped != scaled) scaled.recycle();
            return cropped;
        }

        // ---------- drawing ----------

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c == null) return;
                c.drawColor(0xFF000000);

                long now = System.currentTimeMillis();
                float dt = (lastFrame == 0L) ? 0f : (now - lastFrame) / 1000f;
                if (dt > 0.1f) dt = 0.1f;   // clamp after pauses
                lastFrame = now;
                t += dt;

                if (fade < 1f) {
                    fade += dt / 0.55f;     // ~0.55s crossfade
                    if (fade > 1f) fade = 1f;
                }

                if (!frames.isEmpty()) {
                    if (fade < 1f && prevIndex != curIndex) {
                        drawImage(c, frames.get(prevIndex), 255);
                        drawImage(c, frames.get(curIndex), (int) (255 * fade));
                    } else {
                        drawImage(c, frames.get(curIndex), 255);
                    }
                }
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (IllegalArgumentException ignored) {}
                }
            }

            handler.removeCallbacks(drawRunner);
            // keep animating only while visible (mid-crossfade or ambient Ken Burns)
            if (visible) handler.postDelayed(drawRunner, 33);  // ~30 fps
        }

        private void drawImage(Canvas c, Bitmap bmp, int alpha) {
            if (bmp == null || bmp.isRecycled()) return;
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();

            // slow zoom between ~1.00 and ~1.06
            float zoom = 1.03f + 0.03f * (float) Math.sin(t * 0.16f);
            float vw = width / zoom;
            float vh = height / zoom;
            if (vw > bw) vw = bw;
            if (vh > bh) vh = bh;

            float cx = bw / 2f;
            float cy = bh / 2f;

            // parallax follows the home-screen swipe
            float slackX = bw - vw;
            float panRange = Math.min(slackX, width * 0.12f);
            float panX = (xOffset - 0.5f) * panRange;

            float left = cx - vw / 2f + panX;
            float top = cy - vh / 2f;
            if (left < 0) left = 0;
            if (left > bw - vw) left = bw - vw;
            if (top < 0) top = 0;
            if (top > bh - vh) top = bh - vh;

            Rect src = new Rect(Math.round(left), Math.round(top),
                    Math.round(left + vw), Math.round(top + vh));
            Rect dst = new Rect(0, 0, width, height);
            paint.setAlpha(alpha);
            c.drawBitmap(bmp, src, dst, paint);
        }
    }
}
