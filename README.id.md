<p align="center"><img src="docs/logo.png" width="128" alt="Logo Giser"></p>

# Giser – Edge Volume Control

[English](README.md)

Geser jari di tepi layar untuk mengubah volume atau kecerahan layar.

Giser dibaca *giser* atau *gyser*, dari kata **"geser"**.

Cukup diatur sekali, lalu berjalan sendiri. Tidak ada iklan, fitur berbayar, izin internet, atau izin Aksesibilitas.

<p align="center">
  <img src="docs/screenshot-light.png" width="270" alt="Pengaturan Giser mode terang">
  <img src="docs/screenshot-dark.png" width="270" alt="Pengaturan Giser mode gelap">
</p>

*Kedua gambar dibuat oleh tes proyek ini, bukan diambil dari HP.*

## Fitur

- **Dua strip, kiri dan kanan.** Masing-masing punya fungsi, tebal (4–40 dp), panjang (10–80% layar), dan posisi sendiri.
- **Enam fungsi:** Media, Dering, Notifikasi, Kecerahan, Sistem, dan Panggilan.
- **Tahan, terasa getar, geser.** Tahan strip (0–600 ms), rasakan getarnya, lalu geser. Usapan ke samping diabaikan supaya gestur "kembali" tetap jalan.
- **Kuat getar bisa diatur**, dari mati sampai 100%.
- **Menghindari keyboard.** Strip bergeser ke atas atau memendek selama keyboard terbuka.
- **Jeda di aplikasi pilihanmu**, misalnya aplikasi bank. Strip dilepas selama aplikasi itu terbuka.
- **Jalan otomatis** setelah HP menyala ulang atau aplikasi diperbarui, kalau kamu nyalakan.
- **Tampilan terang, gelap, atau ikut HP.**
- **Log uji lokal** yang bisa dibaca, disalin, dan dihapus.

## Syarat

Android 16 (API 36) ke atas. Baca [LIMITATIONS.md](LIMITATIONS.md) (bahasa Inggris) untuk tahu apa yang sudah dan belum diuji di HP.

## Cara pasang

