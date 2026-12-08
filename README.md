<div align="center">

<!-- Animated Gradient Wave Header -->
<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:4F46E5,50:7C3AED,100:0D9488&height=210&section=header&text=capydence.&fontSize=64&fontColor=ffffff&fontAlignY=38&desc=Student%20Rhythm%2C%20Focus%20%26%20Wellness%20OS%20with%20Capi%20AI&descAlignY=60&descSize=18&animation=fadeIn" alt="Capydence Header Banner" />

<!-- Animated Typing Tagline -->
<a href="https://github.com/ivhan9867/PRJ-MobileChronoMemoRhythm">
  <img src="https://readme-typing-svg.demolab.com?font=Poppins&weight=700&size=22&duration=2600&pause=900&color=4F46E5&center=true&vCenter=true&multiline=false&width=760&height=45&lines=Calm+Productivity+%26+Daily+Rhythm+for+Students+%E2%9C%A8;Multimodal+Capi+AI+Schedule+Planner+%F0%9F%93%B8;Live+5-Time+GPS+Prayer+Sky+%26+Zen+Focus+Sanctuary+%F0%9F%8C%99;Built+with+Kotlin+%2B+Jetpack+Compose+%2B+Firebase+%F0%9F%9A%80" alt="Capydence Typing Tagline" />
</a>

<br />

<!-- Tech Stack Badges -->
<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Firebase-Auth_%7C_Firestore_%7C_AI-FFCA28?style=for-the-badge&logo=firebase&logoColor=141724" alt="Firebase" />
  <img src="https://img.shields.io/badge/Gemini_AI-Multimodal_Vision-8E75B2?style=for-the-badge&logo=googlegemini&logoColor=white" alt="Gemini AI" />
  <img src="https://img.shields.io/badge/Android-API_24%2B-3DDC84?style=for-the-badge&logo=android&logoColor=141724" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Bilingual-ID_%7C_EN-0D9488?style=for-the-badge" alt="ID | EN" />
</p>

</div>

---

## ✨ Tentang **Capydence**

**Capydence** *(evolusi dari ChronoMemo Rhythm)* adalah aplikasi produktivitas dan keseimbangan ritme harian pelajar & mahasiswa berbasis **Android Kotlin + Jetpack Compose**. Ditemani maskot chibi **Capi si Capybara**, Capydence menyatukan jadwal kuliah, tugas, sesi belajar Pomodoro/Zen, hidrasi, jam tidur, waktu sholat GPS, circle kelas kolaboratif, hingga **Asisten Capi AI multimodal** dalam antarmuka 60fps yang tenang dan responsif.

---

## 🚀 Fitur Unggulan

| Modul | Sorotan Fitur |
| :--- | :--- |
| 🏠 **Beranda · Rhythm OS** | *Telemetry Rhythm Ring (0–100)*, *Auto-Slide Hero Carousel*, *Energy Check-In* adaptif (*Segar / Stabil / Lelah*), peringatan jadwal bentrok proaktif, & grafik tren ritme 7 hari. |
| 🤖 **Capi AI · Multimodal & History** | Asisten jadwal berbasis **Firebase AI Logic / Gemini API** dengan dukungan **upload foto jadwal/tugas** (terjaga ketat khusus konteks penjadwalan & belajar), **Selective Apply + Conflict Preview**, dan **Riwayat Chat Multi-Sesi**. |
| 📅 **Kalender Pintar** | Mode *Hari, Minggu, Bulan, Agenda*, jadwal berulang, rapat daring/Maps, serta deteksi bentrok otomatis (*Smart Conflict Detector*). |
| ⏱️ **Fokus & Ruang Zen** | Gabungan *Tugas Pribadi & Kelas*, *Pomodoro & Free Timer*, serta **Zen Focus Overlay** layar penuh dengan cincin progres konsentris & animasi Capi belajar. |
| 🕌 **Ibadah · Langit 5 Waktu Live** | Kalkulasi Kemenag RI otomatis sesuai GPS, transisi langit kontinu **Subuh → Dzuhur → Ashar → Maghrib → Isya** lengkap dengan busur matahari/bulan, notifikasi **getar sekali**, & **Layar Pengingat Sholat Slide-to-Dismiss**. |
| 💧 **Hidrasi & 🌙 Jam Tidur** | Pelacak air harian interaktif bersama reaksi Capi, modal catat air manual modern, tren 7 hari, serta *Ultra-Dim Live Sleep Tracker*. |
| 🎓 **Circle Kelas Kolaboratif** | Sinkronisasi *real-time* via Cloud Firestore untuk jadwal, papan info, & tugas kelas lewat kode/link undangan (dengan akses terkunci rapi pada Mode Tamu). |
| 🐾 **Pengalaman Interaktif Capi** | Floating Capi Speed-Dial tanpa kotak kaku, tutorial spotlight terkalibrasi otomatis, maskot chibi interaktif (menutup mata saat input kata sandi!), serta dukungan penuh **Dark Mode Velvet** & **Bilingual (ID / EN)**. |

