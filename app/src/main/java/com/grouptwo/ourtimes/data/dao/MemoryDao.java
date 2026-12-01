package com.grouptwo.ourtimes.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.List;

/**
 * Data Access Object for the memory table.
 *
 * Room generates the implementation at compile time, so every query below is checked against
 * the schema when the project builds (a typo in a column name is a build error, not a crash).
 *
 * Methods returning LiveData run asynchronously and re-emit whenever the table changes.
 * Methods returning plain values block, so they must never be called on the main thread
 * (the repository runs them on AppDatabase.databaseExecutor).
 *
 * TODO (Task 3): search / sort / filter queries (title, description, location, date range, rating).
 */
@Dao
public interface MemoryDao {

    /** @return the row id of the new memory */
    @Insert
    long insert(MemoryEntity memory);

    /** @return number of rows updated (0 if the memory no longer exists) */
    @Update
    int update(MemoryEntity memory);

    /** @return number of rows deleted */
    @Delete
    int delete(MemoryEntity memory);

    @Query("DELETE FROM memory WHERE id = :id")
    int deleteById(int id);

    /** Default gallery order: newest memory first. */
    @Query("SELECT * FROM memory ORDER BY timestamp DESC")
    LiveData<List<MemoryEntity>> getAllMemories();

    @Query("SELECT * FROM memory WHERE id = :id")
    LiveData<MemoryEntity> getMemoryById(int id);

    /** Blocking version, used by tests and background work. */
    @Query("SELECT * FROM memory ORDER BY timestamp DESC")
    List<MemoryEntity> getAllMemoriesSync();

    @Query("SELECT COUNT(*) FROM memory")
    int count();

    /** Get the memory's attachment URI if it exists.
     * @return The URI as a String, or 'null' if there's no attachment. */
    @Query("SELECT attachment_uri FROM memory WHERE id = :id")
    String getAttachmentUriFromId(int id);
}
