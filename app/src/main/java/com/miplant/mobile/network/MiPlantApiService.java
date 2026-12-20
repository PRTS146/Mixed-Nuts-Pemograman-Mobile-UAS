package com.miplant.mobile.network;

import com.google.gson.JsonObject;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.PUT;

public interface MiPlantApiService {
    @POST("auth/signin")
    Call<JsonObject> signIn(@Body Map<String, Object> body);

    @POST("auth/signup")
    Call<JsonObject> signUp(@Body Map<String, Object> body);

    @GET("logs/plants")
    Call<PlantListResponse> getPlants(@Header("Authorization") String bearerToken);

    @POST("iot/water")
    Call<JsonObject> triggerWatering(@Header("Authorization") String bearerToken, @Body Map<String, Object> body);

    @PUT("auth/display-name")
    Call<JsonObject> updateDisplayName(@Body Map<String, Object> body);

    @DELETE("logs/plants/{uuid}")
    Call<JsonObject> deletePlant(@Header("Authorization") String bearerToken, @Path("uuid") String uuid);
}
