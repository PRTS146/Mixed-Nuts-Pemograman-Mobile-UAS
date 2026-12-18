# MiPlant Java Backend (Spring Boot 3)

Pure Java 17 REST API port of the MiPlant Smart Greenhouse backend.

## Structure
- `config/CorsConfig.java` - Global CORS configuration
- `config/GlobalExceptionHandler.java` - JSON 404/500 error responses
- `security/JwtUtil.java` & `security/JwtAuthFilter.java` - Bearer JWT verification
- `controller/HealthController.java` - `/` and `/health`
- `controller/AuthController.java` - `/api/auth/*` and `/api/me`
- `controller/IotController.java` - `/api/iot/*` (telemetry, watering, Wi-Fi discovery & pairing)
- `controller/LogController.java` - `/api/logs/*`, `/api/devices`, `/api/memos`
- `controller/ChartTableController.java` - `/api/chart/*`, `/api/table/*`
- `controller/NotificationController.java` - `/api/notifications`, `/api/activity`, `/api/activity-logs`
- `controller/WeatherController.java` - `/api/weather/*`

## Run Locally
1. Export environment variables matching `.env.example`.
2. Ensure MySQL database `greenhouse` is running.
3. Run:
   mvn spring-boot:run
