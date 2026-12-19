# MiPlant — Smart Plant Monitoring & Automated Watering (UAS)

Android Java mobile application (`com.miplant.mobile`) for **Pemograman Mobile UAS** (Kelompok Mixed Nuts), paired with a REST API (`https://api.praktikumlullabye.my.id/api`) and a Spring Boot Java backend (`server/`) connected to the `greenhouse` MySQL database on the VPS (`13.223.138.130`).

> **Important Notice (VPS Availability):** Both the live API (`https://api.praktikumlullabye.my.id/api`) and the `greenhouse` MySQL database are hosted on the VPS (`13.223.138.130`). **If the VPS is offline, turned off, or unreachable, the Android app will not be able to connect** (authentication, profile updates, and live plant/sensor data will fail), and running the local Spring Boot backend against the VPS database will also fail to connect.

## Project Structure

* `app/` — Android Studio Java project (`com.miplant.mobile`)
    * `ui/auth/` — Email/password login, sign-up, password reset, and Google Sign-In via Credential Manager (`LoginActivity`)
    * `ui/home/` — Dashboard, quick actions, and navigation entry points (`HomeFragment`)
    * `ui/profile/` — Profile, Edit Profile, Preference Filter UI, Manual Guide, Notifications Manager, and About App
    * `ui/legal/` — Terms & Conditions and Privacy Policy viewer (`TosPolicyActivity`, `LegalContent`)
    * `ui/view/` — Custom views including `PrismBannerView`
    * `service/` — Authentication and session orchestration (`AuthService`)
    * `network/` & `util/` — HTTP client layer (`ApiClient`, `RestApi`) and session/preference storage (`SessionManager`)
* `server/` — Spring Boot Java backend (kept out of Git pushes via `.gitignore`)

## Features

* Email/password authentication and Google Sign-In (AndroidX Credential Manager + Google ID token)
* Persistent login session management (`SessionManager`) with bearer token handling
* Full secondary & utility screens: Edit Profile, Preference Filter UI (Bottom Sheet vs. Inline Panel), Manual Guide, Notifications Manager, About App, Terms & Conditions, and Privacy Policy
* Connects to the `greenhouse` MySQL schema (`users`, `devices`, `plants`, `sensor_readings`, `schedules`, `watering_events`, `memos`)

## Prerequisites & Dependencies

### Android App (`app/`)
* **Android Studio** with Android SDK and Gradle Wrapper (`gradlew` / `gradlew.bat`)
* **Dependencies** (automatically downloaded by Gradle Sync):
    * AndroidX AppCompat, Material, RecyclerView, ConstraintLayout
    * AndroidX Credential Manager & Google Identity (`googleid`) for Google Sign-In
* `local.properties` pointing to your local Android SDK path (excluded from Git)

### Backend (`server/`)
* **JDK 17+** (Android Studio's bundled JBR at `C:\Program Files\Android\Android Studio\jbr` works)
* **Apache Maven** (`mvn` — portable `apache-maven-3.9.9` or system install)
* **Dependencies** (defined in `server/pom.xml`, resolved automatically by Maven):
    * Spring Boot Web & JDBC (`JdbcTemplate`)
    * `mysql-connector-j`
* Active VPS with access to the MySQL `greenhouse` database (`13.223.138.130:3306`)

## Setup & Installation

### 1. Clone the Repository
```powershell
git clone [https://github.com/PRTS146/Mixed-Nuts-Pemograman-Mobile-UAS.git](https://github.com/PRTS146/Mixed-Nuts-Pemograman-Mobile-UAS.git)
cd Mixed-Nuts-Pemograman-Mobile-UAS# MiPlant — Smart Plant Monitoring & Automated Watering (UAS)

Android Java mobile application (`com.miplant.mobile`) for **Pemograman Mobile UAS** (Kelompok Mixed Nuts), paired with a REST API (`https://api.praktikumlullabye.my.id/api`) and a Spring Boot Java backend (`server/`) connected to the `greenhouse` MySQL database on the VPS (`13.223.138.130`).

> **Important Notice (VPS Availability):** Both the live API (`https://api.praktikumlullabye.my.id/api`) and the `greenhouse` MySQL database are hosted on the VPS (`13.223.138.130`). **If the VPS is offline, turned off, or unreachable, the Android app will not be able to connect** (authentication, profile updates, and live plant/sensor data will fail), and running the local Spring Boot backend against the VPS database will also fail to connect.

## Project Structure

* `app/` — Android Studio Java project (`com.miplant.mobile`)
  * `ui/auth/` — Email/password login, sign-up, password reset, and Google Sign-In via Credential Manager (`LoginActivity`)
  * `ui/home/` — Dashboard, quick actions, and navigation entry points (`HomeFragment`)
  * `ui/profile/` — Profile, Edit Profile, Preference Filter UI, Manual Guide, Notifications Manager, and About App
  * `ui/legal/` — Terms & Conditions and Privacy Policy viewer (`TosPolicyActivity`, `LegalContent`)
  * `ui/view/` — Custom views including `PrismBannerView`
  * `service/` — Authentication and session orchestration (`AuthService`)
  * `network/` & `util/` — HTTP client layer (`ApiClient`, `RestApi`) and session/preference storage (`SessionManager`)
* `server/` — Spring Boot Java backend (kept out of Git pushes via `.gitignore`)

## Features

* Email/password authentication and Google Sign-In (AndroidX Credential Manager + Google ID token)
* Persistent login session management (`SessionManager`) with bearer token handling
* Full secondary & utility screens: Edit Profile, Preference Filter UI (Bottom Sheet vs. Inline Panel), Manual Guide, Notifications Manager, About App, Terms & Conditions, and Privacy Policy
* Connects to the `greenhouse` MySQL schema (`users`, `devices`, `plants`, `sensor_readings`, `schedules`, `watering_events`, `memos`)

## Prerequisites & Dependencies

### Android App (`app/`)
* **Android Studio** with Android SDK and Gradle Wrapper (`gradlew` / `gradlew.bat`)
* **Dependencies** (automatically downloaded by Gradle Sync):
  * AndroidX AppCompat, Material, RecyclerView, ConstraintLayout
  * AndroidX Credential Manager & Google Identity (`googleid`) for Google Sign-In
* `local.properties` pointing to your local Android SDK path (excluded from Git)

### Backend (`server/`)
* **JDK 17+** (Android Studio's bundled JBR at `C:\Program Files\Android\Android Studio\jbr` works)
* **Apache Maven** (`mvn` — portable `apache-maven-3.9.9` or system install)
* **Dependencies** (defined in `server/pom.xml`, resolved automatically by Maven):
  * Spring Boot Web & JDBC (`JdbcTemplate`)
  * `mysql-connector-j`
* Active VPS with access to the MySQL `greenhouse` database (`13.223.138.130:3306`)

## Setup & Installation

### 1. Clone the Repository
```powershell
git clone [https://github.com/PRTS146/Mixed-Nuts-Pemograman-Mobile-UAS.git](https://github.com/PRTS146/Mixed-Nuts-Pemograman-Mobile-UAS.git)
cd Mixed-Nuts-Pemograman-Mobile-UAS