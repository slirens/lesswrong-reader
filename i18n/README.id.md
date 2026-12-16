# LessWrong Reader · Baca artikel beserta terjemahannya

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · **Bahasa Indonesia** · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**Baca LessWrong dalam dua bahasa dan bandingkan terjemahan dengan teks asli, paragraf demi paragraf.** Buka artikel di aplikasi Android, lalu ketuk **Terjemahkan ▾ → Dwibahasa**. Anda bisa melihat catatan kaki, mengikuti diskusi, atau menyimpan kutipan tanpa perlu menyalin artikel ke ruang obrolan.

[APK Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Jalankan versi web di server sendiri](../portable/README.md) · [Semua rilis](https://github.com/slirens/lesswrong-reader/releases)

![Contoh · Bahasa Inggris ke bahasa Indonesia](../docs/assets/compare-id.png)

*Contoh · Bahasa Inggris ke bahasa Indonesia · [Mode gelap](../docs/assets/contents-id.png) · [Coba contoh](https://slirens.github.io/lesswrong-reader/id/)*

## Pilih versi untuk perangkat Anda

| Perangkat | Langkah awal | Fitur dan ketersediaan |
| --- | --- | --- |
| Ponsel, tablet, atau ponsel lipat dengan Android 8 ke atas | [Instal APK](../docs/android.md) | Akses langsung ke situs LessWrong, artikel, komentar yang dapat diakses, markah, dan PDF berisi teks pada perangkat yang mendukungnya |
| PC Windows atau Surface | [Pilih x64 atau ARM64](../platforms/windows/README.md) | Tempel tautan artikel publik untuk membaca dan berpindah antarbagian |
| Peramban dengan server sendiri | [Jalankan dengan Node.js](../portable/README.md) | Baca artikel publik di komputer atau akses dari tablet melalui HTTPS |
| iPadOS 17 ke atas | [Proyek Xcode](../platforms/ipados/README.md) | Hanya kode sumber. Aplikasi iPad dengan tanda tangan digital belum dirilis |
| HarmonyOS NEXT | [Proyek DevEco Studio](../platforms/harmonyos/README.md) | Hanya kode sumber. Mode baca memerlukan versi web yang Anda jalankan sendiri melalui HTTPS |

APK Android v1.0.2 adalah versi debug. Pemasang Windows belum ditandatangani secara digital. Periksa [nilai SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). Pengujian pada perangkat ARM64 masih diperlukan.

## Coba baca satu artikel di Android

1. Buka artikel publik dan pilih **Terjemahkan ▾ → Teks asli** untuk membaca tanpa masuk.
2. Pilih bahasa Indonesia di **Bahasa tujuan**, lalu ketuk **Dwibahasa**. **Terjemahkan** menampilkan terjemahan saja. **Keluar dari mode baca** membawa Anda kembali ke situs.
3. Gunakan **Daftar isi dan komentar** untuk berpindah bagian. Ketuk dua kali untuk menyimpan artikel. Tekan lama dan seret ujung sorotan, lalu ketuk **Pilihan** untuk memproses kutipan.

Reader mengutamakan teks di sekitar bagian yang sedang Anda baca. Di Android, Reader juga dapat menerjemahkan judul artikel yang terlihat di layar, catatan kaki, teks tautan, dan balasan yang dapat diakses, termasuk yang masih terlipat. Filter dan navigasi antarhalaman tetap mengikuti situs LessWrong.

## Bahasa, kunci API, dan biaya

Android, Windows, dan versi web mendukung 11 pilihan bahasa di atas. Tombol utama dan bahasa tujuan awal mengikuti sistem. Pilihan Anda disimpan sampai Anda memilih **Ikuti sistem**. Beberapa panel masih berbahasa Mandarin.

- **Android** mendukung paket ChatGPT yang memenuhi syarat atau kunci API milik Anda untuk OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM, maupun layanan dengan API yang kompatibel. Anda bisa memilih model, menyesuaikan pengaturan penalaran yang tersedia, lalu melihat penggunaan token di perangkat ini berdasarkan laporan penyedia layanan.
- **Windows dan versi web** menggunakan API OpenAI. Di Windows, kunci yang Anda masukkan hanya berlaku hingga aplikasi ditutup. Untuk versi web, kunci disimpan di server Anda.
- **Penerjemahan bersifat opsional.** Saat Anda meminta terjemahan atau penjelasan, teks dikirim ke penyedia layanan pilihan Anda dan dapat dikenai biaya. Sebelum menerjemahkan dokumen sensitif, pastikan isinya boleh dibagikan. PDF hasil pemindaian tanpa lapisan teks hanya bisa dilihat.

[Panduan Android dan cara mengatasi masalah](../docs/android.md) · [Kompilasi dari kode sumber](../docs/android.md#build-from-source) · [Laporkan masalah](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Berkontribusi atau perbaiki terjemahan](../CONTRIBUTING.md)

## Proyek dan atribusi

LessWrong Reader adalah proyek sumber terbuka independen yang tidak berafiliasi dengan LessWrong atau penyedia layanan AI. Kode sumber tersedia di bawah [lisensi Apache 2.0](../LICENSE). Saat mendistribusikan ulang, pertahankan pemberitahuan hak cipta dan atribusi yang berlaku. Jika Anda menerbitkan fork, mohon sertakan tautan ke proyek asal [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Lihat [NOTICE](../NOTICE) untuk atribusi komponen pihak ketiga dan [lisensi fon](../app/src/main/assets/fonts) untuk ketentuan penggunaan fon.

[Cara memilih bahasa dokumentasi](README.md)
