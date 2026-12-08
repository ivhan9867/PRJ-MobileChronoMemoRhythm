<div align="center">
 
<!-- Animated Gradient Wave Header -->
<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&amp;color=0:4F46E5,50:7C3AED,100:0D9488&amp;height=210&amp;section=header&amp;text=capydence.&amp;fontSize=64&amp;fontColor=ffffff&amp;fontAlignY=38&amp;desc=Student%20Rhythm%2C%20Focus%20%26%20Wellness%20OS%20with%20Capi%20AI&amp;descAlignY=60&amp;descSize=18&amp;animation=fadeIn" alt="Capydence Header Banner" />
 
<!-- Animated Typing Tagline -->
<a href="https://github.com/ivhan9867/PRJ-MobileChronoMemoRhythm">
  <img src="https://readme-typing-svg.demolab.com?font=Poppins&amp;weight=700&amp;size=22&amp;duration=2600&amp;pause=900&amp;color=4F46E5&amp;center=true&amp;vCenter=true&amp;multiline=false&amp;width=760&amp;height=45&amp;lines=Calm+Productivity+%26+Daily+Rhythm+for+Students+%E2%9C%A8;Multimodal+Capi+AI+Schedule+Planner+%F0%9F%93%B8;Live+5-Time+GPS+Prayer+Sky+%26+Zen+Focus+Sanctuary+%F0%9F%8C%99;Built+with+Kotlin+%2B+Jetpack+Compose+%2B+Firebase+%F0%9F%9A%80" alt="Capydence Typing Tagline" />
</a>
 
<br />
 
<!-- Tech Stack Badges -->
<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Firebase-Auth_%7C_Firestore_%7C_AI-FFCA28?style=for-the-badge&amp;logo=firebase&amp;logoColor=141724" alt="Firebase" />
  <img src="https://img.shields.io/badge/Gemini_AI-Multimodal_Vision-8E75B2?style=for-the-badge&amp;logo=googlegemini&amp;logoColor=white" alt="Gemini AI" />
  <img src="https://img.shields.io/badge/Android-API_24%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=141724" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Bilingual-ID_%7C_EN-0D9488?style=for-the-badge" alt="ID | EN" />
</p>
 
</div>
 
---
 
## ✨ Tentang **Capydence**
 
**Capydence** *(evolusi dari ChronoMemo Rhythm)* adalah aplikasi produktivitas dan keseimbangan ritme harian pelajar dan mahasiswa berbasis **Android Kotlin + Jetpack Compose**. Ditemani maskot chibi **Capi si Capybara**, Capydence menyatukan jadwal kuliah, tugas, sesi belajar Pomodoro/Zen, hidrasi, jam tidur, waktu sholat GPS, circle kelas kolaboratif, hingga **Asisten Capi AI multimodal** dalam antarmuka 60fps yang tenang dan responsif.
 
---
 
## 🚀 Fitur Unggulan
 
