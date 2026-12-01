package com.grouptwo.ourtimes.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.grouptwo.ourtimes.data.AppDatabase;
import com.grouptwo.ourtimes.data.MemoryValidator;
import com.grouptwo.ourtimes.data.dao.MemoryDao;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Single source of truth for memories (Data Layer in the architecture diagram).
 *
 * The ViewModel only talks to this class, never to Room directly, so the storage details
 * (Room, threading, validation) can change without touching the UI.
 * https://developer.android.com/topic/architecture/data-layer
 */
public class MemoryRepository {
    private static final String TAG = "MemoryRepository";

    /** Result of a write, delivered on the main thread so the UI can react to it safely. */
    public interface Callback {
        /**
         * @param success      true if the database was changed
         * @param id           row id of the affected memory (-1 on failure)
         * @param errorMessage user-friendly reason when success is false
         */
        void onComplete(boolean success, long id, @Nullable String errorMessage);
    }

    private final MemoryDao memoryDao;
    private final ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public MemoryRepository(@NonNull Context context) {
        this(AppDatabase.getInstance(context).memoryDao(), AppDatabase.databaseExecutor);
    }

    // Lets tests pass an in-memory database and a direct executor
    public MemoryRepository(@NonNull MemoryDao memoryDao, @NonNull ExecutorService executor) {
        this.memoryDao = memoryDao;
        this.executor = executor;
    }

    // ---- Reads (LiveData: Room runs these off the main thread and re-emits on every change) ----

    public LiveData<List<MemoryEntity>> getAllMemories() {
        return memoryDao.getAllMemories();
    }

    public LiveData<MemoryEntity> getMemoryById(int id) {
        return memoryDao.getMemoryById(id);
    }

    // ---- Writes (validated, then run on the background executor) ----

    public void insert(@NonNull MemoryEntity memory, @Nullable Callback callback) {
        String error = MemoryValidator.validate(memory);
        if (error != null) {
            deliver(callback, false, -1, error);
            return;
        }

        executor.execute(() -> {
            try {
                long id = memoryDao.insert(memory);
                deliver(callback, true, id, null);
            } catch (Exception e) {
                Log.e(TAG, "Insert failed", e);
                deliver(callback, false, -1, "Couldn't save the memory. Please try again.");
            }
        });
    }

    public void update(@NonNull MemoryEntity memory, @Nullable Callback callback) {
        String error = MemoryValidator.validate(memory);
        if (error != null) {
            deliver(callback, false, memory.id, error);
            return;
        }

        executor.execute(() -> {
            try {
                boolean updated = memoryDao.update(memory) > 0;
                deliver(callback, updated, memory.id, updated ? null : "This memory no longer exists.");
            } catch (Exception e) {
                Log.e(TAG, "Update failed", e);
                deliver(callback, false, memory.id, "Couldn't update the memory. Please try again.");
            }
        });
    }

    public void delete(@NonNull MemoryEntity memory, @Nullable Callback callback) {
        executor.execute(() -> {
            try {
                boolean deleted = memoryDao.delete(memory) > 0;
                deliver(callback, deleted, memory.id, deleted ? null : "This memory no longer exists.");
            } catch (Exception e) {
                Log.e(TAG, "Delete failed", e);
                deliver(callback, false, memory.id, "Couldn't delete the memory. Please try again.");
            }
        });
    }

    public void deleteById(int memoryId, @Nullable Callback callback) {
        executor.execute(() -> {
            try {
                boolean deleted = memoryDao.deleteById(memoryId) > 0;
                deliver(callback, deleted, memoryId, deleted ? null : "This memory no longer exists.");
            } catch (Exception e) {
                Log.e(TAG, "Delete failed", e);
                deliver(callback, false, memoryId, "Couldn't delete the memory. Please try again.");
            }
        });
    }

    private void deliver(@Nullable Callback callback, boolean success, long id, @Nullable String errorMessage) {
        if (callback != null) {
            mainHandler.post(() -> callback.onComplete(success, id, errorMessage));
        }
    }
}
