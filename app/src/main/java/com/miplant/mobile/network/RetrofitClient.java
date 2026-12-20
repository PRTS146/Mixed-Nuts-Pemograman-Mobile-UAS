package com.miplant.mobile.network;

import com.miplant.mobile.BuildConfig;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import java.util.concurrent.TimeUnit;

public final class RetrofitClient {
    private static volatile Retrofit instance;
    private static volatile MiPlantApiService apiService;

    private RetrofitClient() {}

    public static Retrofit getInstance() {
        if (instance == null) {
            synchronized (RetrofitClient.class) {
                if (instance == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BODY);

                    OkHttpClient client = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .writeTimeout(15, TimeUnit.SECONDS)
                            .addInterceptor(logging)
                            .build();

                    String baseUrl = BuildConfig.API_BASE_URL.endsWith("/") ? BuildConfig.API_BASE_URL : BuildConfig.API_BASE_URL + "/";

                    instance = new Retrofit.Builder()
                            .baseUrl(baseUrl)
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                }
            }
        }
        return instance;
    }

    public static MiPlantApiService getApiService() {
        if (apiService == null) {
            apiService = getInstance().create(MiPlantApiService.class);
        }
        return apiService;
    }
}
