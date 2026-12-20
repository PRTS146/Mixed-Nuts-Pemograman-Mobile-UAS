package com.miplant.mobile;

import com.miplant.mobile.model.PlantCategory;
import com.miplant.mobile.service.DeviceService;
import com.miplant.mobile.util.InputSanitizer;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MiPlantFeatureTest {

    @Test
    public void wateringDefaults_areValid() {
        assertEquals(4000L, DeviceService.DEFAULT_WATERING_DURATION_MS);
        assertEquals(300, DeviceService.DEFAULT_COOLDOWN_SEC);
    }

    @Test
    public void wateringState_holdsStatusAndCooldown() {
        DeviceService.WateringState state = new DeviceService.WateringState("cooldown", 120);
        assertEquals("cooldown", state.status);
        assertEquals(120, state.remainingCooldownSec);
    }

    @Test
    public void wateringLock_preservesTimestamps() {
        DeviceService.WateringLock lock = new DeviceService.WateringLock(1000L, 5000L);
        assertEquals(1000L, lock.wateringEndsAt);
        assertEquals(5000L, lock.cooldownEndsAt);
    }

    @Test
    public void inputSanitizer_stripsSpecialCharsAndUppercases() {
        assertEquals("ESP99", InputSanitizer.sanitizeDeviceCodeInput("#esp-99!"));
    }

    @Test
    public void plantCategory_unknownFallsBackSafely() {
        PlantCategory cat = PlantCategory.byId("nonexistent");
        assertTrue(cat.minMoisture >= 0 && cat.minMoisture < cat.maxMoisture && cat.maxMoisture <= 100);
    }
}