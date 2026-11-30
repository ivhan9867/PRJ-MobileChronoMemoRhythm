# Panduan Setup Firebase Console Baru & API Key — ChronoMemo 2.0

Panduan lengkap memindahkan **ChronoMemo** ke proyek **Firebase Console** baru milik Anda dengan package name baru **`com.chronomemo.app`** agar **100% bebas konflik OAuth**, mendukung **Cloud Firestore `(default)`**, **Google Sign-In**, serta **Taurus AI Dual-Mode (Gemini API Key pribadi + Firebase AI Logic)**.

---

## Ringkasan Konfigurasi Proyek Baru
- **Android Package Name (`applicationId`)**: `com.chronomemo.app`
- **Firestore Database ID**: `(default)` *(diatur di `app/src/main/res/values/firebase_applet_config.xml` & `firebase.json`)*
- **Rantai Model Taurus AI**: `gemini-2.5-flash` (Utama) → `gemini-2.0-flash` (Cadangan) → Local Offline Engine
- **Mode AI**:
  1. Jika **`GEMINI_API_KEY`** diisi (di `Source Code/.env` **atau** di menu **Profil & Pengaturan → Taurus AI**) → memanggil langsung Gemini Developer API memakai API Key milik Anda.
  2. Jika kosong → otomatis memakai **Firebase AI Logic**.
  3. Jika tidak ada koneksi / keduanya gagal → otomatis memakai **Mode Offline Cerdas**.

---

## Langkah 1 — Buat Proyek Firebase Baru
1. Buka [Firebase Console](https://console.firebase.google.com/).
2. Klik **Create a project** → beri nama misalnya **`ChronoMemo-Fresh`**.
3. Google Analytics opsional (boleh dinonaktifkan) → klik **Create project**.

---

## Langkah 2 — Daftarkan Aplikasi Android (`com.chronomemo.app`) & SHA-1 (Anti-Nabrak OAuth)
Karena `applicationId` sudah diganti menjadi **`com.chronomemo.app`**, OAuth client Android Anda tidak akan pernah bentrok dengan proyek AI Studio lama (`com.aistudio.chronomemo.kzmpv`).

1. Di Dashboard proyek baru, klik ikon **Android** (**Add app**).
2. Isi **Android package name**: `com.chronomemo.app`
3. Isi **App nickname**: `ChronoMemo Android`
4. Isi **Debug signing certificate SHA-1** *(WAJIB agar Google Sign-In tidak error `DEVELOPER_ERROR`)*:
   - **Untuk build lokal Android Studio (Windows PowerShell)**:
     ```powershell
     keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
     ```
   - **Untuk pengujian di Google AI Studio** *(opsional, tambahkan di Project Settings → Add fingerprint)*:
     Jika Anda menguji APK debug hasil build Google AI Studio, tambahkan juga SHA-1 debug keystore AI Studio (`F5:71:7C:2F:7F:FD:2D:18:8F:0D:A5:60:7C:FF:FD:61:1C:7F:91:81:D`) di **Project Settings → Your apps → Add fingerprint**.
5. Klik **Register app** (unduh `google-services.json` **setelah Langkah 3**).

---

## Langkah 3 — Aktifkan Google Sign-In & Unduh `google-services.json`
1. Buka **Build → Authentication** → klik **Get started**.
2. Buka tab **Sign-in method** → klik **Google** → aktifkan **Enable**.
3. Pilih **Project support email** → klik **Save**.
4. Kembali ke **Project Settings (⚙️) → General → Your apps → ChronoMemo Android**.
5. Klik **Download `google-services.json`**, lalu letakkan tepat di:
   ```text
   Source Code/app/google-services.json
   ```
   > **Verifikasi cepat isi `google-services.json`**:
   > - Pastikan `"package_name"` bernilai `"com.chronomemo.app"`.
   > - Pastikan di `"oauth_client"` terdapat entri `"client_type": 1` (Android + SHA-1) **dan** `"client_type": 3` (Web Client ID → otomatis menjadi `R.string.default_web_client_id`).

---

## Langkah 4 — Buat Cloud Firestore Database `(default)` & Publish Rules
1. Buka **Build → Firestore Database** → klik **Create database**.
2. **Database ID**: biarkan **`(default)`**.
3. **Location**: pilih **`asia-southeast2` (Jakarta)** *(atau `asia-southeast1` Singapura)*.
4. **Security rules**: pilih **Start in production mode** → klik **Create**.
5. Buka tab **Rules**, ganti seluruh isinya dengan isi file `Source Code/firestore.rules`, lalu klik **Publish**.
6. **Struktur Koleksi Cloud Sync**:
   - `/users/{userId}` — Profil pengguna
   - `/users/{userId}/events/{eventId}` — Agenda kalender pribadi
   - `/users/{userId}/tasks/{taskId}` — Tugas pribadi
   - `/users/{userId}/notes/{noteId}` — Catatan pribadi *(baru di v2.0)*
   - `/users/{userId}/rhythm/summary` — Jadwal & log tidur/belajar *(baru di v2.0)*
   - `/users/{userId}/agent_messages/{messageId}` — Riwayat percakapan Taurus AI
   - `/class_invites/{inviteCode}` & `/classes/{classId}` (+ subkoleksi `assignments`, `schedules`, `notes`) — Kelas kolaboratif

---

## Langkah 5 — Pasang Gemini API Key Pribadi (dan/atau Aktifkan Firebase AI Logic)

### Cara A — Memakai Gemini API Key Sendiri (Direkomendasikan untuk Kontrol Penuh)
1. Buat API Key di [Google AI Studio — API Keys](https://aistudio.google.com/apikey).
2. Pilih salah satu cara:
   - **Saat Build Lokal**: Salin `Source Code/.env.example` menjadi `Source Code/.env`, lalu isi:
     ```dotenv
     GEMINI_API_KEY=AIzaSy...milik_anda
     ```
   - **Langsung di Aplikasi (Saat Pengujian di HP / AI Studio)**: Buka menu **Lainnya → Profil & Pengaturan → Taurus AI · Dual-Mode**, tempel API Key Anda, lalu klik **Simpan API Key**.

### Cara B — Memakai Firebase AI Logic (Cadangan Otomatis)
1. Di Firebase Console baru, buka **Build → AI Logic** → **Get started** → pilih **Gemini Developer API** → aktifkan.
2. Untuk pengujian Debug awal, biarkan enforcement App Check pada status **Unenforced** terlebih dahulu.

---

## Langkah 6 — Export ZIP Siap Uji Google AI Studio
Jalankan script berikut dari PowerShell di root workspace:
```powershell
powershell -ExecutionPolicy Bypass -File "scripts\export_aistudio_zip.ps1"
```
Script ini akan menghasilkan `ChronoMemo_AIStudio_Ready_v2.zip` bersih dari folder `Source Code/` (tanpa `.gradle/`, `build/`, `.aistudio/`, `local.properties`, maupun `.env` rahasia) dengan `signingConfigs` AI Studio tetap utuh.
