# We Become What We Behold — Port Native Android (Bahasa Indonesia)

Port **100% Native Android (Kotlin + Hardware-Accelerated SurfaceView)** dari game *We Become What We Behold* karya **Nicky Case** (CC0), **tanpa WebView**, **tanpa JavaScript**, dan sudah dilengkapi **Fan Translate Bahasa Indonesia** penuh serta **kontrol mobile**.

## Fitur Utama
- **100% Native Android**: Pure Kotlin (`Canvas` + `Bitmap` + `SoundPool` + `MediaPlayer`), tanpa WebView/Chromium/JS.
- **Ringan & Kompatibel Android 10**: Dikonfigurasi khusus agar lancar di Infinix Hot 9 Play & perangkat Android 8.0+ (`minSdk 26`, `targetSdk 34`, `extractNativeLibs="true"`, signing debug v1+v2).
- **Fan Translate Bahasa Indonesia**: Seluruh headline TV, peringatan awal, kutipan Marshall McLuhan, kredit, tombol, hingga menu jeda diterjemahkan ke Bahasa Indonesia.
- **Kontrol Mobile Lengkap**:
  - `Sentuh Langsung` (seret untuk mengarahkan kamera, lepas/ketuk untuk jepret)
  - `Analog + Jepret` (joystick virtual kiri + tombol `JEPRET` kanan)
  - `Keduanya` (bisa pakai keduanya bersamaan)
  - **Geser Posisi Tombol** & pilihan ukuran tombol (`Kecil` / `Sedang` / `Besar`)
  - Dukungan **Gamepad / D-Pad / Keyboard** (`WASD`/Arrow + `Space`/`Enter`/`A`)

## Cara Build APK via GitHub Actions
1. Buat repository baru di GitHub.
2. Upload seluruh isi folder ini (termasuk folder `.github/workflows/build-apk.yml`).
3. Buka tab **Actions** → pilih workflow **Build Android APK** → klik **Run workflow** (atau otomatis berjalan saat push ke `main`/`master`).
4. Setelah selesai, unduh artifact **WBWWB-Indonesia-Native-APK** dan install file `.apk`-nya di HP Android Anda.

## Kredit Asli
- Game asli, kode, dan seni oleh **Nicky Case** (Public Domain / CC0): https://ncase.itch.io/wbwwb
- Port Native Android & Terjemahan Bahasa Indonesia oleh Gemini.
