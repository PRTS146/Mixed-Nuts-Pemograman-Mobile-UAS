package com.miplant.mobile.model;

public class DiscoveredDevice {
    public String id, ipAddress, signalStrength, networkName, deviceCode, deviceName, macAddress;
    public DiscoveredDevice(String id, String ipAddress, String signalStrength, String networkName,
                            String deviceCode, String deviceName, String macAddress) {
        this.id = id; this.ipAddress = ipAddress;
        this.signalStrength = signalStrength != null ? signalStrength : "good";
        this.networkName = networkName != null ? networkName : "HOME_2.4G";
        this.deviceCode = deviceCode; this.deviceName = deviceName; this.macAddress = macAddress;
    }
}