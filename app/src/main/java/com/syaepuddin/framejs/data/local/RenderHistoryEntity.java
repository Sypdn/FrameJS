package com.syaepuddin.framejs.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "render_history")
public class RenderHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public String filePath;
    public String uriString;
    public int width;
    public int height;
    public int fps;
    public float bitrateMbps;
    public int durationSec;
    public long fileSizeBytes;
    public long timestamp;
}
