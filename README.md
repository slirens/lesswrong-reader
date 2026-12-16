# LessWrong Reader

**English** · [简体中文](i18n/README.zh.md) · [日本語](i18n/README.ja.md) · [Español](i18n/README.es.md) · [Deutsch](i18n/README.de.md) · [Français](i18n/README.fr.md) · [Русский](i18n/README.ru.md) · [Português](i18n/README.pt.md) · [Bahasa Indonesia](i18n/README.id.md) · [한국어](i18n/README.ko.md) · [繁體中文](i18n/README.zh-TW.md)

**Read LessWrong in two languages, paragraph by paragraph.** Open an essay on Android, tap the arrow next to **Translate** and choose **Bilingual**. Follow a footnote, jump into the discussion or save a passage without copying the post into a chat.

[Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [Self-host the web reader](portable/README.md) · [All releases](https://github.com/slirens/lesswrong-reader/releases)

![Sample · English to Simplified Chinese](docs/assets/compare-en.png)

*Sample · English to Simplified Chinese · [Dark mode](docs/assets/contents-en.png) · [Try the example](https://slirens.github.io/lesswrong-reader/)*

## Choose your edition

| Device | Get started | What you can read |
| --- | --- | --- |
| Android 8+ · phone, tablet or foldable | [Install the APK](docs/android.md) | Live LessWrong site, posts, available comments, bookmarks and text PDFs on supported devices |
| Windows · PC or Surface | [Choose x64 or ARM64](platforms/windows/README.md) | Paste a public post link to read the article and navigate its sections |
| Browser · self-hosted | [Run with Node.js](portable/README.md) | Public posts on your computer or over HTTPS on a tablet |
| iPadOS 17+ | [Xcode project](platforms/ipados/README.md) | Source only. No signed iPad app published |
| HarmonyOS NEXT | [DevEco Studio project](platforms/harmonyos/README.md) | Source only. Reading mode uses your own HTTPS web reader |

Android v1.0.2 is a debug APK. Both Windows installers are unsigned. Verify the [SHA-256 hashes](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). ARM64 hardware testing is pending.

## Try a post on Android

1. Open a public post. Choose **Translate ▾ → Original** for a clean layout without signing in.
2. For the example above, choose **Target language → 简体中文**, then **Bilingual**. Tap **Translate** for the translation alone. **Exit reader** returns to the live page.
3. Use **Contents & comments** to jump. Double-tap article text to save the post, or press and hold, drag the selection handles and choose **Selection** to work on a passage.

The reader prioritizes the text near your current position. On Android it can also translate visible post titles, footnotes, link text and accessible replies, including collapsed ones. The site keeps control of its filters and pagination.

## Languages, keys and cost

Android, Windows and web support all 11 targets listed above. The main controls and default target follow your system. Picking a target saves it for future sessions. Choose **Follow system** to reset. Some secondary panels still use Chinese.

- **Android** accepts an eligible ChatGPT plan or your own API key for OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM or a compatible endpoint. You can choose a model and available reasoning settings, then review reported token usage on this device.
- **Windows and web** use the OpenAI API. The Windows key lasts for the session. A self-hosted server keeps its key on the host.
- **Translation is optional.** Translating or requesting an explanation sends text to your provider and can use paid quota. Check sensitive documents before translating. PDF scans without a text layer are view-only.

[Android guide and troubleshooting](docs/android.md) · [Build from source](docs/android.md#build-from-source) · [Report a problem](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribute or improve a translation](CONTRIBUTING.md)

## Project and attribution

LessWrong Reader is an independent open-source project unaffiliated with LessWrong or the AI providers. The code is licensed under [Apache 2.0](LICENSE). Retain applicable notices when redistributing it. If you publish a fork, please link back to [LessWrong Reader](https://github.com/slirens/lesswrong-reader). See [NOTICE](NOTICE) for third-party credits and [font licenses](app/src/main/assets/fonts).

[How the documentation languages were selected](i18n/README.md)
