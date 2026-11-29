# FrameJS

Aplikasi Android untuk mengubah kode JavaScript menjadi video MP4. Tulis animasi berbasis canvas atau DOM, atur kualitas videonya, lalu render frame demi frame menjadi file video.

Status: dalam pengembangan.

## Fitur

- Editor kode JavaScript dengan nomor baris, penyorotan sintaks, undo/redo, dan impor berkas `.js`
- Template contoh: teks animasi, grafik batang, partikel
- Pratinjau langsung sebelum render
- Render deterministik: hasil video tidak bergantung pada kecepatan HP
- Pengaturan video lengkap:
  - Resolusi: 480p, 720p, 1080p, 1440p, 4K, atau ukuran kustom
  - Rasio: 16:9, 9:16, 1:1, 4:5, 21:9, atau kustom
  - FPS: 24, 30, 60, atau kustom (1 sampai 120)
  - Bitrate: slider atau angka (Mbps), mode CBR, VBR, CQ, atau otomatis
  - Codec H.264 (AVC) atau HEVC bila perangkat mendukung
  - Durasi, warna latar, dan audio opsional dari berkas lokal
- Estimasi ukuran berkas dan waktu render yang ikut berubah saat pengaturan diubah
- Preset pengaturan yang bisa disimpan dan dihapus
- Render berjalan di Foreground Service dengan notifikasi progres, tetap jalan saat aplikasi di background, dan bisa dibatalkan
- Hasil disimpan ke `Movies/FrameJS` lewat MediaStore, lengkap dengan thumbnail, info video, putar, bagikan, dan hapus

## Cara kerja

1. Kode JavaScript dijalankan di WebView offscreen dengan ukuran sama dengan resolusi target.
2. Aplikasi menyisipkan jam virtual yang menggantikan `requestAnimationFrame`, `performance.now`, `Date.now`, dan `setTimeout`. Setiap frame memajukan waktu sebesar `1000 / fps` ms.
3. Setiap frame diambil dari WebView lalu digambar ke Surface input `MediaCodec`.
4. Frame di-encode ke H.264 atau HEVC, lalu digabung ke MP4 dengan `MediaMuxer`. Audio opsional ikut digabung.

## Teknologi

| Bagian | Pilihan |
| --- | --- |
| Bahasa | Java 17 |
| IDE | Android Studio |
| minSdk | 26 |
| UI | Material Components 3, ViewBinding |
| Arsitektur | MVVM (ViewModel, LiveData, Repository) |
| Render | WebView, MediaCodec, MediaMuxer |
| Penyimpanan | MediaStore, SharedPreferences atau Room untuk preset |

## Menulis animasi yang kompatibel

Gunakan `requestAnimationFrame` dan ambil waktu dari argumennya atau dari `performance.now()`. Jangan memakai `setInterval` untuk menggerakkan animasi dan jangan menghitung waktu dari sumber lain, supaya jam virtual bisa mengendalikan semuanya.

```js
const cv = document.createElement('canvas');
cv.width = 1280; cv.height = 720;
document.body.appendChild(cv);
const c = cv.getContext('2d');

function frame(t) {
  const s = t / 1000;                      // detik
  c.fillStyle = '#141414';
  c.fillRect(0, 0, 1280, 720);
  c.fillStyle = '#e0a43a';
  c.fillRect((s % 2) / 2 * 1160, 300, 120, 120);
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);

window.__duration = 10;                    // durasi total dalam detik
```

Variabel opsional yang dikenali aplikasi:

| Variabel | Fungsi |
| --- | --- |
| `window.__duration` | Durasi total (detik), dipakai untuk menentukan jumlah frame |
| `window.__done` | Setel `true` saat animasi selesai |
| `window.seek(detik)` | Lompat ke waktu tertentu untuk pengecekan satu adegan |

Untuk memeriksa fps, resolusi, serta frame yang hilang atau ganda, render dulu `tes-render.js` (animasi diagnostik 10 detik).

## Membangun proyek

Kebutuhan: Android Studio versi terbaru, JDK 17, dan perangkat atau emulator dengan Android 8.0 (API 26) ke atas.

```
git clone https://github.com/Sypdn/FrameJS.git
```

Buka folder hasil clone di Android Studio, tunggu sinkronisasi Gradle selesai, lalu jalankan modul `app` pada perangkat atau emulator.

## Batasan yang diketahui

- Resolusi tinggi seperti 4K bergantung pada dukungan encoder dan memori perangkat.
- HEVC hanya tersedia bila perangkat mendukungnya. Aplikasi memeriksanya lewat `MediaCodecList`.
- Kecepatan render bergantung pada beban animasi. Animasi yang berat membuat render lebih lama, tetapi hasil videonya tetap halus.
- Audio Web Audio dan Speech Synthesis dari kode JavaScript berjalan real-time sehingga tidak ikut tertangkap saat render frame demi frame. Gunakan opsi audio dari berkas lokal.
- Izin notifikasi dibutuhkan di Android 13 ke atas agar progres render tampil.

## Rencana

- [ ] Mesin render (jam virtual, WebView offscreen, encoder)
- [ ] Layar pengaturan dan preset
- [ ] Editor dan pratinjau
- [ ] Foreground Service dan notifikasi progres
- [ ] Layar hasil
- [ ] Dukungan HEVC dan mode bitrate CQ

## Lisensi

Belum ditentukan. Tambahkan berkas `LICENSE` sebelum repositori dibuka untuk umum.

## Penulis

[Sypdn](https://github.com/Sypdn)
