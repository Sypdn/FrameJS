package com.syaepuddin.framejs.engine;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Menggabungkan trek audio lokal ke dalam file MP4 hasil render video.
 */
public class AudioMuxerHelper {

    private static final int BUFFER_SIZE = 1024 * 1024;

    public static boolean muxAudio(Context context, File videoFile, String audioPathStr, File outputFile, int durationSec) {
        if (audioPathStr == null || audioPathStr.trim().isEmpty()) {
            return false;
        }

        MediaExtractor videoExtractor = new MediaExtractor();
        MediaExtractor audioExtractor = new MediaExtractor();
        MediaMuxer muxer = null;

        try {
            videoExtractor.setDataSource(videoFile.getAbsolutePath());

            Uri audioUri = Uri.parse(audioPathStr);
            if (audioPathStr.startsWith("content://") || audioPathStr.startsWith("file://")) {
                audioExtractor.setDataSource(context, audioUri, null);
            } else {
                audioExtractor.setDataSource(audioPathStr);
            }

            int videoTrackIndex = -1;
            MediaFormat videoFormat = null;
            for (int i = 0; i < videoExtractor.getTrackCount(); i++) {
                MediaFormat format = videoExtractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("video/")) {
                    videoTrackIndex = i;
                    videoFormat = format;
                    break;
                }
            }

            int audioTrackIndex = -1;
            MediaFormat audioFormat = null;
            for (int i = 0; i < audioExtractor.getTrackCount(); i++) {
                MediaFormat format = audioExtractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrackIndex = i;
                    audioFormat = format;
                    break;
                }
            }

            if (videoTrackIndex < 0 || audioTrackIndex < 0) {
                return false;
            }

            videoExtractor.selectTrack(videoTrackIndex);
            audioExtractor.selectTrack(audioTrackIndex);

            muxer = new MediaMuxer(outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int newVideoTrack = muxer.addTrack(videoFormat);
            int newAudioTrack = muxer.addTrack(audioFormat);
            muxer.start();

            ByteBuffer buffer = ByteBuffer.allocate(BUFFER_SIZE);
            MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();

            // Copy Video Track
            while (true) {
                bufferInfo.size = videoExtractor.readSampleData(buffer, 0);
                if (bufferInfo.size < 0) {
                    break;
                }
                bufferInfo.presentationTimeUs = videoExtractor.getSampleTime();
                int sampleFlags = videoExtractor.getSampleFlags();
                int flags = 0;
                if ((sampleFlags & MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    flags |= MediaCodec.BUFFER_FLAG_KEY_FRAME;
                }
                bufferInfo.flags = flags;
                muxer.writeSampleData(newVideoTrack, buffer, bufferInfo);
                videoExtractor.advance();
            }

            // Copy Audio Track up to video duration
            long maxDurationUs = (long) durationSec * 1_000_000L;
            while (true) {
                bufferInfo.size = audioExtractor.readSampleData(buffer, 0);
                if (bufferInfo.size < 0) {
                    break;
                }
                long sampleTime = audioExtractor.getSampleTime();
                if (sampleTime > maxDurationUs) {
                    break;
                }
                bufferInfo.presentationTimeUs = sampleTime;
                int audioSampleFlags = audioExtractor.getSampleFlags();
                int aFlags = 0;
                if ((audioSampleFlags & MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    aFlags |= MediaCodec.BUFFER_FLAG_KEY_FRAME;
                }
                bufferInfo.flags = aFlags;
                muxer.writeSampleData(newAudioTrack, buffer, bufferInfo);
                audioExtractor.advance();
            }

            return true;

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        } finally {
            try {
                videoExtractor.release();
                audioExtractor.release();
                if (muxer != null) {
                    muxer.stop();
                    muxer.release();
                }
            } catch (Exception ignored) {}
        }
    }
}
