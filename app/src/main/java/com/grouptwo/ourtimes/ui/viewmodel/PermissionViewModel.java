package com.grouptwo.ourtimes.ui.viewmodel;

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class PermissionViewModel extends ViewModel {
    private final MutableLiveData<Boolean> granted = new MutableLiveData<>();

    public LiveData<Boolean> isGranted() {
        return granted;
    }

    public void setGranted(boolean result) {
        granted.setValue(result);
    }
}
