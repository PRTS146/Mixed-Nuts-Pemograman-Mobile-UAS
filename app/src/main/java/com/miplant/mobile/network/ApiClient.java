package com.miplant.mobile.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.miplant.mobile.BuildConfig;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import org.json.JSONObject;

public final class ApiClient {

    public static class ApiException extends IOException {
        private final int statusCode;
        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
        public ApiException(int statusCode, String message, Throwable cause) {
            super(message, cause);
            this.statusCode = statusCode;
        }
        public int getStatusCode() { return statusCode; }
        public boolean isUnauthorized() { return statusCode == 401; }
        public boolean isServerError() { return statusCode >= 500; }
    }

    public static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String BASE_URL = BuildConfig.API_BASE_URL;
    private static volatile String authToken = null;

    private static final OkHttpClient client = createHttpClient();
    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ApiClient() {}

    private static OkHttpClient createHttpClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(msg -> Log.d("MiPlantHttp", msg));
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
        logging.redactHeader("Authorization");
        logging.redactHeader("x-api-key");

        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();
    }

    public static void setAuthToken(String token) { authToken = token; }
    public static String getAuthToken() { return authToken; }
    public static String getBaseUrl() { return BASE_URL; }
    public static void runAsync(Runnable task) { executor.execute(task); }
    public static void postMain(Runnable task) { mainHandler.post(task); }

    public static String requestSync(String method, String endpoint, JSONObject body, Map<String, String> extraHeaders) throws IOException {
        String normalizedPath = endpoint.startsWith("/") ? endpoint : "/" + endpoint;
        String url = endpoint.startsWith("http") ? endpoint : BASE_URL + normalizedPath;

        Request.Builder rb = new Request.Builder()
                .url(url)
                .header("Content-Type", "application/json");

        if (extraHeaders != null) {
            for (Map.Entry<String, String> e : extraHeaders.entrySet()) {
                rb.header(e.getKey(), e.getValue());
            }
        }
        if (authToken != null && !authToken.isEmpty()
                && (extraHeaders == null || !extraHeaders.containsKey("Authorization"))) {
            rb.header("Authorization", "Bearer " + authToken);
        }

        RequestBody reqBody = body != null ? RequestBody.create(body.toString(), JSON) : null;
        if ("POST".equalsIgnoreCase(method)) {
            rb.post(reqBody != null ? reqBody : RequestBody.create("{}", JSON));
        } else if ("PUT".equalsIgnoreCase(method)) {
            rb.put(reqBody != null ? reqBody : RequestBody.create("{}", JSON));
        } else if ("DELETE".equalsIgnoreCase(method)) {
            if (reqBody != null) rb.delete(reqBody);
            else rb.delete();
        } else {
            rb.get();
        }

        try (Response resp = client.newCall(rb.build()).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                int code = resp.code();
                String detail = (code >= 500)
                        ? "Server error, please try again later"
                        : "Request failed";
                try {
                    JSONObject errObj = new JSONObject(raw);
                    if (errObj.has("message") && !errObj.isNull("message")) {
                        detail = errObj.getString("message");
                    } else if (errObj.has("error") && !errObj.isNull("error")) {
                        detail = errObj.getString("error");
                    }
                } catch (Exception ignored) { }
                String msg = "HTTP " + code + ": " + detail;
                Log.e("ApiClient", method + " " + url + " -> " + msg);
                throw new ApiException(code, msg);
            }
            return raw;
        } catch (SocketTimeoutException e) {
            Log.e("ApiClient", "Timeout on " + method + " " + url, e);
            throw new ApiException(408, "Connection timed out. Please check your connection.", e);
        }
    }

    public static String getUrlSync(String fullUrl, int timeoutSec) throws IOException {
        OkHttpClient shortClient = client.newBuilder()
                .connectTimeout(timeoutSec, TimeUnit.SECONDS)
                .readTimeout(timeoutSec, TimeUnit.SECONDS)
                .build();
        Request req = new Request.Builder().url(fullUrl).get().build();
        try (Response resp = shortClient.newCall(req).execute()) {
            if (!resp.isSuccessful()) throw new ApiException(resp.code(), "HTTP " + resp.code());
            return resp.body() != null ? resp.body().string() : "";
        } catch (SocketTimeoutException e) {
            Log.e("ApiClient", "Timeout on GET " + fullUrl, e);
            throw new ApiException(408, "Connection timed out. Please check your connection.", e);
        }
    }
}