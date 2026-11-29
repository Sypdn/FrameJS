package com.syaepuddin.framejs.engine;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.provider.MediaStore;
import androidx.core.app.NotificationCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.data.local.AppDatabase;
import com.syaepuddin.framejs.data.local.RenderHistoryEntity;
import com.syaepuddin.framejs.data.model.VideoSettings;
import com.syaepuddin.framejs.ui.MainActivity;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Foreground Service yang menjalankan eksekusi rendering di background,
 * memperbarui notifikasi progres, serta menyimpan hasil video ke MediaStore dan Room.
 */
public class RenderService extends Service {

    public static final String ACTION_START_RENDER = "com.syaepuddin.framejs.START_RENDER";
    public static final String ACTION_CANCEL_RENDER = "com.syaepuddin.framejs.CANCEL_RENDER";

    public static final String EXTRA_JS_CODE = "extra_js_code";
    public static final String EXTRA_SETTINGS = "extra_settings";

    private static final String CHANNEL_ID = "framejs_render_channel";
    private static final int NOTIF_ID = 1001;

    private final IBinder binder = new LocalBinder();
    private static final MutableLiveData<RenderProgress> progressLiveData = new MutableLiveData<>(new RenderProgress());

    private HandlerThread renderThread;
    private Handler renderHandler;
    private Handler mainHandler;

    private OffscreenWebRenderer webRenderer;
    private VideoEncoder videoEncoder;

    private final AtomicBoolean isCancelled = new AtomicBoolean(false);
    private final AtomicBoolean isRendering = new AtomicBoolean(false);

    private NotificationManager notificationManager;
    private NotificationCompat.Builder notificationBuilder;

    public class LocalBinder extends Binder {
        public RenderService getService() {
            return RenderService.this;
        }
    }

    public static LiveData<RenderProgress> getProgressLiveData() {
        return progressLiveData;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        mainHandler = new Handler(Looper.getMainLooper());

        renderThread = new HandlerThread("FrameJS_RenderThread");
        renderThread.start();
        renderHandler = new Handler(renderThread.getLooper());

        createNotificationChannel();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_CANCEL_RENDER.equals(action)) {
            cancelRender();
        } else if (ACTION_START_RENDER.equals(action)) {
            String jsCode = intent.getStringExtra(EXTRA_JS_CODE);
            VideoSettings settings = (VideoSettings) intent.getSerializableExtra(EXTRA_SETTINGS);
            if (jsCode != null && settings != null) {
                startForegroundServiceNotification();
                startRenderInternal(jsCode, settings);
            }
        }

