package com.miplant.mobile.ui.main;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.util.SessionManager;

public class MainViewModel extends ViewModel {
    private final MutableLiveData<UserProfile> userProfile = new MutableLiveData<>();
    private final MutableLiveData<String> selectedTab = new MutableLiveData<>("home");

    public MainViewModel() {
        loadUserProfile();
    }

    public void loadUserProfile() {
        if (SessionManager.getInstance() != null) {
            userProfile.setValue(SessionManager.getInstance().getUserProfile());
        }
    }

    public LiveData<UserProfile> getUserProfile() { return userProfile; }
    public LiveData<String> getSelectedTab() { return selectedTab; }
    public void setSelectedTab(String tab) { selectedTab.setValue(tab); }
}
