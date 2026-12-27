<p align="center">
  <img src="../assets/mewori_logo.png" alt="Logo Mewori" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>Bahasa (13)</strong> — Bahasa Indonesia · English · Türkçe · Deutsch · Español · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <a href="README.tr.md">Türkçe</a> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <a href="README.pt-BR.md">Português (Brasil)</a><br />
    <strong>Bahasa Indonesia</strong> ·
    <a href="README.ru.md">Русский</a> ·
    <a href="README.ar.md">العربية</a> ·
    <a href="README.ja.md">日本語</a> ·
    <a href="README.ko.md">한국어</a> ·
    <a href="README.zh-CN.md">简体中文</a>
  </p>
</details>

<br />

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="Rilis Terbaru" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Lisensi Apache 2.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="13 Bahasa" />
</p>

<p align="center">
  Aplikasi Android local-first untuk <strong>perencana harian, pelacak kebiasaan, pengingat, dan diari kenangan pribadi</strong> dengan desain Material 3 yang hangat.<br />
  Tanpa akun, tanpa iklan, tanpa sinkronisasi cloud, tanpa pelacakan — rencana, kebiasaan, alarm, dan kenanganmu tetap tersimpan sepenuhnya di perangkatmu.
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">Unduh APK</a> ·
  <a href="https://tempestian.com/mewori">Situs Web</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">Laporkan Bug</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">Diskusi</a>
</p>

---

## Tangkapan Layar

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/id/01_calendar.webp" alt="Kalender" width="250" /><br /><sub><b>Kalender</b></sub></td>
    <td align="center"><img src="../assets/screenshots/id/02_daily_planner.webp" alt="Agenda Harian" width="250" /><br /><sub><b>Agenda Harian</b></sub></td>
    <td align="center"><img src="../assets/screenshots/id/03_diary_entry.webp" alt="Diari Pribadi" width="250" /><br /><sub><b>Diari Pribadi</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/id/04_planned_upcoming.webp" alt="Terjadwal &amp; Kebiasaan" width="250" /><br /><sub><b>Terjadwal &amp; Kebiasaan</b></sub></td>
    <td align="center"><img src="../assets/screenshots/id/05_sticker_picker.webp" alt="Paket Stiker" width="250" /><br /><sub><b>7 Paket · 140 Stiker</b></sub></td>
    <td align="center"><img src="../assets/screenshots/id/06_amoled_dark.webp" alt="Mode Gelap AMOLED" width="250" /><br /><sub><b>Mode Gelap AMOLED</b></sub></td>
  </tr>
</table>

## Fitur Utama

- **Mesin Perencanaan, Kebiasaan & Pengingat Terpadu:** Jaga agar **Kalender**, **Agenda Harian**, pusat **Terjadwal**, dan **5 Widget Layar Utama** selalu selaras secara otomatis:
  - **Pelacakan Kebiasaan & Analitik:** Kebiasaan Ya/Tidak dan terhitung (target `≥` / `≤` dengan satuan), target mingguan/bulanan tetap atau fleksibel, status harian kustom, catatan harian, pengarsipan, pelacakan rentetan (streak), statistik 30 hari, peta panas (heatmap) interaktif 8 minggu, grafik konsistensi 6 bulan dan hari dalam seminggu, ditambah impor sekali ketuk dari **Loop Habit Tracker** (`.db`, `.zip`, `.csv`).
  - **Tugas:** Selalu dapat dicentang (`✓`), dengan alarm presisi (`setAlarmClock`), notifikasi layar penuh, suara alarm bawaan atau khusus per tugas (nada dering sistem atau audio lokal), serta aturan pengulangan fleksibel (harian, hari kerja, akhir pekan, hari pilihan per minggu, bulanan, tahunan) dengan status selesai terpisah untuk setiap hari.
  - **Pengingat:** Dirancang untuk tagihan, sewa, janji temu, dan rutinitas — bisa dicentang setelah dibayar/diselesaikan atau murni sebagai notifikasi pengingat, lengkap dengan penjadwalan ulang otomatis dan riwayat alarm langsung (berdering/diabaikan/terlewat).
  - **Hari Spesial & Pelacak Siklus:** Ulang tahun, hari jadi, dan momen penting kustom dengan hitung mundur (*"dalam X hari"*) serta pengingat lebih awal, ditambah pelacak siklus haid opsional dengan perkiraan fase dan riwayat siklus multi-entri.
