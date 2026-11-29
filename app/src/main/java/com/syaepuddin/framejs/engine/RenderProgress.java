package com.syaepuddin.framejs.engine;

import android.graphics.Bitmap;

/**
 * Model status progres rendering yang dipublikasikan oleh RenderService.
 */
public class RenderProgress {

    public enum Status {
        IDLE,
        PREPARING,
        RUNNING,
        COMPLETED,
        CANCELLED,
        ERROR
    }

    private Status status = Status.IDLE;
    private int currentFrame = 0;
    private int totalFrames = 0;
    private int percentage = 0;
    private long remainingTimeMs = 0;
    private Bitmap lastFrameBitmap = null;
    private String errorMessage = null;
    private String outputVideoPath = null;
    private String outputUriString = null;

    public RenderProgress() {
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public int getCurrentFrame() {
        return currentFrame;
    }

    public void setCurrentFrame(int currentFrame) {
        this.currentFrame = currentFrame;
    }

    public int getTotalFrames() {
        return totalFrames;
    }

    public void setTotalFrames(int totalFrames) {
        this.totalFrames = totalFrames;
    }

    public int getPercentage() {
        return percentage;
    }

    public void setPercentage(int percentage) {
        this.percentage = percentage;
    }

    public long getRemainingTimeMs() {
        return remainingTimeMs;
    }

    public void setRemainingTimeMs(long remainingTimeMs) {
        this.remainingTimeMs = remainingTimeMs;
    }

    public Bitmap getLastFrameBitmap() {
        return lastFrameBitmap;
    }

    public void setLastFrameBitmap(Bitmap lastFrameBitmap) {
        this.lastFrameBitmap = lastFrameBitmap;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getOutputVideoPath() {
        return outputVideoPath;
    }

    public void setOutputVideoPath(String outputVideoPath) {
        this.outputVideoPath = outputVideoPath;
    }

    public String getOutputUriString() {
        return outputUriString;
    }

    public void setOutputUriString(String outputUriString) {
        this.outputUriString = outputUriString;
    }
}
