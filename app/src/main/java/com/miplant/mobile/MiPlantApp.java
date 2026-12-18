package com.miplant.mobile;

import android.app.Application;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.service.DeviceService;
import com.miplant.mobile.util.SessionManager;

public class MiPlantApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager.init(this);
        String savedToken = SessionManager.getInstance().getAuthToken();
        if (savedToken != null && !savedToken.isEmpty()) ApiClient.setAuthToken(savedToken);
        DeviceService.getInstance().hydrateWateringLocks();
    }
}