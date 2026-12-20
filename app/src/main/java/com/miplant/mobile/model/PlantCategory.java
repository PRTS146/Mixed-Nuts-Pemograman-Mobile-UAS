package com.miplant.mobile.model;

import com.miplant.mobile.R;
import java.util.Arrays;
import java.util.List;

public class PlantCategory {
    public final String id, name, shortLabel, moistureRangeLabel;
    public final int minMoisture, maxMoisture, recommendedHumidityMin, recommendedHumidityMax;
    public final int recommendedTempMinC, recommendedTempMaxC, iconBgColor, iconBorderColor, accentColor, iconDrawableRes;

    public PlantCategory(String id, String name, String shortLabel, int minM, int maxM, String rangeLabel,
                         int recHMin, int recHMax, int recTMin, int recTMax,
                         int bg, int border, int accent, int iconRes) {
        this.id = id; this.name = name; this.shortLabel = shortLabel;
        this.minMoisture = minM; this.maxMoisture = maxM; this.moistureRangeLabel = rangeLabel;
        this.recommendedHumidityMin = recHMin; this.recommendedHumidityMax = recHMax;
        this.recommendedTempMinC = recTMin; this.recommendedTempMaxC = recTMax;
        this.iconBgColor = bg; this.iconBorderColor = border; this.accentColor = accent; this.iconDrawableRes = iconRes;
    }

    public static final PlantCategory FLOWERING = new PlantCategory("flowering", "Flowering Plant", "Flowering", 45, 65, "Moisture: 45–65%", 40, 65, 18, 30, 0xFFD97706, 0xFFB45309, 0xFFFACC15, R.drawable.ic_cat_flowering);
    public static final PlantCategory SUCCULENT = new PlantCategory("succulent", "Succulent/Cacti", "Succulent/Cacti", 15, 30, "Moisture: 15–30%", 20, 50, 18, 34, 0xFF0D9488, 0xFF0F766E, 0xFF4ADE80, R.drawable.ic_cat_succulent);
    public static final PlantCategory TROPICAL = new PlantCategory("tropical", "Tropical Foliage", "Tropical Foliage", 50, 70, "Moisture: 50–70%", 55, 80, 20, 31, 0xFF059669, 0xFF047857, 0xFF34D399, R.drawable.ic_cat_tropical);
    public static final PlantCategory HERBS = new PlantCategory("herbs", "Herbs & Seedlings", "Herbs & Seedlings", 55, 75, "Moisture: 55–75%", 45, 70, 18, 28, 0xFF65A30D, 0xFF4D7C0F, 0xFFA3E635, R.drawable.ic_cat_herbs);
    public static final List<PlantCategory> ALL = Arrays.asList(FLOWERING, SUCCULENT, TROPICAL, HERBS);

    public static PlantCategory byId(String id) {
        if (id != null) for (PlantCategory c : ALL) if (c.id.equalsIgnoreCase(id.trim())) return c;
        return TROPICAL;
    }

    public static PlantCategory resolve(String raw) {
        if (raw == null) return TROPICAL;
        String n = raw.trim().toLowerCase();
        for (PlantCategory c : ALL) if (c.id.equals(n) || c.name.toLowerCase().equals(n) || c.shortLabel.toLowerCase().equals(n)) return c;
        if (n.contains("succulent") || n.contains("cact")) return SUCCULENT;
        if (n.contains("herb") || n.contains("seedling")) return HERBS;
        if (n.contains("flower")) return FLOWERING;
        return TROPICAL;
    }
}