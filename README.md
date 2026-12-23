# We Become What We Behold — Pure C++17 Port (Bahasa Indonesia)

Port native **Pure C++17 + raylib 5.5** dari *We Become What We Behold* (karya Nicky Case, CC0).

- **Bukan Rust** (nol file `.rs` / `Cargo.toml`)
- **Bukan Godot** (nol file `.gd` / `.tscn`)
- **Bukan Kotlin / Java / Gradle** (nol file `.kt`, `.java`, atau `classes.dex` — `android:hasCode="false"`!)
- **Bukan XML di repo** (nol file `.xml` di dalam repository; manifest minimal `NativeActivity` dibuat otomatis sementara saat build di CI)
- **Bukan WebView**

## Optimasi untuk Infinix Hot 9 Play (Android 10 / PowerVR GE8320)
- **Pure native C++17** tanpa JVM/GC — RAM & ukuran APK sangat ringan.
- **OpenGL ES 2.0** melalui `raylib 5.5` untuk kompatibilitas maksimal GPU PowerVR.
- **Audio Ogg Vorbis (`.ogg`)** untuk seluruh 18 efek suara & musik latar.
- **Font Latin (`DejaVuSans-Bold.ttf`)** bebas kotak-kotak (*tofu*).
- **Icon aplikasi custom WBWWB** (`icons/mipmap-*/ic_launcher.png`, 48px–192px).
- **Pinned NDK r26 LTS (`26.3.11579264`)** di GitHub Actions.

## Kontrol Mobile
- Mode **Sentuh Langsung**, **Joystick Virtual + tombol `JEPRET`**, atau **Keduanya**.
- Editor **geser posisi tombol** + preset ukuran (**Kecil / Sedang / Besar**).
- Tombol **MENU** mengambang dengan toggle suara (mute) dan mulai ulang.
- Mendukung mouse & keyboard saat dijalankan di PC.

## Cara Build APK di GitHub Actions
1. Upload isi folder ini ke repository GitHub baru (pastikan `.github/workflows/build-apk.yml` ikut).
2. Buka tab **Actions** → pilih **Build Pure C++17 APK (raylib)** → klik **Run workflow**.
3. Download artifact **`WBWWB-Indonesia-Cpp-APK`**, ekstrak, lalu install APK-nya di HP.
