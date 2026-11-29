package com.syaepuddin.framejs.engine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Mengelola WebView offscreen di main thread untuk me-render frame JavaScript ke Bitmap.
 */
public class OffscreenWebRenderer {

    private static final String TAG = "OffscreenWebRenderer";

    private final Context context;
    private final Handler mainHandler;
    private WebView webView;
    private Bitmap frameBitmap;
    private Canvas bitmapCanvas;
    private int width;
    private int height;
    private int bgColorInt = 0xFF0F172A;
    private boolean isLoaded = false;

    public interface FrameCallback {
        void onFrameRendered(Bitmap bitmap);
    }

    public interface LoadCallback {
        void onLoaded();
        void onError(String error);
    }

    public OffscreenWebRenderer(Context context) {
        this.context = context;
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void init(int width, int height, String bgColor, String htmlData, LoadCallback loadCallback) {
        this.width = width;
        this.height = height;
        if (bgColor != null) {
            try {
                this.bgColorInt = Color.parseColor(bgColor);
            } catch (Exception e) {
                this.bgColorInt = 0xFF0F172A;
            }
        }

        mainHandler.post(() -> {
            try {
                if (webView != null) {
                    webView.destroy();
                }

                try {
                    WebView.enableSlowWholeDocumentDraw();
                } catch (Exception ignored) {}

                webView = new WebView(context);
                webView.setBackgroundColor(bgColorInt);
                WebSettings settings = webView.getSettings();
                settings.setJavaScriptEnabled(true);
                settings.setDomStorageEnabled(true);
                settings.setAllowFileAccess(true);
                settings.setDatabaseEnabled(true);

                // Hardware acceleration offscreen layout setup
                webView.setLayoutParams(new ViewGroup.LayoutParams(width, height));
                webView.measure(
                        android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                        android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY)
                );
                webView.layout(0, 0, width, height);

                // Reusable bitmap buffer untuk mencegah memory leak dan GC thrashing
                frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                bitmapCanvas = new Canvas(frameBitmap);
                bitmapCanvas.drawColor(bgColorInt);

                webView.setWebChromeClient(new WebChromeClient() {
                    @Override
                    public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                        Log.d("FrameJS_Console", consoleMessage.message() + " ["
                                + consoleMessage.sourceId() + ":" + consoleMessage.lineNumber() + "]");
                        return true;
                    }
                });

                webView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        super.onPageFinished(view, url);
                        isLoaded = true;
                        if (loadCallback != null) {
                            loadCallback.onLoaded();
                        }
                    }
                });

                webView.loadDataWithBaseURL("https://localhost/", htmlData, "text/html", "UTF-8", null);

            } catch (Exception e) {
                if (loadCallback != null) {
                    loadCallback.onError("Gagal menginisialisasi WebView: " + e.getMessage());
                }
            }
        });
    }

    public void renderNextFrame(FrameCallback callback) {
        mainHandler.post(() -> {
            if (webView == null || !isLoaded) return;

            webView.evaluateJavascript("window.__stepFrame();", value -> {
                boolean frameExtracted = false;

                if (value != null && !value.equals("null") && !value.equals("\"\"")) {
                    try {
                        String dataUrl = value;
                        if (dataUrl.startsWith("\"") && dataUrl.endsWith("\"") && dataUrl.length() >= 2) {
                            dataUrl = dataUrl.substring(1, dataUrl.length() - 1);
                        }
                        dataUrl = dataUrl.replace("\\\"", "\"").replace("\\\\", "\\");

                        int comma = dataUrl.indexOf(',');
                        if (comma != -1) {
                            String base64 = dataUrl.substring(comma + 1);
                            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                            Bitmap decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            if (decoded != null) {
                                if (bitmapCanvas != null) {
                                    bitmapCanvas.drawColor(bgColorInt);
                                    bitmapCanvas.drawBitmap(decoded, null, new Rect(0, 0, width, height), null);
                                }
                                decoded.recycle();
                                frameExtracted = true;
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Gagal decode frame dari toDataURL", e);
                    }
                }

                if (!frameExtracted && bitmapCanvas != null) {
                    try {
                        webView.draw(bitmapCanvas);
                    } catch (Exception e) {
                        Log.e(TAG, "Fallback webView.draw gagal", e);
                    }
                }

                if (callback != null) {
                    callback.onFrameRendered(frameBitmap);
                }
            });
        });
    }

    public void destroy() {
        mainHandler.post(() -> {
            if (webView != null) {
                webView.stopLoading();
                webView.destroy();
                webView = null;
            }
            if (frameBitmap != null && !frameBitmap.isRecycled()) {
                frameBitmap.recycle();
                frameBitmap = null;
            }
            bitmapCanvas = null;
            isLoaded = false;
        });
    }
}
