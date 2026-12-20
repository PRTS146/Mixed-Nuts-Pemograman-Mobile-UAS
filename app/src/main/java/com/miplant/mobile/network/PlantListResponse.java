package com.miplant.mobile.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PlantListResponse {
    public boolean success;
    public List<PlantRecord> data;

    public static class PlantRecord {
        @SerializedName("plant_uuid")
        public String plantUuid;

        @SerializedName("plant_name")
        public String plantName;

        @SerializedName("device_uuid")
        public String deviceUuid;

        @SerializedName("device_code")
        public String deviceCode;

        @SerializedName("api_key")
        public String apiKey;

        @SerializedName("device_name")
        public String deviceName;

        public String description;
    }
}
