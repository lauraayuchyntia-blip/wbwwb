# We Become What We Behold — Full Rust Native Port (Bahasa Indonesia)

Port native **Full Rust (`macroquad` 0.4 + OpenGL ES 3.0)** dari *We Become What We Behold* (karya Nicky Case, CC0) **tanpa WebView**, lengkap dengan terjemahan fan Bahasa Indonesia dan kontrol layar sentuh mobile.

## Keunggulan vs Versi Kotlin/JVM
- **Tanpa overhead JVM/GC**: alokasi memori jauh lebih kecil dan stabil (tidak mudah *lag* atau kena *out-of-memory* di HP RAM 4 GB seperti Infinix Hot 9 Play).
- **Audio native Ogg Vorbis (`.ogg`)**: seluruh 18 file audio sudah dikonversi ke Ogg Vorbis agar jalan mulus di `macroquad`/`quad-snd` pada Android dan PC.
- **Font Latin asli (`DejaVuSans-Bold.ttf`)**: bebas karakter kotak-kotak (*tofu*) pada teks Bahasa Indonesia.
- **Render native OpenGL ES 3.0** (`macroquad`): satu codebase untuk Android (`arm64-v8a` + `armeabi-v7a`) dan Desktop.

## Fitur Kontrol Mobile
- Mode **Sentuh Langsung**, **Joystick Virtual + tombol `JEPRET`**, atau **Keduanya**.
- Editor **geser posisi tombol** dan preset ukuran (**Kecil / Sedang / Besar**).
- Tombol **MENU** mengambang dengan toggle suara (mute) dan restart.
- Mendukung mouse & keyboard saat dijalankan di PC.

## Cara Build APK (GitHub Actions — tanpa perlu SDK di PC)
1. Upload isi folder ini ke repository GitHub baru (pastikan folder `.github/workflows/build-apk.yml` ikut ter-upload).
2. Buka tab **Actions** → pilih workflow **Build Rust Android APK** → klik **Run workflow** (atau otomatis jalan saat push ke `main`/`master`).
3. Setelah selesai, download artifact **`WBWWB-Indonesia-FullRust-APK`**, ekstrak, lalu install APK-nya di HP Android (min. Android 8.0 / `minSdk 26`, target Android 14 / `targetSdk 34`).

## Cara Build / Main di PC (Opsional)
```bash
cargo run --release
```

## Catatan Keamanan & Play Protect
- Saat sideload APK di luar Play Store, Google Play Protect wajar menampilkan prompt **"Scan app / Pindai aplikasi"** karena APK belum terdaftar di Play Store dan menggunakan signature debug/sementara.
- Untuk update rutin tanpa dianggap aplikasi developer baru tiap build, tambahkan *release keystore* tetap melalui GitHub Secrets.