Giser tidak ada di Play Store. Unduh APK-nya di sini: **[Giser-1.0.apk](https://github.com/erwinfad/giser-volume-slider/raw/main/download/Giser-1.0.apk)**.

APK 1.0 ini sendiri belum dijalankan di HP; versi 0.3 dengan kode aplikasi yang sama sudah dipakai di Android 17.

1. Unduh APK di HP, atau salin ke HP, lalu buka. Izinkan pengelola file atau browser memasang aplikasi kalau diminta.
2. **Samsung:** bila pemasangan ditolak, cari **Auto Blocker** di Pengaturan > Keamanan dan privasi. Kalau kamu matikan, nyalakan lagi setelah selesai.
3. Bila sebuah izin tampak abu-abu, buka **Info aplikasi** Giser, ketuk menu titik tiga, lalu pilih **Izinkan setelan terbatas**. Setelah itu coba lagi.

Untuk mencocokkan file dengan [nilai SHA-256 yang diterbitkan](download/Giser-1.0.apk.sha256), jalankan `shasum -a 256 Giser-1.0.apk` di macOS atau `sha256sum Giser-1.0.apk` di Linux.

## Setelan awal

1. Buka Giser, ketuk **Beri izin**, lalu izinkan tampil di atas aplikasi lain.
2. Nyalakan sakelar di kanan atas.
3. Pilih sisi, lalu atur fungsi, tebal, panjang, dan posisinya. Strip di gambar HP juga bisa diseret. Awalnya hanya strip kanan yang menyala, dan fungsinya Media.
4. Untuk Kecerahan, ketuk **Izinkan ubah kecerahan** dan beri izin Ubah setelan sistem. Matikan kecerahan adaptif HP kalau nilainya terus berubah sendiri.
5. Nyalakan **Jalan otomatis** kalau ingin Giser aktif lagi setelah HP menyala ulang.
   - **Samsung:** masukkan Giser ke **Never sleeping apps**.
   - **iQOO/vivo:** nyalakan **Autostart** untuk Giser dan izinkan pemakaian baterai di latar.
6. Opsional: di **Jeda di aplikasi bank**, beri Akses Penggunaan lalu pilih aplikasi tempat strip harus hilang.

## Izin

| Izin | Alasan | Perlu? |
|---|---|---|
| Tampil di atas aplikasi lain (`SYSTEM_ALERT_WINDOW`) | Menampilkan strip dan bar kecil | Ya |
| Layanan latar depan (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Menjaga strip tetap hidup saat Giser tidak dibuka | Ya, otomatis diberikan |
| Jalan saat HP menyala (`RECEIVE_BOOT_COMPLETED`) | Menyalakan Giser setelah restart, hanya bila **Jalan otomatis** aktif | Otomatis diberikan |
| Getar (`VIBRATE`) | Memberi tanda strip siap digeser | Otomatis diberikan |
| Notifikasi (`POST_NOTIFICATIONS`) | Menampilkan status secara senyap | Opsional |
| Akses Jangan Ganggu (`ACCESS_NOTIFICATION_POLICY`) | Supaya Dering, Notifikasi, dan Sistem bisa sampai senyap | Opsional |
| Ubah setelan sistem (`WRITE_SETTINGS`) | Mengubah kecerahan layar. Izin Android ini mencakup setelan lain, tapi Giser hanya menulis nilai kecerahan | Hanya untuk Kecerahan |
| Akses Penggunaan (`PACKAGE_USAGE_STATS`) | Mengetahui kapan aplikasi pilihanmu ada di depan | Hanya untuk jeda aplikasi |

Giser juga bisa melihat aplikasi yang punya ikon di launcher, untuk menampilkan daftar pilihan.

## Privasi

- Giser tidak punya izin internet, jadi tidak bisa mengirim apa pun sendiri.
- Tidak ada iklan, pelacak, atau analitik. Satu-satunya pustaka di dalam aplikasi adalah pustaka standar Kotlin.
- Setelan dan log disimpan di penyimpanan privat aplikasi, dan tidak ikut cadangan Android atau pemindahan perangkat.
- Aplikasi yang sedang dibuka dibandingkan dengan daftarmu di memori. Namanya tidak pernah ditulis ke log. Daftar pilihanmu disimpan sebagai bagian dari setelan.
- Log menyimpan paling banyak 300 baris dan hanya keluar dari HP kalau kamu sendiri yang menyalinnya.

## Cara build

Yang dibutuhkan: JDK 17 ke atas (versi 1.0 memakai JDK 21), Android SDK platform 36, dan build tools 36.0.0. Arahkan `ANDROID_HOME` ke SDK, atau isi `sdk.dir` di `local.properties`.

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew assembleDebug
```

Untuk menandatangani versi rilis dengan kuncimu sendiri, buat file properti **di luar** repo:

```properties
storeFile=/path/lengkap/ke/kunci.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```bash
./gradlew assembleRelease -PgiserKeys=/path/lengkap/ke/kunci.properties
```

Tanpa `-PgiserKeys`, APK rilis tidak bertanda tangan. Android tidak mau memasang versi dengan kuncimu di atas versi dengan kunci lain; hapus dulu yang lama.

## Keterbatasan

- Giser tidak bisa mengalahkan kecerahan adaptif Samsung. Matikan sendiri kecerahan adaptifnya.
- Jalan otomatis setelah restart belum dikonfirmasi di HP mana pun.
- Belum ada hasil uji di iQOO/vivo maupun di Android 16.
- Paksa berhenti mematikan Giser sampai kamu membukanya lagi.
- Strip menangkap sentuhan di area yang ditutupinya.

Penjelasan lengkap dan ide perbaikannya ada di [LIMITATIONS.md](LIMITATIONS.md).

## Dokumen lain

- [WALKTHROUGH.md](WALKTHROUGH.md): cara kerja kode, setelan HP, dan solusi masalah (bahasa Inggris)
- [CONTRIBUTING.md](CONTRIBUTING.md): cara build, tes, dan melaporkan bug (bahasa Inggris)
- [UJI.md](UJI.md): daftar uji manual di HP

## Lisensi

Hak cipta (C) 2026 erwinfad. Dilisensikan dengan [GNU General Public License v3.0](LICENSE). Giser diberikan tanpa jaminan.
