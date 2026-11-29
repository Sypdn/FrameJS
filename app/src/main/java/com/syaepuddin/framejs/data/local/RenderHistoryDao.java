package com.syaepuddin.framejs.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface RenderHistoryDao {
    @Query("SELECT * FROM render_history ORDER BY timestamp DESC")
    LiveData<List<RenderHistoryEntity>> getAllHistory();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertHistory(RenderHistoryEntity item);

    @Query("DELETE FROM render_history WHERE id = :id")
    void deleteHistoryById(long id);
}
