package com.miplant.mobile;

import com.miplant.mobile.model.PlantCategory;
import com.miplant.mobile.network.PlantListResponse;
import com.miplant.mobile.util.InputSanitizer;
import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ExampleUnitTest {

    @Test
    public void testInputSanitizer_DeviceCode() {
        String input = "#dev-01!";
        String sanitized = InputSanitizer.sanitizeDeviceCodeInput(input);
        assertEquals("DEV01", sanitized);
    }

    @Test
    public void testPlantCategory_ById() {
        PlantCategory catFlowering = PlantCategory.byId("flowering");
        assertNotNull(catFlowering);
        assertEquals("Flowering Plant", catFlowering.name);

        PlantCategory catDefault = PlantCategory.byId("unknown_category");
        assertNotNull(catDefault);
        assertEquals("Tropical Foliage", catDefault.name);
    }

    @Test
    public void testPlantCategory_WateringMoistureLimits() {
        PlantCategory cat = PlantCategory.byId("flowering");
        assertTrue(cat.minMoisture < cat.maxMoisture);
        assertTrue(cat.minMoisture >= 0);
        assertTrue(cat.maxMoisture <= 100);
    }

    @Test
    public void testPlantListResponse_ParsesApiEnvelopeWithGson() {
        String json = "{\"success\":true,\"data\":[{\"plant_uuid\":\"plant-1\","
                + "\"plant_name\":\"Basil\",\"device_code\":\"MP01\","
                + "\"api_key\":\"test-key\",\"device_name\":\"Pot 1\"}]}";

        PlantListResponse response = new Gson().fromJson(json, PlantListResponse.class);

        assertTrue(response.success);
        assertEquals(1, response.data.size());
        assertEquals("plant-1", response.data.get(0).plantUuid);
        assertEquals("MP01", response.data.get(0).deviceCode);
        assertEquals("test-key", response.data.get(0).apiKey);
    }
}