        return START_NOT_STICKY;
    }

    public void cancelRender() {
        if (isRendering.get()) {
            isCancelled.set(true);
            updateProgressState(p -> {
                p.setStatus(RenderProgress.Status.CANCELLED);
                p.setErrorMessage(getString(R.string.msg_render_cancelled));
            });
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
    }

    private void startForegroundServiceNotification() {
        Intent cancelIntent = new Intent(this, RenderService.class);
        cancelIntent.setAction(ACTION_CANCEL_RENDER);
        PendingIntent cancelPendingIntent = PendingIntent.getService(
                this, 0, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent openActivityIntent = new Intent(this, MainActivity.class);
        openActivityIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                this, 0, openActivityIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(getString(R.string.notif_title_rendering))
                .setContentText("Memulai proses rendering...")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setContentIntent(openPendingIntent)
                .setProgress(100, 0, false)
                .addAction(0, getString(R.string.btn_cancel_render), cancelPendingIntent);

        startForeground(NOTIF_ID, notificationBuilder.build());
    }

    private void startRenderInternal(String userJs, VideoSettings settings) {
        if (isRendering.getAndSet(true)) {
            return;
        }
        isCancelled.set(false);

        updateProgressState(p -> {
            p.setStatus(RenderProgress.Status.PREPARING);
            p.setCurrentFrame(0);
            p.setTotalFrames(settings.getTotalFrames());
            p.setPercentage(0);
            p.setErrorMessage(null);
        });

        renderHandler.post(() -> {
            File rawVideoFile = null;
            File muxedVideoFile = null;
            long startTimeMs = System.currentTimeMillis();

            try {
                // Inisialisasi file sementara
                File cacheDir = getCacheDir();
                rawVideoFile = new File(cacheDir, "temp_raw_render.mp4");
                if (rawVideoFile.exists()) rawVideoFile.delete();

                muxedVideoFile = new File(cacheDir, "temp_muxed_render.mp4");
                if (muxedVideoFile.exists()) muxedVideoFile.delete();

                // 1. Injeksi HTML / JS Deterministik
                String htmlContent = DeterministicClockInjector.wrapHtml(
                        userJs, settings.getWidth(), settings.getHeight(),
                        settings.getBackgroundColor(), settings.getFps()
                );

                // 2. Persiapkan Encoder
                videoEncoder = new VideoEncoder(settings, rawVideoFile);
                videoEncoder.prepare();

                // 3. Persiapkan WebView Offscreen
                webRenderer = new OffscreenWebRenderer(getApplicationContext());

                final File finalRawFile = rawVideoFile;
                final File finalMuxedFile = muxedVideoFile;

                webRenderer.init(settings.getWidth(), settings.getHeight(), settings.getBackgroundColor(), htmlContent, new OffscreenWebRenderer.LoadCallback() {
                    @Override
                    public void onLoaded() {
                        if (isCancelled.get()) {
                            cleanup(finalRawFile, finalMuxedFile);
                            return;
                        }
                        updateProgressState(p -> p.setStatus(RenderProgress.Status.RUNNING));
                        // Mulai rendering frame demi frame secara rekursif
                        renderFrameLoop(0, settings.getTotalFrames(), settings, finalRawFile, finalMuxedFile, startTimeMs);
                    }

                    @Override
                    public void onError(String error) {
                        handleError(error, finalRawFile, finalMuxedFile);
                    }
                });

            } catch (Exception e) {
                handleError("Gagal menyiapkan encoder: " + e.getMessage(), rawVideoFile, muxedVideoFile);
            }
        });
    }

    private void renderFrameLoop(int frameIndex, int totalFrames, VideoSettings settings, File rawFile, File muxedFile, long startTimeMs) {
        if (isCancelled.get()) {
            cleanup(rawFile, muxedFile);
            return;
        }

        if (frameIndex >= totalFrames) {
            // Selesai pengumpulan frame
            renderHandler.post(() -> finalizeRender(settings, rawFile, muxedFile));
            return;
        }

        webRenderer.renderNextFrame(bitmap -> renderHandler.post(() -> {
            if (isCancelled.get()) {
                cleanup(rawFile, muxedFile);
                return;
            }

            try {
                // Encode frame bitmap
                videoEncoder.encodeFrame(bitmap, frameIndex);

                // Hitung kemajuan dan sisa waktu
                int current = frameIndex + 1;
                int percent = (int) ((current * 100.0f) / totalFrames);
                long elapsed = System.currentTimeMillis() - startTimeMs;
                long estTotalTime = (elapsed / current) * totalFrames;
                long remainingMs = Math.max(0, estTotalTime - elapsed);

                // Optimasi memori: update preview bitmap setiap 5 frame atau pada frame terakhir
                if (current % 5 == 0 || current == totalFrames) {
                    int previewW = 480;
                    int previewH = Math.max(1, (int) (previewW * ((float) settings.getHeight() / settings.getWidth())));
                    Bitmap previewBitmap = Bitmap.createScaledBitmap(bitmap, previewW, previewH, true);

                    updateProgressState(p -> {
                        p.setStatus(RenderProgress.Status.RUNNING);
                        p.setCurrentFrame(current);
                        p.setTotalFrames(totalFrames);
                        p.setPercentage(percent);
                        p.setRemainingTimeMs(remainingMs);
                        Bitmap old = p.getLastFrameBitmap();
                        p.setLastFrameBitmap(previewBitmap);
                        if (old != null && !old.isRecycled()) {
                            old.recycle();
                        }
                    });
                } else {
                    updateProgressState(p -> {
                        p.setStatus(RenderProgress.Status.RUNNING);
                        p.setCurrentFrame(current);
                        p.setTotalFrames(totalFrames);
                        p.setPercentage(percent);
                        p.setRemainingTimeMs(remainingMs);
                    });
                }

                // Update Notifikasi setiap 5 frame
                if (current % 5 == 0 || current == totalFrames) {
                    updateNotificationProgress(current, totalFrames, percent);
                }

                // Lanjut ke frame berikutnya
                renderFrameLoop(current, totalFrames, settings, rawFile, muxedFile, startTimeMs);

            } catch (Exception e) {
                handleError("Gagal meng-encode frame " + frameIndex + ": " + e.getMessage(), rawFile, muxedFile);
            }
        }));
    }

    private void finalizeRender(VideoSettings settings, File rawFile, File muxedFile) {
        try {
            // Selesaikan pengodean video
            if (videoEncoder != null) {
                videoEncoder.drainEncoder(true);
                videoEncoder.release();
                videoEncoder = null;
            }

            if (webRenderer != null) {
                webRenderer.destroy();
                webRenderer = null;
            }

            File finalOutputSource = rawFile;

            // Mux audio jika ada
            if (settings.getAudioPath() != null && !settings.getAudioPath().isEmpty()) {
                boolean audioSuccess = AudioMuxerHelper.muxAudio(
                        getApplicationContext(), rawFile, settings.getAudioPath(), muxedFile, settings.getDurationSec()
                );
                if (audioSuccess && muxedFile.exists() && muxedFile.length() > 0) {
                    finalOutputSource = muxedFile;
                }
            }

            // Simpan ke MediaStore Movies/JS2Video
            String fileName = "FrameJS_" + System.currentTimeMillis() + ".mp4";
            Uri savedUri = saveToMediaStore(finalOutputSource, fileName);

            if (savedUri != null) {
                // Simpan ke Room Database
                RenderHistoryEntity history = new RenderHistoryEntity();
                history.title = fileName;
                history.filePath = finalOutputSource.getAbsolutePath();
                history.uriString = savedUri.toString();
                history.width = settings.getWidth();
                history.height = settings.getHeight();
                history.fps = settings.getFps();
                history.bitrateMbps = settings.getBitrateMbps();
                history.durationSec = settings.getDurationSec();
                history.fileSizeBytes = finalOutputSource.length();
                history.timestamp = System.currentTimeMillis();

                new Thread(() -> AppDatabase.getInstance(getApplicationContext()).renderHistoryDao().insertHistory(history)).start();

                updateProgressState(p -> {
                    p.setStatus(RenderProgress.Status.COMPLETED);
                    p.setPercentage(100);
                    p.setOutputVideoPath(history.filePath);
                    p.setOutputUriString(savedUri.toString());
                });

                showCompletionNotification(fileName);
            } else {
                handleError("Gagal menyimpan video ke MediaStore.", rawFile, muxedFile);
            }

        } catch (Exception e) {
            handleError("Gagal menyelesaikan render: " + e.getMessage(), rawFile, muxedFile);
        } finally {
            cleanup(rawFile, muxedFile);
            isRendering.set(false);
            stopForeground(STOP_FOREGROUND_DETACH);
        }
    }

    private Uri saveToMediaStore(File sourceFile, String fileName) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/JS2Video");
        values.put(MediaStore.Video.Media.IS_PENDING, 1);

        Uri collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        Uri itemUri = getContentResolver().insert(collection, values);

        if (itemUri != null) {
            try (OutputStream os = getContentResolver().openOutputStream(itemUri);
                 FileInputStream fis = new FileInputStream(sourceFile)) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, len);
                }
                os.flush();

                values.clear();
                values.put(MediaStore.Video.Media.IS_PENDING, 0);
                getContentResolver().update(itemUri, values, null, null);
                return itemUri;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    private void handleError(String message, File rawFile, File muxedFile) {
        updateProgressState(p -> {
            p.setStatus(RenderProgress.Status.ERROR);
            p.setErrorMessage(message);
        });
        cleanup(rawFile, muxedFile);
        isRendering.set(false);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void updateNotificationProgress(int current, int total, int percent) {
        if (notificationBuilder != null) {
            String text = String.format(Locale.getDefault(), "Frame %d/%d (%d%%)", current, total, percent);
            notificationBuilder.setContentText(text)
                    .setProgress(total, current, false);
            notificationManager.notify(NOTIF_ID, notificationBuilder.build());
        }
    }

    private void showCompletionNotification(String fileName) {
        NotificationCompat.Builder doneNotif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Rendering Selesai!")
                .setContentText("Video " + fileName + " berhasil disimpan di Movies/JS2Video.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        notificationManager.notify(NOTIF_ID + 1, doneNotif.build());
    }

    private void cleanup(File rawFile, File muxedFile) {
        if (videoEncoder != null) {
            videoEncoder.release();
            videoEncoder = null;
        }
        if (webRenderer != null) {
            webRenderer.destroy();
            webRenderer = null;
        }
        if (rawFile != null && rawFile.exists()) rawFile.delete();
        if (muxedFile != null && muxedFile.exists()) muxedFile.delete();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription(getString(R.string.notif_channel_desc));
            notificationManager.createNotificationChannel(channel);
        }
    }

    private interface ProgressMutator {
        void mutate(RenderProgress progress);
    }

    private void updateProgressState(ProgressMutator mutator) {
        mainHandler.post(() -> {
            RenderProgress current = progressLiveData.getValue();
            if (current == null) {
                current = new RenderProgress();
            }
            mutator.mutate(current);
            progressLiveData.setValue(current);
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cleanup(null, null);
        if (renderThread != null) {
            renderThread.quitSafely();
        }
    }
}