- **Dua Buku Catatan Multi-Halaman yang Berbeda:**
  - **Agenda Harian (`Ajanda`):** Perencana harian multi-halaman dengan templat kertas bergaris, bertitik, kotak-kotak, lavender, dan sakura, penulisan sejajar garis, kanvas gambar (pena, pensil, stabilo, penghapus piksel & seluruh goresan, urungkan/ulangi), catatan suara, kartu media bergaya Polaroid dengan pratinjau tekan-tahan, pratinjau tautan opsional, serta balik halaman 3D atau gulir vertikal.
  - **Diari Pribadi (`Hatıra Defteri`):** Umpan kenangan kronologis yang tenang dengan 6 pilihan mood, filter mood, kilas balik *Pada Hari Ini*, entri diari multi-halaman, kertas diari bergaris/bertitik/polos, stiker, lampiran media & suara, serta **tautan balik dua arah (backlink)** untuk menghubungkan hari-hari yang berkaitan.
- **Sistem Kalender & Format Waktu:** Beralih bebas antara kalender **Masehi**, **Hijriah Syamsiah (Jalali)**, dan **Hijriah Qamariah**, awal minggu yang dapat diatur (Senin/Minggu), format tanggal CJK asli, serta format waktu 12 jam atau 24 jam.
- **7 Paket Stiker · 140 Stiker Vektor Kustom:** Hias Agenda Harian dan Diarimu dengan 140 stiker vektor tajam bergaya die-cut yang dirancang untuk kertas Terang maupun Gelap AMOLED (*Kucing Mewori, Kenangan & Mood, Agenda & Washi, Musiman & Sakura, Kafe & Cangkir, Sobat Kukis, Wajah Kue*) — dengan fitur seret, ubah ukuran, putar, balik, stiker terbaru, dan mode kunci baca-saja untuk mencegah suntingan tak sengaja.
- **Tema, Nuansa Kertas, Ikon & 5 Widget:** Pilih antara **Kertas Buku Klasik** (bawaan) atau **Kertas Senada Tema** di 7 palet warna pilihan + warna Dinamis Wallpaper Android 12+ dalam mode Terang, Gelap, dan AMOLED hitam pekat, dengan stiker kucing sudut yang dapat dipilih, 14 ikon aplikasi adaptif, dan **5 widget layar utama yang mengikuti tema** (**Hari Ini**, **Terjadwal**, **Kebiasaan**, **Mood Mingguan & Diari**, dan **Pelacak Siklus**).
- **Privasi, Pencarian & Cadangan Terverifikasi:** Pencarian instan di tugas, kebiasaan, pengingat, entri diari, keterangan foto, catatan suara, dan `#tag`; kunci aplikasi opsional dengan biometrik/PIN lengkap dengan perlindungan tangkapan layar di aplikasi terbaru dan privasi widget saat terkunci; pembersihan penyimpanan lokal & cache sementara; serta pencadangan & pemulihan lokal `.mewori` dengan validasi integritas SHA-256, enkripsi opsional **AES-256-GCM** (600.000 iterasi PBKDF2), dukungan **Folder Sinkronisasi Cadangan Otomatis**, dan pemulihan downgrade basis data (kompatibel mundur dengan `.zip`).
- **13 Bahasa & Dukungan RTL Penuh:** Pemilih bahasa bawaan di dalam aplikasi yang mendukung **English**, **Türkçe**, **Deutsch**, **Español**, **Français**, **Italiano**, **Português (Brasil)**, **Bahasa Indonesia**, **Русский**, **العربية** (RTL penuh), **日本語**, **한국어**, dan **简体中文**.

## Instalasi

