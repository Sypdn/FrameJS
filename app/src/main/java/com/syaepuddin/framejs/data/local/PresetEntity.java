package com.syaepuddin.framejs.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "presets")
public class PresetEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public int width;
    public int height;
    public int fps;
    public float bitrateMbps;
    public boolean autoBitrate;
    public int bitrateMode;
    public int durationSec;
    public String codec;
    public String backgroundColor;
    public String aspectRatioPreset;
    public String resolutionPreset;
}
