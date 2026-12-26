PR SOCIAL BOT - Proyek Android dengan cloud build

Cara membuat APK tanpa komputer:
1. Buat akun / masuk ke GitHub melalui browser HP.
2. Buat repository baru bernama PRSocialBotAndroid.
3. Upload seluruh isi folder proyek ini ke repository (termasuk folder tersembunyi .github/workflows).
4. Buka tab Actions di repository.
5. Pilih workflow "Build PR SOCIAL BOT APK".
6. Tekan Run workflow dan tunggu sampai selesai.
7. Buka hasil workflow yang selesai, lalu unduh artifact bernama PR-SOCIAL-BOT-debug-apk.
8. Ekstrak ZIP artifact. Di dalamnya ada app-debug.apk; instal di Android.

PENTING:
- Ini adalah proyek sumber, bukan APK siap instal.
- Build cloud memerlukan akun GitHub dan koneksi internet.
- Jangan pernah memasukkan API token ke repository atau mengunggahnya ke GitHub.
- Token dimasukkan langsung di aplikasi setelah APK dipasang.
- Aplikasi ini mengambil dan mengelola tugas; tindakan Follow/Like tetap dilakukan sendiri dan laporan hanya dikirim setelah tindakan benar-benar selesai.
- Build ini adalah APK debug untuk penggunaan pribadi, bukan rilis Play Store.
