# Donghive Stream (Android)

Aplikasi streaming donghua (Kotlin + Jetpack Compose) yang mengambil data **live** dari `https://donghive.vip`
(beranda, jelajahi, cari, detail, episode, pilih server). Tanpa cache; beranda auto-refresh tiap 60 detik + pull-to-refresh.

## Build via GitHub
1. Buat repo baru di GitHub, push seluruh isi folder ini ke branch `main`.
2. Buka tab **Actions** → workflow **Build APK** berjalan otomatis (atau Run workflow).
3. Unduh APK dari **Artifacts → Donghive-APK**.
4. Untuk rilis: `git tag v1.0.0 && git push --tags` → APK muncul di **Releases**.

## Ubah domain
Edit `BASE` di `app/src/main/java/com/donghive/stream/Repo.kt`.

## Catatan
Situs tidak punya API publik; data diambil dengan parsing HTML (Jsoup, tema WordPress AnimeStream).
Jika situs mengubah struktur HTML, sesuaikan selector di `Repo.kt`.
