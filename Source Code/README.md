# ChronoMemo 2.0 — Student Rhythm & Focus OS

**ChronoMemo** adalah aplikasi Android (Kotlin + Jetpack Compose) berbahasa Indonesia yang menyatukan seluruh siklus produktivitas harian pelajar & mahasiswa dalam **5 Tab terfokus**:

- **Hari Ini (`Beranda`)**: Dashboard tenang berisi *Telemetry Rhythm Hero Card* (**Rhythm Ring Gauge 0–100**, status ritme, *Focus Streak*, dan *empathic insight*), **Energy Check-In adaptif** (*Segar / Stabil / Lelah*), peringatan bentrok jadwal proaktif, *Agenda Berikutnya*, *Prioritas Tugas Terpadu*, serta **Grafik Tren Ritme 7 Hari** ringkas.
- **Kalender**: Tampilan Hari, Minggu, Bulan, dan Agenda dengan dukungan jadwal berulang, rapat daring/Maps, integrasi otomatis tugas & jadwal kelas, serta **Smart Schedule Conflict Detector** otomatis (*Error Prevention*).
- **Fokus (Hub Terpadu)**:
  - **Segmen Tugas**: Menyatukan **Tugas Pribadi** dan **Tugas Kelas** dalam satu layar dengan filter (`Semua`, `Aktif`, `Pribadi`, `Kelas`, `Selesai`) serta tombol 1-ketukan untuk fokus pada tugas tersebut.
  - **Segmen Pomodoro**: Timer Fokus/Istirahat yang terhubung langsung ke tugas aktif, **Mode Zen Penuh** (*full-screen breathing ring*), kontrol cepat Musik Fokus inline, dan **Analisis Ritme 7 Hari** lengkap dengan rincian 4 sub-skor ritme.
- **Kelas Kolaboratif**: Buat/gabung kelas lewat kode atau link undangan (`chronomemo://kelas/join?code=...`) dengan sinkronisasi *real-time* via Cloud Firestore.
- **Lainnya**: Akses bersih ke **Catatan Multimedia**, **Musik Lokal**, **Jam Tidur** (termasuk pencatatan kualitas langsung & rata-rata 7 hari), serta **Profil & Pengaturan**.
- **Taurus · Asisten AI Agenda (Dual-Mode + Selective Apply + Conflict Preview)**:
  - Bisa diakses 1-ketukan dari Top Bar mana saja.
  - **Dual-Mode**: Otomatis memakai **Firebase AI Logic (`gemini-3.8-flash` → `gemini-3.5-flash-lite`)** atau **Gemini API Key pribadi** (via `.env` / layar Profil), dengan *fallback* **Mode Offline Cerdas**.
  - **Selective Apply & Error Prevention**: Centang item secara selektif sebelum diterapkan, lengkap dengan lencana peringatan otomatis bila saran jadwal bentrok dengan agenda yang sudah ada.

## Konfigurasi Firebase Aktif (Siap Pakai AI Studio)
- **Firebase Project ID**: `gen-lang-client-0287379204` (`project_number: 845879082827`)
- **Android Package Name (`applicationId`)**: `com.chronomemo.app`
- **Firestore Database ID**: `ai-studio-android-remixcod-5a35609c-2f3f-4354-9bf3-5aeb4f9a6357`
- **Model Taurus AI** *(diatur di `app/src/main/res/values/strings.xml`)*: `gemini-3.8-flash` → `gemini-3.5-flash-lite`
- Lihat [FIREBASE_SETUP_GUIDE.md](FIREBASE_SETUP_GUIDE.md) untuk detail pengelolaan Firebase Console, penambahan SHA-1 Android Studio lokal, maupun opsional Gemini API Key pribadi.
