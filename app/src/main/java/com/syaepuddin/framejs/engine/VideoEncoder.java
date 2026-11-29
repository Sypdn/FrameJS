package com.syaepuddin.framejs.engine;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.view.Surface;
import com.syaepuddin.framejs.data.model.VideoSettings;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Mengelola MediaCodec & MediaMuxer untuk meng-encode Bitmap frame demi frame ke MP4.
 */
public class VideoEncoder {

    private static final int TIMEOUT_USEC = 10000;

    private final VideoSettings settings;
    private final File outputFile;

    private MediaCodec encoder;
    private Surface inputSurface;
    private MediaMuxer muxer;
    private int trackIndex = -1;
    private boolean muxerStarted = false;
    private final MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
    private long outputFrameIndex = 0;

    public VideoEncoder(VideoSettings settings, File outputFile) {
        this.settings = settings;
        this.outputFile = outputFile;
    }

    public static boolean isHevcSupported() {
        MediaCodecList list = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
        for (MediaCodecInfo info : list.getCodecInfos()) {
            if (!info.isEncoder()) continue;
            for (String type : info.getSupportedTypes()) {
                if (type.equalsIgnoreCase(MediaFormat.MIMETYPE_VIDEO_HEVC)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void prepare() throws IOException {
        outputFrameIndex = 0;
        String mimeType = VideoSettings.CODEC_HEVC.equalsIgnoreCase(settings.getCodec())
                ? MediaFormat.MIMETYPE_VIDEO_HEVC
                : MediaFormat.MIMETYPE_VIDEO_AVC;

        MediaFormat format = MediaFormat.createVideoFormat(mimeType, settings.getWidth(), settings.getHeight());
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, (int) settings.getEffectiveBitrateBps());
        format.setInteger(MediaFormat.KEY_FRAME_RATE, settings.getFps());
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        try {
            format.setInteger(MediaFormat.KEY_BITRATE_MODE, settings.getBitrateMode());
        } catch (Exception ignored) {}

        encoder = MediaCodec.createEncoderByType(mimeType);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        inputSurface = encoder.createInputSurface();
        encoder.start();

        muxer = new MediaMuxer(outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    }

    public void encodeFrame(Bitmap bitmap, long frameIndex) {
        if (inputSurface == null) return;

        Canvas canvas = inputSurface.lockHardwareCanvas();
        try {
            int bg = 0xFF0F172A;
            if (settings.getBackgroundColor() != null) {
                try {
                    bg = Color.parseColor(settings.getBackgroundColor());
                } catch (Exception ignored) {}
            }
            canvas.drawColor(bg);
            canvas.drawBitmap(bitmap, null, new Rect(0, 0, settings.getWidth(), settings.getHeight()), null);
        } finally {
            inputSurface.unlockCanvasAndPost(canvas);
        }

        drainEncoder(false);
    }

    public void drainEncoder(boolean endOfStream) {
        if (endOfStream) {
            encoder.signalEndOfInputStream();
        }

        while (true) {
            int outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_USEC);
            if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) {
                    break;
                }
            } else if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (muxerStarted) {
                    throw new RuntimeException("Format encoder berubah secara tidak terduga.");
                }
                MediaFormat newFormat = encoder.getOutputFormat();
                trackIndex = muxer.addTrack(newFormat);
                muxer.start();
                muxerStarted = true;
            } else if (outputBufferIndex >= 0) {
                ByteBuffer encodedData = encoder.getOutputBuffer(outputBufferIndex);
                if (encodedData == null) {
                    throw new RuntimeException("Output buffer encoder bernilai null.");
                }

                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                    bufferInfo.size = 0;
                }

                if (bufferInfo.size != 0) {
                    if (!muxerStarted) {
                        throw new RuntimeException("Muxer belum dimulai sebelum data dikirim.");
                    }
                    encodedData.position(bufferInfo.offset);
                    encodedData.limit(bufferInfo.offset + bufferInfo.size);

                    // Pastikan PTS deterministik dan monoton naik mulai dari 0 us
                    long ptsUs = outputFrameIndex * 1_000_000L / settings.getFps();
                    bufferInfo.presentationTimeUs = ptsUs;
                    outputFrameIndex++;

                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo);
                }

                encoder.releaseOutputBuffer(outputBufferIndex, false);

                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }
    }

    public void release() {
        try {
            if (encoder != null) {
                encoder.stop();
                encoder.release();
                encoder = null;
            }
            if (inputSurface != null) {
                inputSurface.release();
                inputSurface = null;
            }
            if (muxer != null) {
                if (muxerStarted) {
                    muxer.stop();
                }
                muxer.release();
                muxer = null;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
