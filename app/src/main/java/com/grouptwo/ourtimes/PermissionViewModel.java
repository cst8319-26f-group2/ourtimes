package com.grouptwo.ourtimes;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class PermissionViewModel extends ViewModel {
    private final MutableLiveData<Boolean> granted = new MutableLiveData<>();

    public LiveData<Boolean> isGranted() {
        return granted;
    }

    public void setGranted(boolean result) { granted.setValue(result); }
}
