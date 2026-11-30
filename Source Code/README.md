# ChronoMemo 2.0 — Student Rhythm & Focus OS

**ChronoMemo** adalah aplikasi Android (Kotlin + Jetpack Compose) berbahasa Indonesia yang menyatukan seluruh siklus produktivitas harian pelajar & mahasiswa dalam **5 Tab terfokus**:

- **Hari Ini (`Beranda`)**: Dashboard tenang berisi *Daily Rhythm Hero Card* (ringkasan agenda, tugas aktif pribadi+kelas, progres fokus vs target harian dinamis), *Agenda Berikutnya*, *Prioritas Tugas Terpadu* (bisa langsung mulai Pomodoro), serta ringkasan *Ritme Tidur & Catatan*.
- **Kalender**: Tampilan Hari, Minggu, Bulan, dan Agenda dengan dukungan jadwal berulang, rapat daring/Maps, dan integrasi otomatis tugas & jadwal kelas.
- **Fokus (Hub Terpadu)**:
  - **Segmen Tugas**: Menyatukan **Tugas Pribadi** dan **Tugas Kelas** dalam satu layar dengan filter (`Semua`, `Aktif`, `Pribadi`, `Kelas`, `Selesai`) serta tombol 1-ketukan untuk fokus pada tugas tersebut.
  - **Segmen Pomodoro**: Timer Fokus/Istirahat yang terhubung langsung ke tugas aktif, target belajar harian yang dapat dikonfigurasi, dan **kontrol cepat Musik Fokus inline**.
- **Kelas Kolaboratif**: Buat/gabung kelas lewat kode atau link undangan (`chronomemo://kelas/join?code=...`) dengan sinkronisasi *real-time* via Cloud Firestore.
- **Lainnya**: Akses bersih ke **Catatan Multimedia**, **Musik Lokal**, **Jam Tidur** (termasuk tombol langsung *Catat Kualitas Tidur* + rata-rata 7 hari), serta **Profil & Pengaturan**.
- **Taurus · Asisten AI Agenda (Dual-Mode + Selective Apply)**:
  - Bisa diakses 1-ketukan dari Top Bar mana saja.
  - **Dual-Mode**: Prioritas **Gemini API Key pribadi** (via `.env` atau pengaturan di layar Profil) → otomatis *fallback* ke **Firebase AI Logic** → *fallback* **Mode Offline Cerdas**.
  - **Selective Apply**: Centang/hapus centang saran agenda dan tugas secara selektif sebelum menerapkan ke jadwal.

## Konfigurasi Firebase Baru & AI Studio

- **Android Package Name (`applicationId`)**: `com.chronomemo.app` *(baru & bersih agar bebas bentrok OAuth)*
- **Firestore Database ID**: `(default)`
- **Model Default Taurus AI**: `gemini-2.5-flash` → `gemini-2.0-flash`
- Lihat [FIREBASE_SETUP_GUIDE.md](FIREBASE_SETUP_GUIDE.md) untuk langkah lengkap setup Firebase Console baru, anti-konflik OAuth Google Sign-In, pemasangan `google-services.json` & `GEMINI_API_KEY`, serta pembuatan ZIP siap uji di Google AI Studio.
