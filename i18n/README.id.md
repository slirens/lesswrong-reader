# LessWrong Reader · Baca artikel beserta terjemahannya

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · **Bahasa Indonesia**

**Baca LessWrong dalam dua bahasa dan bandingkan terjemahan dengan teks asli, paragraf demi paragraf.** Buka artikel di aplikasi Android, lalu ketuk **翻译** (Terjemahkan). Anda bisa melihat catatan kaki, mengikuti diskusi, atau menyimpan kutipan tanpa perlu menyalin artikel ke ruang obrolan.

[APK Android](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Jalankan versi web di server sendiri](../portable/README.md) · [Semua rilis](https://github.com/slirens/lesswrong-reader/releases)

![Tampilan baca di Android dengan artikel contoh berbahasa Inggris “Why Agents Fail Silently” berdampingan dengan terjemahannya dalam bahasa Mandarin](../docs/assets/compare.png)

*Pratinjau tampilan Android dengan artikel contoh bawaan. [Lihat daftar isi dalam mode gelap](../docs/assets/contents.png).*

## Pilih versi untuk perangkat Anda

| Perangkat | Langkah awal | Fitur dan ketersediaan |
| --- | --- | --- |
| Ponsel, tablet, atau ponsel lipat dengan Android 8 ke atas | [Instal APK](../docs/android.md) | Akses langsung ke situs LessWrong, artikel, komentar yang dapat diakses, markah, dan PDF berisi teks pada perangkat yang mendukungnya |
| PC Windows atau Surface | [Pilih x64 atau ARM64](../platforms/windows/README.md) | Tempel tautan artikel publik untuk membaca dan berpindah antarbagian |
| Peramban dengan server sendiri | [Jalankan dengan Node.js](../portable/README.md) | Baca artikel publik di komputer atau akses dari tablet melalui HTTPS |
| iPadOS 17 ke atas | [Proyek Xcode](../platforms/ipados/README.md) | Hanya kode sumber. Aplikasi iPad dengan tanda tangan digital belum dirilis |
| HarmonyOS NEXT | [Proyek DevEco Studio](../platforms/harmonyos/README.md) | Hanya kode sumber. Mode baca memerlukan versi web yang Anda jalankan sendiri melalui HTTPS |

Android v1.0.0 tersedia sebagai **APK debug**. Kedua berkas instalasi Windows v1.0.1 **belum memiliki tanda tangan digital**. Cocokkan [nilai SHA-256](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt) sebelum menginstal. Versi Android telah diuji pada OPPO Pad 3 Pro. Fungsi dasar versi Windows x64 juga telah diuji. Versi ARM64 belum diuji pada perangkat fisik.

## Coba baca satu artikel di Android

1. **Mulai dengan teks asli.** Buka artikel dari beranda atau bagikan tautan ke Reader. Ketuk panah di samping **翻译**, lalu pilih **原文排版** untuk membaca teks asli dalam tata letak yang lebih sederhana. Anda tidak memerlukan akun layanan AI untuk membaca teks asli.
2. **Bandingkan terjemahan dengan teks asli.** Pilih **目标语言** (bahasa tujuan) dan layanan penerjemahan. Untuk membaca teks asli berbahasa Inggris beserta terjemahan dalam bahasa Mandarin, pilih **原文与中文对照**. Nama bahasa pada tombol mengikuti pilihan Anda. Pada layar lebar dalam orientasi lanskap, kedua teks tampil berdampingan. Di jendela sempit, terjemahan muncul di bawah setiap paragraf.
3. **Ikuti diskusi.** Ketuk **目录与评论** (Daftar isi dan komentar) untuk langsung menuju bagian artikel atau balasan. Ketuk teks dua kali untuk menyimpan seluruh artikel, atau tekan lama satu paragraf untuk menyimpan bagian itu saja. Ketuk **退出阅读模式** (Keluar dari mode baca) untuk kembali ke halaman asli di situs LessWrong.

Reader mengutamakan teks di sekitar bagian yang sedang Anda baca. Di Android, Reader juga dapat menerjemahkan judul artikel yang terlihat di layar, catatan kaki, teks tautan, dan balasan yang dapat diakses, termasuk yang masih terlipat. Filter dan navigasi antarhalaman tetap mengikuti situs LessWrong.

## Bahasa, kunci API, dan biaya

**Antarmuka aplikasi sebagian besar menggunakan bahasa Mandarin.** Kesembilan panduan di atas membahas aplikasi yang sama. Di Android, Anda bisa menerjemahkan teks ke bahasa Mandarin dengan aksara sederhana atau tradisional, bahasa Inggris, Jepang, dan Korea. Windows dan versi web mendukung kedua jenis aksara Mandarin serta bahasa Jepang. Bahasa Indonesia belum tersedia sebagai bahasa tujuan terjemahan.

- **Android** mendukung paket ChatGPT yang memenuhi syarat atau kunci API milik Anda untuk OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM, maupun layanan dengan API yang kompatibel. Anda bisa memilih model, menyesuaikan pengaturan penalaran yang tersedia, lalu melihat penggunaan token di perangkat ini berdasarkan laporan penyedia layanan.
- **Windows dan versi web** menggunakan API OpenAI. Di Windows, kunci yang Anda masukkan hanya berlaku hingga aplikasi ditutup. Untuk versi web, kunci disimpan di server Anda.
- **Penerjemahan bersifat opsional.** Saat Anda meminta terjemahan atau penjelasan, teks dikirim ke penyedia layanan pilihan Anda dan dapat dikenai biaya. Sebelum menerjemahkan dokumen sensitif, pastikan isinya boleh dibagikan. PDF hasil pemindaian tanpa lapisan teks hanya bisa dilihat.

[Panduan Android dan cara mengatasi masalah](../docs/android.md) · [Kompilasi dari kode sumber](../docs/android.md#build-from-source) · [Laporkan masalah](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Berkontribusi atau perbaiki terjemahan](../CONTRIBUTING.md)

## Proyek dan atribusi

LessWrong Reader adalah proyek sumber terbuka independen yang tidak berafiliasi dengan LessWrong atau penyedia layanan AI. Kode sumber tersedia di bawah [lisensi Apache 2.0](../LICENSE). Saat mendistribusikan ulang, pertahankan pemberitahuan hak cipta dan atribusi yang berlaku. Jika Anda menerbitkan fork, mohon sertakan tautan ke proyek asal [LessWrong Reader](https://github.com/slirens/lesswrong-reader). Lihat [NOTICE](../NOTICE) untuk atribusi komponen pihak ketiga dan [lisensi fon](../app/src/main/assets/fonts) untuk ketentuan penggunaan fon.

[Cara memilih bahasa dokumentasi](README.md)
