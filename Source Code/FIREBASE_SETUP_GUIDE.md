# Panduan Firebase & API Key — ChronoMemo 2.0

Proyek **ChronoMemo 2.0** kini sudah terhubung bersih ke proyek Firebase fresh khusus package name baru **`com.chronomemo.app`** (bebas konflik OAuth dengan proyek lama).

---

## Ringkasan Konfigurasi Aktif (Siap Pakai AI Studio)
- **Firebase Project ID**: `gen-lang-client-0287379204` (`project_number: 845879082827`)
- **Android Package Name (`applicationId`)**: `com.chronomemo.app`
- **Firestore Database ID**: `ai-studio-android-remixcod-5a35609c-2f3f-4354-9bf3-5aeb4f9a6357` *(diatur di `app/src/main/res/values/firebase_applet_config.xml` & `firebase.json`)*
- **Rantai Model Taurus AI** *(diatur di `app/src/main/res/values/strings.xml`)*: `gemini-3.8-flash` (Utama) → `gemini-3.5-flash-lite` (Cadangan) → Local Offline Engine
- **SHA-1 Terdaftar (Keystore Debug AI Studio)**: `7D:CA:A8:7F:DE:2F:0F:CC:A6:74:39:75:26:26:6E:CE:4F:6A:D1:11`

---

## 1. Menjalankan & Menguji via Google AI Studio (Langsung Jalan)
1. Impor `ChronoMemo_AIStudio_Ready_v2.zip` (hasil script `scripts/export_aistudio_zip.ps1`) ke Google AI Studio.
2. Seluruh konfigurasi (`app/google-services.json`, `firebase.json`, `firebase_applet_config.xml`, `strings.xml`, dan `signingConfigs`) sudah siap pakai.
3. Build APK dari AI Studio langsung mendukung **Google Sign-In**, **Cloud Firestore** (termasuk Kelas Kolaboratif, Catatan Pribadi, & Ritme), serta **Taurus AI (Firebase AI Logic)**.

---

## 2. Jika Build APK Lokal dari Android Studio (Menambahkan SHA-1 Laptop)
Agar **Google Sign-In** juga berjalan saat Anda membangun APK debug di laptop lokal (bukan hanya dari AI Studio):
1. Ambil SHA-1 keystore debug lokal Anda di PowerShell:
   ```powershell
   keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
   ```
2. Buka [Firebase Console](https://console.firebase.google.com/) dengan akun Google Anda → pilih proyek **`gen-lang-client-0287379204`**.
3. Masuk ke **Project Settings (⚙️) → Your apps → `com.chronomemo.app` → Add fingerprint**, lalu tempel SHA-1 laptop Anda.
4. Unduh ulang `google-services.json` bila diperlukan dan timpa `Source Code/app/google-services.json`.

---

## 3. Opsional — Memakai Gemini API Key Pribadi (Dual-Mode Taurus AI)
Taurus AI tetap mendukung **Dual-Mode**:
- **Default (tanpa API Key)**: Otomatis memakai **Firebase AI Logic** (`gemini-3.8-flash` → `gemini-3.5-flash-lite`).
- **Pakai API Key Sendiri**:
  - **Langsung di Aplikasi**: Buka **Lainnya → Profil & Pengaturan → Taurus AI · Dual-Mode**, tempel Gemini API Key Anda, lalu klik **Simpan API Key**.
  - **Atau via `.env` saat build**: Salin `Source Code/.env.example` menjadi `Source Code/.env` dan ganti `YOUR_GEMINI_API_KEY` dengan kunci Anda *(file `.env` otomatis diabaikan Git & script ZIP)*.

---

## 4. Struktur Koleksi Cloud Firestore (`firestore.rules`)
- `/users/{userId}` — Profil pengguna
- `/users/{userId}/events/{eventId}` — Agenda kalender pribadi
- `/users/{userId}/tasks/{taskId}` — Tugas pribadi
- `/users/{userId}/notes/{noteId}` — Catatan pribadi
- `/users/{userId}/rhythm/summary` — Pengaturan & log tidur/belajar
- `/users/{userId}/agent_messages/{messageId}` — Riwayat chat & saran Taurus AI
- `/class_invites/{inviteCode}` & `/classes/{classId}` (+ `assignments`, `schedules`, `notes`) — Kelas kolaboratif multi-pengguna

---

## 5. Export ZIP Bersih Siap AI Studio
```powershell
powershell -ExecutionPolicy Bypass -File "scripts\export_aistudio_zip.ps1"
```
Menghasilkan `ChronoMemo_AIStudio_Ready_v2.zip` bersih dari `Source Code/` tanpa `.gradle/`, `build/`, `.aistudio/`, `local.properties`, maupun `.env`.
