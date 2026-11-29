package com.syaepuddin.framejs.ui.common;

import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.navigation.NavOptions;
import com.syaepuddin.framejs.R;

/**
 * Helper class untuk efek Liquid Glass lintas versi Android (minSdk 26+).
 * - Android 12+ (API 31+): Menggunakan RenderEffect native / Window background blur.
 * - Android 8–11 (API 26–30): Menggunakan downsampled fast StackBlur bitmap.
 * - Perangkat low-RAM / fallback: Menggunakan panel semi-transparan gradient kaca.
 */
public final class GlassHelper {

    private static final DecelerateInterpolator DECELERATE = new DecelerateInterpolator();
    private static final float PRESS_SCALE = 0.97f;
    private static final long PRESS_DOWN_MS = 150L;
    private static final long PRESS_UP_MS = 200L;
    private static final long BLUR_FRAME_INTERVAL_MS = 32L;

    private GlassHelper() {
    }

    public static boolean isBlurSupported(@NonNull Context context) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null && am.isLowRamDevice()) {
            return false;
        }
        return true;
    }

    public static float dpToPx(@NonNull Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    /**
     * Memotong view sesuai sudut membulat Liquid Glass.
     */
    public static void clipRounded(@NonNull View view, float radiusDp) {
        final float radiusPx = dpToPx(view.getContext(), radiusDp);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radiusPx);
            }
        });
        view.setClipToOutline(true);
    }

    /**
     * Menerapkan efek blur di belakang panel kaca secara efisien (maks 1-2 layer per layar).
     *
     * @param glassContainer Kontainer kaca utama
     * @param blurTarget     ImageView di belakang overlay kaca untuk menampilkan backdrop ter-blur
     * @param sourceView     View saudara (sibling) di belakang glassContainer yang menjadi sumber konten
     * @param cornerRadiusDp Radius sudut dalam dp (20–28dp)
     * @param blurRadiusDp   Radius blur dalam dp (disarankan 14–22dp)
     */
    public static void applyBackdropBlur(
            @NonNull View glassContainer,
            @NonNull ImageView blurTarget,
            @NonNull View sourceView,
            float cornerRadiusDp,
            int blurRadiusDp
    ) {
        clipRounded(glassContainer, cornerRadiusDp);
        clipRounded(blurTarget, cornerRadiusDp);

        Context context = glassContainer.getContext();
        if (!isBlurSupported(context)) {
            blurTarget.setVisibility(View.GONE);
            return;
        }

        blurTarget.setVisibility(View.VISIBLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            float radiusPx = Math.max(1f, dpToPx(context, blurRadiusDp));
            blurTarget.setRenderEffect(
                    RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            );
        }

        final float scaleFactor = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ? 0.2f : 0.14f;
        final int manualBlurRadius = Math.max(4, Math.min(18, blurRadiusDp / 2));

        final BlurController controller = new BlurController(
                glassContainer, blurTarget, sourceView, scaleFactor, manualBlurRadius
        );
        controller.attach();
    }

    /**
     * Menerapkan gaya Liquid Glass pada Dialog atau BottomSheetDialog.
     */
    public static void applyDialogGlass(@NonNull Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) return;

        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            WindowManager wm = (WindowManager) dialog.getContext().getSystemService(Context.WINDOW_SERVICE);
            if (wm != null && wm.isCrossWindowBlurEnabled() && isBlurSupported(dialog.getContext())) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                WindowManager.LayoutParams lp = window.getAttributes();
                lp.setBlurBehindRadius((int) dpToPx(dialog.getContext(), 20));
                lp.dimAmount = 0.25f;
                window.setAttributes(lp);
                return;
            }
        }

        // Fallback untuk Android 8–11 atau saat cross-window blur nonaktif
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.dimAmount = 0.45f;
        window.setAttributes(lp);
    }

    /**
     * Memberikan animasi tekan halus (scale 0.97, 150–200ms, DecelerateInterpolator).
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressAnimation(@NonNull View... views) {
        for (View view : views) {
            if (view == null) continue;
            view.setOnTouchListener((v, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate()
                                .scaleX(PRESS_SCALE)
                                .scaleY(PRESS_SCALE)
                                .setDuration(PRESS_DOWN_MS)
                                .setInterpolator(DECELERATE)
                                .start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(PRESS_UP_MS)
                                .setInterpolator(DECELERATE)
                                .start();
                        break;
                }
                return false;
            });
        }
    }

    /**
     * NavOptions standar untuk transisi antar layar fade + slide yang halus.
     */
    public static NavOptions buildFadeSlideNavOptions(int popUpToId, boolean saveState, boolean restoreState) {
        return new NavOptions.Builder()
                .setEnterAnim(R.anim.nav_enter)
                .setExitAnim(R.anim.nav_exit)
                .setPopEnterAnim(R.anim.nav_pop_enter)
                .setPopExitAnim(R.anim.nav_pop_exit)
                .setLaunchSingleTop(true)
                .setRestoreState(restoreState)
                .setPopUpTo(popUpToId, false, saveState)
                .build();
    }

    private static final class BlurController implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
        private final View glassContainer;
        private final ImageView blurTarget;
        private final View sourceView;
        private final float scaleFactor;
        private final int manualBlurRadius;

        private Bitmap offscreenBitmap;
        private Canvas offscreenCanvas;
        private final int[] glassLocation = new int[2];
        private final int[] sourceLocation = new int[2];
        private long lastCaptureTimeMs = 0L;
        private boolean isCapturing = false;
        private boolean isAttached = false;

        BlurController(View glassContainer, ImageView blurTarget, View sourceView, float scaleFactor, int manualBlurRadius) {
            this.glassContainer = glassContainer;
            this.blurTarget = blurTarget;
            this.sourceView = sourceView;
            this.scaleFactor = scaleFactor;
            this.manualBlurRadius = manualBlurRadius;
        }

        void attach() {
            glassContainer.addOnAttachStateChangeListener(this);
            if (glassContainer.isAttachedToWindow()) {
                onViewAttachedToWindow(glassContainer);
            }
        }

        @Override
        public void onViewAttachedToWindow(@NonNull View v) {
            if (!isAttached) {
                sourceView.getViewTreeObserver().addOnPreDrawListener(this);
                isAttached = true;
            }
        }

        @Override
        public void onViewDetachedFromWindow(@NonNull View v) {
            if (isAttached) {
                sourceView.getViewTreeObserver().removeOnPreDrawListener(this);
                isAttached = false;
            }
            recycleBitmap();
        }

        @Override
        public boolean onPreDraw() {
            if (isCapturing || !glassContainer.isShown() || !sourceView.isShown()) {
                return true;
            }

            int width = glassContainer.getWidth();
            int height = glassContainer.getHeight();
            if (width <= 0 || height <= 0 || sourceView.getWidth() <= 0 || sourceView.getHeight() <= 0) {
                return true;
            }

            long now = android.os.SystemClock.uptimeMillis();
            if (offscreenBitmap != null && (now - lastCaptureTimeMs) < BLUR_FRAME_INTERVAL_MS) {
                return true;
            }

            isCapturing = true;
            try {
                int scaledW = Math.max(8, Math.round(width * scaleFactor));
                int scaledH = Math.max(8, Math.round(height * scaleFactor));

                if (offscreenBitmap == null || offscreenBitmap.getWidth() != scaledW || offscreenBitmap.getHeight() != scaledH) {
                    recycleBitmap();
                    offscreenBitmap = Bitmap.createBitmap(scaledW, scaledH, Bitmap.Config.ARGB_8888);
                    offscreenCanvas = new Canvas(offscreenBitmap);
                }

                glassContainer.getLocationOnScreen(glassLocation);
                sourceView.getLocationOnScreen(sourceLocation);

                float dx = glassLocation[0] - sourceLocation[0];
                float dy = glassLocation[1] - sourceLocation[1];

                offscreenBitmap.eraseColor(Color.TRANSPARENT);
                int saveCount = offscreenCanvas.save();
                offscreenCanvas.scale(scaleFactor, scaleFactor);
                offscreenCanvas.translate(-dx, -dy);

                if (sourceView.getBackground() != null) {
                    sourceView.getBackground().draw(offscreenCanvas);
                }
                sourceView.draw(offscreenCanvas);
                offscreenCanvas.restoreToCount(saveCount);

                // Android 8–11: lakukan fast StackBlur pada bitmap downsampled
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    stackBlurInPlace(offscreenBitmap, manualBlurRadius);
                }

                blurTarget.setImageBitmap(offscreenBitmap);
                lastCaptureTimeMs = now;
            } catch (Exception ignored) {
                // Fallback ke panel semi-transparan jika capture gagal
                blurTarget.setVisibility(View.GONE);
            } finally {
                isCapturing = false;
            }

            return true;
        }

        private void recycleBitmap() {
            if (offscreenBitmap != null && !offscreenBitmap.isRecycled()) {
                offscreenBitmap.recycle();
            }
            offscreenBitmap = null;
            offscreenCanvas = null;
        }
    }

    /**
     * Fast integer StackBlur O(N) untuk Android 8–11 pada bitmap downsampled.
     */
    private static void stackBlurInPlace(@NonNull Bitmap bitmap, int radius) {
        if (radius < 1) return;

        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int[] pix = new int[w * h];
        bitmap.getPixels(pix, 0, w, 0, 0, w, h);

        int wm = w - 1;
        int hm = h - 1;
        int wh = w * h;
        int div = radius + radius + 1;

        int[] r = new int[wh];
        int[] g = new int[wh];
        int[] b = new int[wh];
        int rsum, gsum, bsum, x, y, i, p, yp, yi, yw;
        int[] vmin = new int[Math.max(w, h)];

        int divsum = (div + 1) >> 1;
        divsum *= divsum;
        int[] dv = new int[256 * divsum];
        for (i = 0; i < 256 * divsum; i++) {
            dv[i] = (i / divsum);
        }

        yw = yi = 0;
        int[][] stack = new int[div][3];
        int stackpointer;
        int stackstart;
        int[] sir;
        int rbs;
        int r1 = radius + 1;
        int routsum, goutsum, boutsum;
        int rinsum, ginsum, binsum;

        for (y = 0; y < h; y++) {
            rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
            for (i = -radius; i <= radius; i++) {
                p = pix[yi + Math.min(wm, Math.max(i, 0))];
                sir = stack[i + radius];
                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);
                rbs = r1 - Math.abs(i);
                rsum += sir[0] * rbs;
                gsum += sir[1] * rbs;
                bsum += sir[2] * rbs;
                if (i > 0) {
                    rinsum += sir[0];
                    ginsum += sir[1];
                    binsum += sir[2];
                } else {
                    routsum += sir[0];
                    goutsum += sir[1];
                    boutsum += sir[2];
                }
            }
            stackpointer = radius;

            for (x = 0; x < w; x++) {
                r[yi] = dv[rsum];
                g[yi] = dv[gsum];
                b[yi] = dv[bsum];

                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;

                stackstart = stackpointer - radius + div;
                sir = stack[stackstart % div];

                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];

                if (y == 0) {
                    vmin[x] = Math.min(x + radius + 1, wm);
                }
                p = pix[yw + vmin[x]];

                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);

                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];

                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;

                stackpointer = (stackpointer + 1) % div;
                sir = stack[(stackpointer) % div];

                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];

                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];

                yi++;
            }
            yw += w;
        }

        for (x = 0; x < w; x++) {
            rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
            yp = -radius * w;
            for (i = -radius; i <= radius; i++) {
                yi = Math.max(0, yp) + x;
                sir = stack[i + radius];
                sir[0] = r[yi];
                sir[1] = g[yi];
                sir[2] = b[yi];
                rbs = r1 - Math.abs(i);
                rsum += r[yi] * rbs;
                gsum += g[yi] * rbs;
                bsum += b[yi] * rbs;
                if (i > 0) {
                    rinsum += sir[0];
                    ginsum += sir[1];
                    binsum += sir[2];
                } else {
                    routsum += sir[0];
                    goutsum += sir[1];
                    boutsum += sir[2];
                }
                if (i < hm) {
                    yp += w;
                }
            }
            yi = x;
            stackpointer = radius;
            for (y = 0; y < h; y++) {
                pix[yi] = (0xff000000 & pix[yi]) | (dv[rsum] << 16) | (dv[gsum] << 8) | dv[bsum];

                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;

                stackstart = stackpointer - radius + div;
                sir = stack[stackstart % div];

                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];

                if (x == 0) {
                    vmin[y] = Math.min(y + r1, hm) * w;
                }
                p = x + vmin[y];

                sir[0] = r[p];
                sir[1] = g[p];
                sir[2] = b[p];

                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];

                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;

                stackpointer = (stackpointer + 1) % div;
                sir = stack[stackpointer];

                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];

                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];

                yi += w;
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h);
    }
}
