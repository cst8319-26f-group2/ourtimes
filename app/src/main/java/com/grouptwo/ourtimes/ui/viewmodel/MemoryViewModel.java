package com.grouptwo.ourtimes.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.data.repository.MemoryRepository;

import java.util.List;

/**
 * Holds memory state for the UI and survives configuration changes (e.g. screen rotation).
 *
 * Fragments should get it scoped to the Activity so the Gallery and Edit screens share one instance:
 *   new ViewModelProvider(requireActivity()).get(MemoryViewModel.class)
 *
 * Fragments observe the LiveData below and call the write methods; they never touch the repository
 * or database themselves.
 */
public class MemoryViewModel extends AndroidViewModel {
    private final MemoryRepository repository;
    private final LiveData<List<MemoryEntity>> allMemories;

    // One-off messages for the UI (e.g. "Title is required"). Cleared once shown.
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    // Id of the last memory saved successfully; the Edit screen can observe this to close itself.
    private final MutableLiveData<Long> lastSavedId = new MutableLiveData<>();

    public MemoryViewModel(@NonNull Application application) {
        super(application);
        this.repository = new MemoryRepository(application);
        this.allMemories = repository.getAllMemories();
    }

    public LiveData<List<MemoryEntity>> getAllMemories() {
        return allMemories;
    }

    public LiveData<MemoryEntity> getMemory(int id) {
        return repository.getMemoryById(id);
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Long> getLastSavedId() {
        return lastSavedId;
    }

    /** Call after the UI has shown the error so it isn't shown again on rotation. */
    public void clearError() {
        errorMessage.setValue(null);
    }

    /** Inserts a new memory (id == 0) or updates an existing one. */
    public void save(@NonNull MemoryEntity memory) {
        MemoryRepository.Callback callback = (success, id, error) -> {
            if (success) {
                lastSavedId.setValue(id);
            } else {
                errorMessage.setValue(error);
            }
        };

        if (memory.id == 0) {
            repository.insert(memory, callback);
        } else {
            repository.update(memory, callback);
        }
    }

    public void delete(@NonNull MemoryEntity memory) {
        repository.delete(memory, (success, id, error) -> {
            if (!success) {
                errorMessage.setValue(error);
            }
        });
    }

    public void deleteById(int memoryId) {
        repository.deleteById(memoryId, (success, id, error) -> {
            if (!success) {
                errorMessage.setValue(error);
            }
        });
    }
}
