package com.syaepuddin.framejs.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.syaepuddin.framejs.data.local.AppDatabase;
import com.syaepuddin.framejs.data.local.PresetEntity;
import com.syaepuddin.framejs.data.model.SampleTemplates;
import com.syaepuddin.framejs.data.model.VideoSettings;
import java.util.List;

/**
 * Shared ViewModel yang mengoordinasikan konfigurasi video dan kode JS antar Fragment.
 */
public class SharedSettingsViewModel extends AndroidViewModel {

    private final MutableLiveData<VideoSettings> videoSettingsLiveData = new MutableLiveData<>(new VideoSettings());
    private final MutableLiveData<String> jsCodeLiveData = new MutableLiveData<>(SampleTemplates.TEXT_ANIMATION);

    private final AppDatabase database;
    private final LiveData<List<PresetEntity>> allPresetsLiveData;

    public SharedSettingsViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
        allPresetsLiveData = database.presetDao().getAllPresets();
    }

    public LiveData<VideoSettings> getVideoSettingsLiveData() {
        return videoSettingsLiveData;
    }

    public LiveData<String> getJsCodeLiveData() {
        return jsCodeLiveData;
    }

    public LiveData<List<PresetEntity>> getAllPresetsLiveData() {
        return allPresetsLiveData;
    }

    public void updateVideoSettings(VideoSettings settings) {
        videoSettingsLiveData.setValue(settings);
    }

    public void updateJsCode(String code) {
        jsCodeLiveData.setValue(code);
    }

    public void savePreset(String name) {
        VideoSettings s = videoSettingsLiveData.getValue();
        if (s == null || name == null || name.trim().isEmpty()) return;

        PresetEntity entity = new PresetEntity();
        entity.name = name.trim();
        entity.width = s.getWidth();
        entity.height = s.getHeight();
        entity.fps = s.getFps();
        entity.bitrateMbps = s.getBitrateMbps();
        entity.autoBitrate = s.isAutoBitrate();
        entity.bitrateMode = s.getBitrateMode();
        entity.durationSec = s.getDurationSec();
        entity.codec = s.getCodec();
        entity.backgroundColor = s.getBackgroundColor();
        entity.aspectRatioPreset = s.getAspectRatioPreset();
        entity.resolutionPreset = s.getResolutionPreset();

        new Thread(() -> database.presetDao().insertPreset(entity)).start();
    }

    public void deletePreset(long id) {
        new Thread(() -> database.presetDao().deletePresetById(id)).start();
    }

    public void applyPreset(PresetEntity preset) {
        VideoSettings s = new VideoSettings();
        s.setWidth(preset.width);
        s.setHeight(preset.height);
        s.setFps(preset.fps);
        s.setBitrateMbps(preset.bitrateMbps);
        s.setAutoBitrate(preset.autoBitrate);
        s.setBitrateMode(preset.bitrateMode);
        s.setDurationSec(preset.durationSec);
        s.setCodec(preset.codec);
        s.setBackgroundColor(preset.backgroundColor);
        s.setAspectRatioPreset(preset.aspectRatioPreset);
        s.setResolutionPreset(preset.resolutionPreset);
        videoSettingsLiveData.setValue(s);
    }
}
