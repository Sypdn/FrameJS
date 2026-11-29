package com.syaepuddin.framejs.data.model;

import android.media.MediaCodecInfo;
import java.io.Serializable;
import java.util.Locale;

/**
 * Model data yang menyimpan konfigurasi rendering video.
 */
public class VideoSettings implements Serializable {

    public static final String CODEC_H264 = "H264";
    public static final String CODEC_HEVC = "HEVC";

    private int width = 1920;
    private int height = 1080;
    private int fps = 30;
    private float bitrateMbps = 8.0f;
    private boolean autoBitrate = true;
    private int bitrateMode = MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR;
    private int durationSec = 5;
    private String codec = CODEC_H264;
    private String backgroundColor = "#0F172A";
    private String audioPath = null;
    private String aspectRatioPreset = "16:9";
    private String resolutionPreset = "1080p";

    public VideoSettings() {
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public int getFps() {
        return fps;
    }

    public void setFps(int fps) {
        this.fps = fps;
    }

    public float getBitrateMbps() {
        if (autoBitrate) {
            return calculateAutoBitrate();
        }
        return bitrateMbps;
    }

    public void setBitrateMbps(float bitrateMbps) {
        this.bitrateMbps = bitrateMbps;
    }

    public boolean isAutoBitrate() {
        return autoBitrate;
    }

    public void setAutoBitrate(boolean autoBitrate) {
        this.autoBitrate = autoBitrate;
    }

    public int getBitrateMode() {
        return bitrateMode;
    }

    public void setBitrateMode(int bitrateMode) {
        this.bitrateMode = bitrateMode;
    }

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public String getCodec() {
        return codec;
    }

    public void setCodec(String codec) {
        this.codec = codec;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(String backgroundColor) {
        this.backgroundColor = backgroundColor;
    }

    public String getAudioPath() {
        return audioPath;
    }

    public void setAudioPath(String audioPath) {
        this.audioPath = audioPath;
    }

    public String getAspectRatioPreset() {
        return aspectRatioPreset;
    }

    public void setAspectRatioPreset(String aspectRatioPreset) {
        this.aspectRatioPreset = aspectRatioPreset;
    }

    public String getResolutionPreset() {
        return resolutionPreset;
    }

    public void setResolutionPreset(String resolutionPreset) {
        this.resolutionPreset = resolutionPreset;
    }

    public int getTotalFrames() {
        return fps * durationSec;
    }

    public long getEffectiveBitrateBps() {
        return (long) (getBitrateMbps() * 1_000_000);
    }

    public float calculateAutoBitrate() {
        long totalPixels = (long) width * height;
        float factor = (fps >= 60) ? 0.18f : 0.12f;
        float calculated = (totalPixels * fps * factor) / 1_000_000.0f;
        if (CODEC_HEVC.equalsIgnoreCase(codec)) {
            calculated *= 0.7f; // HEVC 30% lebih hemat bandwidth
        }
        return Math.max(1.0f, Math.min(calculated, 100.0f));
    }

    public long getEstimatedFileSizeBytes() {
        long bps = getEffectiveBitrateBps();
        return (bps * durationSec) / 8;
    }

    public String getFormattedEstimatedFileSize() {
        double mb = getEstimatedFileSizeBytes() / (1024.0 * 1024.0);
        return String.format(Locale.getDefault(), "%.1f", mb);
    }

    public int getEstimatedRenderTimeSec() {
        int totalFrames = getTotalFrames();
        // Asumsi rata-rata kecepatan render WebView + MediaCodec ~20 frame per detik
        return Math.max(1, totalFrames / 20);
    }

    public boolean isValidResolution() {
        return width > 0 && height > 0 && width % 2 == 0 && height % 2 == 0;
    }

    public boolean isValidFps() {
        return fps >= 1 && fps <= 120;
    }
}
