package com.syaepuddin.framejs.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY id DESC")
    LiveData<List<PresetEntity>> getAllPresets();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertPreset(PresetEntity preset);

    @Query("DELETE FROM presets WHERE id = :id")
    void deletePresetById(long id);
}
