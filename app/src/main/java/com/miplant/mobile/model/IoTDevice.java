package com.miplant.mobile.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IoTDevice {
    public static final String MODE_AUTO = "Auto";
    public static final String MODE_SCHEDULED = "Scheduled";
    public static final String MODE_MANUAL = "Manual";
    public static final String METRIC_SOIL = "soilMoisture";
    public static final String METRIC_HUMIDITY = "airHumidity";
    public static final String METRIC_TEMP = "temperature";
    public static final String METRIC_HEIGHT = "plantHeight";
    public static final String RANGE_DAY = "day";
    public static final String RANGE_WEEK = "week";
    public static final String RANGE_MONTH = "month";
    public static final String RANGE_YEAR = "year";

    public String id = "", code = "MP01", name = "MiPlant Smart Pot";
    public String description = "Connected MiPlant IoT monitoring and irrigation node.";
    public String ipAddress = null, mode = MODE_AUTO, categoryId = "tropical", categoryName = "Tropical Foliage";
    public boolean isOnline = true;
    public int targetMinMoisture = 50, targetMaxMoisture = 70, soilMoisturePercent = 50;
    public int airHumidityPercent = 65, temperatureC = 27, plantHeightCm = 25, autoTriggerMoisture = 60;
    public List<Integer> scheduleDays = new ArrayList<>(Arrays.asList(0, 2, 4, 6));
    public String wateringTime = "07:30 AM";
    public List<Integer> moistureHistory = new ArrayList<>();
    public Map<String, Map<String, List<Integer>>> telemetrySeries = new HashMap<>();

    public String getDisplayTitle() {
        String tn = name != null ? name.trim() : "";
        String tc = code != null ? code.trim() : "";
        if (tc.isEmpty()) return tn;
        String suffix = "· " + tc;
        return tn.endsWith(suffix) ? tn.substring(0, tn.length() - suffix.length()).trim() : tn;
    }

    public List<Integer> getSeries(String metricKey, String rangeKey) {
        Map<String, List<Integer>> byRange = telemetrySeries.get(metricKey);
        if (byRange != null && byRange.get(rangeKey) != null && !byRange.get(rangeKey).isEmpty()) return byRange.get(rangeKey);
        return moistureHistory.isEmpty() ? Arrays.asList(soilMoisturePercent) : moistureHistory;
    }

    public static String[] getAxisLabelsForRange(String rangeKey) {
        if (RANGE_WEEK.equals(rangeKey)) return new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        if (RANGE_MONTH.equals(rangeKey)) return new String[]{"Wk 1", "Wk 2", "Wk 3", "Wk 4"};
        if (RANGE_YEAR.equals(rangeKey)) return new String[]{"Jan", "Mar", "May", "Jul", "Sep", "Nov", "Dec"};
        return new String[]{"00h", "04h", "08h", "12h", "16h", "20h", "Now"};
    }

    public static Map<String, Map<String, List<Integer>>> buildInitialSeries(int soil, int hum, int temp, int height) {
        Map<String, Map<String, List<Integer>>> map = new HashMap<>();
        map.put(METRIC_SOIL, buildRange(soil, 0, 100, new int[]{-6,-3,4,1,-2,2,0}, new int[]{-4,2,6,1,-3,3,0}, new int[]{-5,4,-1,0}, new int[]{-8,-3,3,7,2,-1,0}));
        map.put(METRIC_HUMIDITY, buildRange(hum, 0, 100, new int[]{-4,-2,3,1,-1,1,0}, new int[]{-5,-1,4,2,0,-2,0}, new int[]{-3,3,1,0}, new int[]{-6,-2,2,5,3,-1,0}));
        map.put(METRIC_TEMP, buildRange(temp, 5, 50, new int[]{-2,-1,1,2,1,0,0}, new int[]{-1,0,2,1,0,-1,0}, new int[]{-1,1,2,0}, new int[]{-2,-1,1,2,1,0,0}));
        map.put(METRIC_HEIGHT, buildRange(height, 1, 500, new int[]{0,0,0,0,0,0,0}, new int[]{-1,-1,0,0,0,0,0}, new int[]{-3,-2,-1,0}, new int[]{-10,-8,-6,-4,-3,-1,0}));
        return map;
    }

    private static Map<String, List<Integer>> buildRange(int base, int min, int max, int[] d, int[] w, int[] m, int[] y) {
        Map<String, List<Integer>> r = new HashMap<>();
        r.put(RANGE_DAY, offs(base, min, max, d));
        r.put(RANGE_WEEK, offs(base, min, max, w));
        r.put(RANGE_MONTH, offs(base, min, max, m));
        r.put(RANGE_YEAR, offs(base, min, max, y));
        return r;
    }

    private static List<Integer> offs(int base, int min, int max, int[] a) {
        List<Integer> list = new ArrayList<>();
        for (int o : a) list.add(Math.max(min, Math.min(max, base + o)));
        return list;
    }
}