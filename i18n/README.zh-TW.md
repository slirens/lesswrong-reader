# LessWrong Reader · 雙語閱讀器

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · **繁體中文**

**在 Android 上開啟一篇 LessWrong 文章，選「翻譯 ▾ → 譯文對照」，就能逐段對照英文原文與繁體中文譯文。** 碰到不熟悉的術語，可以隨時核對原文。看完註腳能回到剛才的段落，也能直接跳到留言區看大家的討論，省去把連結貼到聊天視窗的步驟。

[下載 Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [下載 Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [下載 Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [自架網頁版](../portable/README.md#中文) · [所有版本](https://github.com/slirens/lesswrong-reader/releases)

![Android 橫向雙欄閱讀畫面，左側是英文原文 A better question，右側是繁體中文譯文〈換個問法〉](../docs/assets/compare-zh-TW.png)

*以範例文章呈現的閱讀畫面。[查看窄螢幕深色模式下的目錄](../docs/assets/contents-zh-TW.png)*

## 選擇適合的版本

| 裝置 | 安裝與使用 | 閱讀功能 |
| --- | --- | --- |
| Android 8.0 以上的手機、平板與摺疊手機 | [APK 安裝說明](../docs/android.md#中文指南) | 瀏覽 LessWrong 首頁、文章與可讀取的留言，收藏文章和段落。支援新版 PDF 框架的裝置還能匯入 PDF |
| Windows 電腦或 Surface | [選擇 x64 或 ARM64](../platforms/windows/README.md#中文) | 貼上公開文章的連結，從目錄跳到想讀的章節，對照原文與譯文 |
| 瀏覽器 | [用 Node.js 自行架設](../portable/README.md#中文) | 在電腦上閱讀公開文章，或從平板透過 HTTPS 連線 |
| iPadOS 17 以上 | [Xcode 專案](../platforms/ipados/README.md#中文) | 提供原始碼，目前沒有已簽署的 iPad 安裝檔 |
| HarmonyOS NEXT | [DevEco Studio 專案](../platforms/harmonyos/README.md#中文) | 提供原始碼，閱讀模式需連上自行架設的 HTTPS 服務 |

v1.0.2 的 Android 版提供**偵錯版 APK**，兩個 Windows 安裝檔均**未經數位簽署**。安裝前請比對 [SHA-256 雜湊值](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt)。Windows ARM64 版仍待實機驗證。

## 在 Android 上試讀第一篇文章

1. **先讀原文。** 從首頁開啟文章，或從其他應用程式把連結分享給 Reader。點「翻譯」旁的箭頭，選「原文」，不用登入 AI 帳號就能閱讀。
2. **切換成繁體中文。** 選「翻譯 ▾ → 目標語言 → 繁體中文」，首次翻譯時依提示連接服務。直接點「翻譯」即可單看譯文。選「翻譯 ▾ → 譯文對照」，橫向寬螢幕會並排顯示兩欄，直向或窄視窗則會把譯文放在每段原文下方。
3. **接著看討論。** 點「目錄與留言」跳到指定章節或留言區。點「退出閱讀模式」就能回到同一篇文章的網頁。
4. **收藏整篇文章。** 在內文輕點兩下即可收藏，誤觸時可點「復原」。第一次輕點兩下，以及第一次從側邊欄開啟「收藏」時，各會短暫顯示一次操作提示。

只想留下幾句話時，長按內文中的字詞，再拖曳兩端的控制點調整範圍。選「選取文字」或「整段」後，就能「複製」、「分享」、「翻譯」、「解釋」或「收藏」。

Reader 優先翻譯你正在看的段落。Android 版也能翻譯清單上可見的文章標題、註腳、連結文字，以及能從原站讀取的留言和已收合的回覆。翻頁與篩選沿用 LessWrong 原有的操作方式。

## 翻譯語言、帳號與費用

Android、Windows 與網頁版支援 **11 種目標語言**，包括繁體中文、簡體中文、英文、日文、韓文、西班牙文、德文、法文、俄文、葡萄牙文及印尼文。

目標語言預設跟隨系統，若系統語言不在支援清單內，則使用英文。手動選擇後，下次開啟仍會沿用你的選擇。選「跟隨系統」即可回到預設值。Android 的按鈕和選單會維持系統語言。用量、閱讀設定與 PDF 匯入等畫面仍有部分簡體中文。

- **Android** 可使用符合資格的 ChatGPT 方案，或自行提供 OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM 或相容於 OpenAI 的服務所核發的 API 金鑰。你可以選擇該服務提供的模型、調整模型支援的推理選項，並查看本機記錄的 Token 用量。
- **Windows 與網頁版** 使用 OpenAI API。Windows 版只在程式執行期間保留金鑰，自架網頁版則由伺服器保管金鑰。
- **要求翻譯或解釋時，相關文字會傳送給所選的服務，可能產生費用。** 請先確認文件內容適合傳送。沒有文字層的掃描檔可逐頁瀏覽，目前尚未支援光學字元辨識（OCR）。

[Android 操作與疑難排解](../docs/android.md#中文指南) · [從原始碼建置](../docs/android.md#build-from-source) · [回報問題](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [參與翻譯和開發](../CONTRIBUTING.md#中文)

## 開放原始碼與出處標示

LessWrong Reader 是獨立的開放原始碼專案，與 LessWrong 及各 AI 服務供應商均無隸屬關係。程式碼採用 [Apache 2.0 授權條款](../LICENSE)。再散布時請保留適用的聲明。公開 fork 時也請附上[原始專案連結](https://github.com/slirens/lesswrong-reader)。第三方著作的出處見 [NOTICE](../NOTICE) 與[字型授權](../app/src/main/assets/fonts)。

[說明文件的語言選擇依據](README.md)
