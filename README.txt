WebView Sederhana v1.3 - source code
=====================================
Aplikasi Android native Java (bukan Kotlin), satu file MainActivity.java,
tanpa library eksternal dan tanpa Gradle/Android Studio.
Package: com.mrg.webview

Isi folder:
- AndroidManifest.xml
- src/com/mrg/webview/MainActivity.java   (seluruh logika aplikasi)
- res/                                    (ikon, tema)
- build.sh                                (rakit APK dari command line)

Fitur: bilah alamat, tombol kembali/rumah/muat ulang, clear data website
(ikon tempat sampah), menu User Agent (tombol titik tiga: bawaan HP /
desktop / iPhone / kustom), upload file dari website, halaman awal bisa
diganti dengan tekan lama tombol rumah.

Cara build (Linux/macOS):
1. Siapkan JDK 17 dan Android SDK (platform 34 + build-tools 34.0.0).
2. Buat keystore debug sendiri (tidak disertakan di zip ini):
   keytool -genkeypair -keystore debug.keystore -storepass android \
     -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
     -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   Simpan debug.keystore di folder WebViewSederhana.
   Catatan: APK hasil build dengan keystore baru tidak bisa install
   menimpa APK v1.3 yang sudah terpasang; uninstall dulu versi lama.
3. Jalankan:
   JAVA_HOME=/path/jdk-17 ANDROID_HOME=/path/android-sdk ./build.sh
   Hasilnya WebView.apk di folder di atas WebViewSederhana.