Unduh APK bertanda tangan terbaru dari [GitHub Releases](https://github.com/tempestian/Mewori/releases/latest) dan pasang langsung di Android 8.0 atau lebih baru. Rilis resmi ditandatangani dengan kunci rilis permanen sehingga versi mendatang dapat diperbarui langsung tanpa mencopot aplikasi.

## Detail Teknis

- **ID Paket:** `com.tempestian.mewori`
- **Teknologi:** Kotlin, Jetpack Compose, Material 3, Hilt, Room (`v19`), DataStore, Coroutines/Flow — 100% dependensi AndroidX sumber terbuka, tanpa SDK berpemilik atau analitik apa pun.
- **Kompatibilitas:** Android 8.0+ (`minSdk 26`, `targetSdk 36`).
- **Arsitektur:** Lihat [docs/ARCHITECTURE.md](../ARCHITECTURE.md).

## Kompilasi (Build)

### Prasyarat

Mewori menggunakan toolchain Android modern — sebagian besar kegagalan build lokal disebabkan oleh versi JDK yang terlalu lama, SDK 36 yang belum terpasang, atau versi IDE/Gradle yang kedaluwarsa:

- **JDK 17** (mis. Eclipse Temurin 17) — arahkan `JAVA_HOME` ke JDK 17.
- **Android SDK Platform 36** & **Build-Tools 36** (`compileSdk 36`, `targetSdk 36`) — arahkan `ANDROID_HOME` ke Android SDK milikmu atau buat berkas lokal `local.properties` berisi `sdk.dir=/path/to/Android/Sdk`.
- **Gradle Wrapper (`./gradlew`):** Selalu gunakan `./gradlew` bawaan (`Gradle 9.6.0`, `AGP 9.5.3`, `Kotlin 2.4.10`, `KSP 2.3.12`) alih-alih instalasi Gradle sistem. Jika membuka proyek di Android Studio, gunakan rilis yang mendukung AGP `9.5+`.

### Perintah

Bangun APK debug:

```bash
./gradlew assembleDebug
```

Jalankan unit test dan lint:

```bash
./gradlew testDebugUnitTest lintDebug
```

Bangun APK rilis tanpa tanda tangan yang ramah F-Droid (dengan `dependenciesInfo` dan `vcsInfo` dinonaktifkan untuk build yang dapat direproduksi):

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **Catatan tentang Reproducible Builds & SHA-256:** Berkas lokal seperti `local.properties` atau keystore penandatanganan tidak pernah menjadi bagian dari input kode sumber build (`local.properties` hanya memberi tahu Gradle lokasi Android SDK). APK resmi di GitHub Releases ditandatangani dengan kunci rilis privat proyek sehingga hash berkas mentahnya berbeda dari build lokal tanpa tanda tangan; untuk memverifikasi reproduktibilitas bit-demi-bit terhadap APK Rilis resmi, bandingkan build tanpa tanda tangan atau salin tanda tangan rilis ke APK tanpa tanda tangan hasil build-mu menggunakan `apksigcopier` (metode yang sama seperti yang digunakan F-Droid Reproducible Builds).

Untuk menerbitkan APK bertanda tangan di GitHub Releases, jalankan **Actions → Build & Publish APK Release → Run workflow** secara manual dengan parameter `version_name` dan `version_code`.

## Kontribusi, Privasi & Keamanan

- **Kontribusi:** Baca [CONTRIBUTING.md](../../CONTRIBUTING.md) sebelum membuka pull request.
- **Kebijakan Privasi:** Lihat [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md).
- **Kebijakan Keamanan:** Laporkan kerentanan secara privat mengikuti [SECURITY.md](../../SECURITY.md).

## Ucapan Terima Kasih

- Terima kasih khusus kepada **[mkkurisu](https://github.com/mkkurisu)** atas laporan bug dan masukan fitur yang sangat membangun.
- Terima kasih khusus kepada **Elif ❤️** atas ide paket stiker dan saran-saran kreatifnya.

## Lisensi

Apache License 2.0 — lihat [LICENSE](../../LICENSE).