| Modul | Sorotan Fitur |
| :--- | :--- |
| 🏠 **Beranda · Rhythm OS** | *Telemetry Rhythm Ring (0–100)*, *Auto-Slide Hero Carousel*, *Energy Check-In* adaptif (*Segar / Stabil / Lelah*), peringatan jadwal bentrok proaktif, dan grafik tren ritme 7 hari. |
| 🤖 **Capi AI · Multimodal &amp; History** | Asisten jadwal berbasis **Firebase AI Logic / Gemini API** dengan dukungan **upload foto jadwal/tugas** (terjaga ketat khusus konteks penjadwalan dan belajar), **Selective Apply + Conflict Preview**, dan **Riwayat Chat Multi-Sesi**. |
| 📅 **Kalender Pintar** | Mode *Hari, Minggu, Bulan, Agenda*, jadwal berulang, rapat daring/Maps, serta deteksi bentrok otomatis (*Smart Conflict Detector*). |
| ⏱️ **Fokus &amp; Ruang Zen** | Gabungan *Tugas Pribadi dan Kelas*, *Pomodoro dan Free Timer*, serta **Zen Focus Overlay** layar penuh dengan cincin progres konsentris dan animasi Capi belajar. |
| 🕌 **Ibadah · Langit 5 Waktu Live** | Kalkulasi Kemenag RI otomatis sesuai GPS, transisi langit kontinu **Subuh → Dzuhur → Ashar → Maghrib → Isya** lengkap dengan busur matahari/bulan, notifikasi **getar sekali**, dan **Layar Pengingat Sholat Slide-to-Dismiss**. |
| 💧 **Hidrasi &amp; 🌙 Jam Tidur** | Pelacak air harian interaktif bersama reaksi Capi, modal catat air manual modern, tren 7 hari, serta *Ultra-Dim Live Sleep Tracker*. |
| 🎓 **Circle Kelas Kolaboratif** | Sinkronisasi *real-time* via Cloud Firestore untuk jadwal, papan info, dan tugas kelas lewat kode/link undangan (dengan akses terkunci rapi pada Mode Tamu). |
| 🐾 **Pengalaman Interaktif Capi** | Floating Capi Speed-Dial tanpa kotak kaku, tutorial spotlight terkalibrasi otomatis, maskot chibi interaktif (menutup mata saat input kata sandi!), serta dukungan penuh **Dark Mode Velvet** dan **Bilingual (ID / EN)**. |
 
---
 
## 🧭 Alur Pengguna dan Arsitektur
 
```mermaid
flowchart LR
    A["✨ Animated Splash"] --> B["🌊 3 Intro Slides"]
    B --> C["🔐 Login / Sign Up<br/>(Email · Google · Guest)"]
    C --> D["👆 Fingerprint Portal"]
    D --> E["🎉 Welcome Transition"]
    E --> F["🏠 Capydence Home OS"]
 
    F --> G["📅 Kalender"]
    F --> H["⏱️ Fokus dan Zen"]
    F --> I["🎓 Circle Kelas"]
    F --> J["🤖 Capi AI<br/>(Vision + History)"]
    F --> K["🕌 Ibadah · 💧 Hidrasi · 🌙 Tidur"]
```
 
---
 
## 📂 Struktur Proyek
 
```text
AGY_PRJ_IMK/
├── Source Code/                     # Proyek Android Kotlin + Jetpack Compose
│   ├── app/src/main/java/com/example/
│   │   ├── ai/                      # AgendaAgentService (Multimodal Gemini + Guardrails)
│   │   ├── alarm/                   # ReminderManager (Alarm Agenda, Tidur, dan Sholat Getar 1x)
│   │   ├── auth/                    # AuthManager (Email/Password + Google Credential Manager)
│   │   ├── data/                    # CMRRepository dan Cloud Firestore Repositories
│   │   ├── model/                   # CMRState, AgentChatSession, dan Domain Models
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
 
### 1. Google AI Studio (Cepat dan Langsung Preview)
1. Buka **Google AI Studio** dan unggah paket terbaru `ChronoMemo_AIStudio_Ready_v2.zip`.
2. Untuk mengemas ulang ZIP setelah perubahan kode di Windows PowerShell:
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export_aistudio_zip.ps1
```
 
### 2. Android Studio Lokal
1. Buka folder `Source Code/` di **Android Studio** (JDK 11+, Compile SDK 36).
2. Pastikan `Source Code/app/google-services.json` sudah terpasang (lihat `Source Code/FIREBASE_SETUP_GUIDE.md` untuk detail konfigurasi Firebase dan opsional Gemini API Key pribadi).
3. Jalankan pada emulator atau perangkat Android (`minSdk 24`).
 
---
 
<div align="center">
 
<!-- Animated Gradient Wave Footer -->
<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&amp;color=0:0D9488,50:7C3AED,100:4F46E5&amp;height=120&amp;section=footer&amp;text=Stay%20Calm%2C%20Stay%20in%20Rhythm%20with%20Capydence%20%E2%9C%A8&amp;fontSize=16&amp;fontColor=ffffff&amp;fontAlignY=68&amp;animation=fadeIn" alt="Capydence Footer" />
 
</div>
 
