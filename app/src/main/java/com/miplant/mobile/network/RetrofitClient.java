package com.miplant.mobile.network;

import android.util.Log;
import com.miplant.mobile.BuildConfig;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitClient {
    private static final String TAG = "MiPlantHttp";
    private static volatile Retrofit instance;
    private static volatile MiPlantApiService apiService;

    private RetrofitClient() {}

    public static Retrofit getInstance() {
        if (instance == null) {
            synchronized (RetrofitClient.class) {
                if (instance == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor(msg -> Log.d(TAG, msg));
                    logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
                    logging.redactHeader("Authorization");
                    logging.redactHeader("x-api-key");

                    OkHttpClient client = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .writeTimeout(15, TimeUnit.SECONDS)
                            .addInterceptor(logging)
                            .build();

                    String baseUrl = BuildConfig.API_BASE_URL.endsWith("/")
                            ? BuildConfig.API_BASE_URL
                            : BuildConfig.API_BASE_URL + "/";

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