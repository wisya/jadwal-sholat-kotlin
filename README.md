# Jadwal Sholat Indonesia

Aplikasi Android Kotlin dan Jetpack Compose untuk Android 8.0 (API 26) ke atas. Aplikasi tidak meminta izin internet. Jadwal, pencarian kota dan arah kiblat dihitung atau dibaca dari perangkat.

## Pemakaian

Pilih kota melalui ikon lokasi. Pencarian mendukung nama kota, kabupaten, provinsi, alias dan ID wilayah. Jika belum ada lokasi tersimpan, aplikasi menampilkan Yogyakarta sambil meminta GPS. Pilihan terakhir tersimpan di perangkat. Pilihan manual tetap berlaku saat aplikasi dibuka kembali.

GPS memakai koordinat perangkat untuk perhitungan dan kiblat. Zona waktu serta perkiraan elevasi mengikuti titik terdekat dalam jarak 300 km. Ini tidak menentukan batas administratif. Jika GPS tidak tersedia, pilih kota secara manual.

Di Pengaturan tersedia tema, zona waktu, elevasi, sumber jadwal dan tiga metode.

- **Hitung lokal (tiered)** adalah bawaan. Algoritma mengikuti jadwal-sholat-api dengan koreksi elevasi dan profil kota. Arsip tidak dibaca.
- **Otomatis (auto)** menggunakan arsip kota jika tersedia dan hitungan tiered untuk GPS atau tanggal di luar arsip.
- **Arsip Kemenag (static)** memerlukan pilihan kota. Cakupan 2025–2026 berbeda per kota dan bulan. Tanpa data, widget menampilkan tanda kosong dan alarm sholat hari itu tidak dijadwalkan. Hitung mundur setelah Isya memerlukan data Subuh esok hari.

Layar, widget dan alarm memakai zona kota. Aktifkan izin notifikasi untuk menerima pengingat 10 menit sebelum jadwal dan saat masuk waktu. Tanpa akses alarm presisi, Android dapat menunda pengingat. Kalender Hijriah mengikuti HijrahDate Android dan dapat berbeda dari keputusan resmi.

## Build dan pengujian

Gunakan JDK 21, Android SDK 36.1 dan Gradle Wrapper dari repo ini. Jalankan dari direktori utama.

```sh
bash gradlew testDebugUnitTest assembleDebug
```

Hasil build berada di `app/build/outputs/apk/debug/app-debug.apk`. Untuk uji silang dengan ekspor CSV tiered dari Go, gunakan Kotlin CLI dan jalankan dari direktori utama.

```sh
src=app/src/main/java/id/my/ionlinestudio/jadwalsholatindonesia/data
kotlinc "$src/Tiered.kt" "$src/Schedules.kt" tools/Compare.kt -include-runtime -d /tmp/compare.jar
java -jar /tmp/compare.jar ../lintas-tahun/jadwal.csv
```

CSV berisi header dan kolom ID, lokasi, tanggal ISO, lalu delapan waktu HH:mm berurutan dari Imsak, Subuh, Syuruq, Dhuha, Dzuhur, Ashar, Maghrib hingga Isya.

## Pemutakhiran data

Jalankan `python3 tools/sync.py` dengan checkout [jadwal-sholat-api](https://github.com/wisya/jadwal-sholat-api) di direktori sejajar. Skrip membaca cities.json dan sihat.zip, menghasilkan cities.tsv dan sihat.bin. Bangun ulang APK setelah pembaruan. Arsip terkompresi dalam APK dan dibaca per kota saat diperlukan.

Koordinat dan jadwal bersumber dari SIHAT Kemenag. Kode wilayah dari [cahyadsn/wilayah](https://github.com/cahyadsn/wilayah) dengan [lisensi wilayah](app/src/main/assets/LICENSE-wilayah.txt). Elevasi kota berasal dari Copernicus DEM GLO-30.

> Produced using Copernicus WorldDEM-30 © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018 provided under COPERNICUS by the European Union and ESA; all rights reserved.

Jika arsip hari ini atau besok kosong, layar utama memperingatkan dampaknya pada alarm. Pilih **Gunakan Otomatis** agar pengingat dan widget mengikuti hitungan lokal saat arsip kosong. Pilihan Arsip Kemenag tetap ketat sampai pengguna mengganti metode.