---

## 🧭 Alur Pengguna & Arsitektur

```mermaid
flowchart LR
    A["✨ Animated Splash"] --> B["🌊 3 Intro Slides"]
    B --> C["🔐 Login / Sign Up\n(Email · Google · Guest)"]
    C --> D["👆 Fingerprint Portal"]
    D --> E["🎉 Welcome Transition"]
    E --> F["🏠 Capydence Home OS"]

    F --> G["📅 Kalender"]
    F --> H["⏱️ Fokus & Zen"]
    F --> I["🎓 Circle Kelas"]
    F --> J["🤖 Capi AI\n(Vision + History)"]
    F --> K["🕌 Ibadah · 💧 Hidrasi · 🌙 Tidur"]
```

---

## 📂 Struktur Proyek

```text
AGY_PRJ_IMK/
├── Source Code/                     # Proyek Android Kotlin + Jetpack Compose
│   ├── app/src/main/java/com/example/
│   │   ├── ai/                      # AgendaAgentService (Multimodal Gemini + Guardrails)
│   │   ├── alarm/                   # ReminderManager (Alarm Agenda, Tidur, & Sholat Getar 1x)
│   │   ├── auth/                    # AuthManager (Email/Password + Google Credential Manager)
│   │   ├── data/                    # CMRRepository & Cloud Firestore Repositories
│   │   ├── model/                   # CMRState, AgentChatSession, & Domain Models
│   │   ├── ui/components/           # CapybaraMascot, ZenFocus, PrayerAlert, Coach, DesignSystem
│   │   ├── ui/screens/              # Home, Calendar, Focus, Classes, Agent, Prayer, Hydration, Login
│   │   ├── util/                    # PrayerTimesCalculator, RhythmEngine, LocationHelper
│   │   └── viewmodel/               # CMRViewModel (Single Source of Truth StateFlow)
│   ├── build.gradle.kts
│   └── metadata.json                # Konfigurasi Google AI Studio
├── scripts/
│   └── export_aistudio_zip.ps1      # Script otomatis kemas ZIP siap pakai AI Studio
└── ChronoMemo_AIStudio_Ready_v2.zip # Paket ZIP terbaru siap upload ke Google AI Studio
```

---

## ⚡ Cara Menjalankan

### 1. Google AI Studio (Cepat & Langsung Preview)
1. Buka **Google AI Studio** dan unggah paket terbaru `ChronoMemo_AIStudio_Ready_v2.zip`.
2. Untuk mengemas ulang ZIP setelah perubahan kode di Windows PowerShell:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\export_aistudio_zip.ps1
   ```

### 2. Android Studio Lokal
1. Buka folder `Source Code/` di **Android Studio** (JDK 11+, Compile SDK 36).
2. Pastikan `Source Code/app/google-services.json` sudah terpasang (lihat `Source Code/FIREBASE_SETUP_GUIDE.md` untuk detail konfigurasi Firebase & opsional Gemini API Key pribadi).
3. Jalankan pada emulator atau perangkat Android (`minSdk 24`).

---

<div align="center">

<!-- Animated Gradient Wave Footer -->
<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:0D9488,50:7C3AED,100:4F46E5&height=120&section=footer&text=Stay%20Calm%2C%20Stay%20in%20Rhythm%20with%20Capydence%20%E2%9C%A8&fontSize=16&fontColor=ffffff&fontAlignY=68&animation=fadeIn" alt="Capydence Footer" />

</div>
