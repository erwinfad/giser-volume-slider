# Uji Giser 1.0

Lakukan semua langkah di **HP Samsung dan HP iQOO/vivo**.

## Hapus versi uji dulu

ID aplikasi 1.0 berbeda dari versi uji (0.1 sampai 0.3), jadi 1.0 terpasang sebagai aplikasi terpisah.
Kalau versi uji masih ada, HP bisa punya dua strip yang menumpuk.

1. Buka Giser versi uji, matikan sakelar di kanan atas.
2. Hapus versi uji dari HP.
3. Pasang versi 1.0. Setelan lama tidak terbawa, jadi izin dan setelan perlu diatur ulang.

## Pasang

APK: `Giser-1.0.apk`. Kirim ke HP lalu buka, atau lewat kabel dengan USB debugging menyala.

- **Samsung:** bila pemasangan ditolak, periksa Auto Blocker di Pengaturan > Keamanan dan privasi. Kalau kamu matikan, nyalakan lagi setelah selesai.
- Bila izin tampak abu-abu: Info aplikasi > menu titik tiga > **Izinkan setelan terbatas**.

## Atur sekali

1. Buka Giser, beri izin **Tampil di atas aplikasi lain** dan **Akses Penggunaan**.
2. Nyalakan sakelar di kanan atas, lalu **Jalan otomatis**.
3. Samsung: masukkan Giser ke **Never sleeping apps**. iQOO/vivo: nyalakan **Autostart** dan izinkan baterai di latar.
4. Pilih aplikasi bank dan investasi.
5. Pilih sisi di gambar HP, lalu atur fungsi, tebal, panjang, dan posisinya.

## Yang diuji

| No | Lakukan | Yang diharapkan |
|---|---|---|
| 1 | Putar musik, tahan strip kanan sampai bergetar, lalu geser | Volume berubah hanya setelah getar |
| 2 | Tonton YouTube tegak dan layar penuh, ulangi no. 1 | Tetap berfungsi |
| 3 | Buka chat, munculkan keyboard, ketik huruf paling kanan dan kiri | Semua huruf bisa diketik; log mencatat "Keyboard terdeteksi" |
| 4 | Buka aplikasi bank, lalu tekan Home | Log mencatat "Jeda" lalu "Lanjut"; tidak ada peringatan dari bank |
| 5 | Kunci layar saat bank terbuka, lalu buka lagi | Strip tetap tidak ada selama bank terbuka |
| 6 | Hapus Giser dari Recent Apps, ulangi no. 1 | Tetap berfungsi |
| 7 | Restart HP, buka kunci, tunggu 1-2 menit **tanpa membuka Giser**, ulangi no. 1 | Volume berubah; tidak ada "MASALAH" di log |
| 8 | Nyalakan sisi kiri, pilih Kecerahan, beri izin **Ubah setelan sistem**, lalu geser kiri dan kanan | Kiri mengubah kecerahan dengan halus, kanan tetap Media |
| 9 | Di Giser, seret strip di gambar HP; ubah tebal dan panjang | Strip asli ikut berwarna dan bergerak |
| 10 | Kuat getar 5%, 50%, 100%; jeda 0, 150, 600 ms | Bedanya terasa, dan getar selalu tepat saat strip aktif |
| 11 | Usap dari tepi untuk "kembali", tepat di area strip | Gestur "kembali" tetap jalan, volume tidak berubah |
| 12 | Ganti Terang dan Gelap | Layar dan bar volume ikut berubah |
| 13 | Pakai normal seharian | Strip masih aktif, baterai wajar |
| 14 | Geser Kecerahan sampai paling bawah, lalu paling atas | Paling redup masih terbaca, paling atas sama dengan slider bawaan HP |
| 15 | Nyalakan kecerahan otomatis HP, ulangi no. 8, lalu tunggu 1 menit | Catat apakah kecerahan kembali sendiri. Di Samsung ini sudah diketahui: matikan kecerahan adaptif |

"Paksa berhenti" memang mematikan Giser sampai kamu membukanya lagi.

## Kirim hasil

Di Giser, buka **Lihat log uji**, tekan **Salin log** dan kirim bersama nama HP dan nomor uji yang gagal.
Log tidak mencatat nama aplikasi yang kamu buka.
