# Dokumentasi Implementasi & Panduan Menjalankan AmoCycle

## 1. Arsitektur Terintegrasi

- **Android (`com.example.amocycle`, Kotlin + XML)** <-> **REST API Laravel 12 (`/api/*`, Sanctum Bearer Token)** <-> **MySQL (`amocycle_db`)**
- **Web Admin (`Laravel Blade`, `/login`, `/admin/*`)** <-> **MySQL (`amocycle_db`)**
- **Simulator Sensor (`php artisan simulate:sensors`, jadwal tiap 5 detik)** <-> **Service `Amonia::nh3()`** <-> **MySQL (`amocycle_db`)**

Android tidak mengakses MySQL secara langsung dan tidak menghitung status secara hardcode. Seluruh nilai TAN, pH, suhu, NH₃, status kolam (`normal`/`warning`/`danger`), ambang batas (`batas_nilai`), peringatan (`peringatan`), dan riwayat penanganan (`riwayat_penanganan`) bersumber dari database MySQL yang sama dengan Web Admin.

---

## 2. Ringkasan Perubahan Backend (`backend/`)

1. **Migrasi `phone` pada tabel `users`:**
   - `database/migrations/2026_12_16_000001_add_phone_to_users_table.php`
   - `app/Models/User.php` (penambahan `phone` ke `$fillable`)
   - `app/Http/Controllers/Api/AutentikasiController.php` (mendukung `phone` pada `POST /api/register`, `POST /api/login`, `PUT /api/profile`, dan `GET /api/me`)
2. **Ringkasan `latest_reading` & Ambang Batas pada `GET /api/ponds`:**
   - `app/Models/Kolam.php` (relasi `latestReading()`)
   - `app/Http/Controllers/Api/KolamController.php` (`index()` menyertakan `latest_reading`, `nh3_warning_at`, `nh3_danger_at`)
3. **Null-Safety Simulator Web Admin & Fallback Threshold:**
   - `app/Http/Controllers/Admin/SimulatorController.php` (`ensureSimulator()` dengan `firstOrCreate([])`)
   - `resources/views/admin/simulator.blade.php` (fallback threshold JS disesuaikan menjadi `0.02 / 0.05` untuk NH₃ dan `1.0 / 3.0` untuk TAN)
4. **Seeder & Skrip Helper:**
   - `database/seeders/DatabaseSeeder.php` (idempoten dengan `firstOrCreate`)
   - `start-dev.bat` (menjalankan `php artisan serve --host=0.0.0.0 --port=8000` dan `php artisan schedule:work` secara bersamaan)
5. **Pengujian Tambahan:**
   - `tests/Feature/SimulatorAndPhoneTest.php`

---

## 3. Ringkasan Implementasi Android (`app/`)

- **Konfigurasi & Build:**
  - `gradle/libs.versions.toml` & `app/build.gradle.kts` (`viewBinding`, `buildConfig`, `BuildConfig.BASE_URL = "http://10.0.2.2/AmoCycle/backend/public/api/"` untuk Emulator dan `BuildConfig.LAN_BASE_URL = "http://172.16.60.65/AmoCycle/backend/public/api/"` untuk HP fisik pada Wi-Fi yang sama, Retrofit, OkHttp, Gson, Coroutines, Lifecycle, RecyclerView, SwipeRefreshLayout, ViewPager2, Security Crypto, MockWebServer)
  - `app/src/main/AndroidManifest.xml`, `res/xml/network_security_config.xml`, `src/debug/res/xml/network_security_config.xml`
- **Data & Network (`com.example.amocycle.data`):**
  - `local/TokenManager.kt`, `remote/ApiService.kt`, `remote/AuthInterceptor.kt`, `remote/ApiClient.kt`, `model/ApiModels.kt`, `repository/AmoCycleRepository.kt`
- **UI & Navigasi (`com.example.amocycle.ui`):**
  - `auth/SplashActivity.kt`, `auth/OnboardingActivity.kt`, `auth/LoginActivity.kt` (termasuk dialog *Pengaturan Server API* untuk emulator vs HP fisik), `auth/RegisterActivity.kt`
  - `MainActivity.kt` (navigasi bawah 3 tab: `ManagePondsFragment`, `DashboardFragment`, `ProfileFragment`)
  - `dashboard/DashboardFragment.kt` (sapaan, badge notifikasi, filter `Semua`/`Aman`/`Waspada`/`Bahaya`, polling 5 detik, swipe-refresh, loading/empty/error state)
  - `pond/ManagePondsFragment.kt`, `pond/PondFormActivity.kt` (Tambah & Edit kolam), `pond/PondDetailActivity.kt` (Informasi kolam, padat tebar, TAN/pH/suhu, NH₃ + progress bar batas bahaya, kartu *Kejadian belum ditangani*, dialog konfirmasi + overlay *Kolam sudah ditangani*, grafik tren 50 data `Nh3TrendChartView`, edit & hapus kolam)
  - `alert/AlertsActivity.kt` (daftar peringatan & konfirmasi penanganan)
  - `history/TreatmentHistoryActivity.kt` (daftar riwayat & ubah status pengolahan `menunggu`/`diproses`/`selesai`)
  - `profile/ProfileFragment.kt`, `profile/EditProfileActivity.kt`, `profile/FaqActivity.kt`

---

## 4. Cara Menjalankan Sistem

1. **Pastikan MySQL Laragon aktif** (`127.0.0.1:3306`, database `amocycle_db`).
2. **Jalankan Simulator Scheduler:**
   - Jalankan file `backend/start-dev.bat` (klik dua kali), **atau** jalankan di terminal folder `backend/`:
     ```powershell
     php artisan schedule:work
     ```
3. **Akses Web Admin:**
   - Buka `http://localhost/AmoCycle/backend/public/login`.
   - Buka menu **Simulator Sensor** untuk mengubah slider atau menekan preset (`Set Normal`, `Set Waspada`, `Set Bahaya`).
4. **Jalankan Aplikasi Android:**
   - Buka project `c:\laragon\www\AmoCycle` di Android Studio dan Run ke HP Android atau Emulator.
   - **Jika HP & laptop di Wi-Fi yang sama:** aplikasi otomatis memakai Apache Laragon (`http://<IP-WI-FI-LAPTOP>/AmoCycle/backend/public/api/`). Jika IP berubah, ketuk **Pengaturan Server API** / **Ubah Server**.
   - **Jika HP di jaringan Wi-Fi berbeda atau pakai data seluler:** jalankan `backend/start-public-tunnel.bat`, salin URL `https://xxxx.trycloudflare.com` yang muncul, lalu tempelkan ke menu **Pengaturan Server API** (di halaman Login/Register) atau tombol **Ubah Server** (di Dashboard/Kelola Kolam). Aplikasi akan otomatis menambahkan `/api/`.
