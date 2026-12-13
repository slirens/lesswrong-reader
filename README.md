# LessWrong Reader

**English** · [简体中文](i18n/README.zh.md) · [日本語](i18n/README.ja.md) · [Español](i18n/README.es.md) · [Deutsch](i18n/README.de.md) · [Français](i18n/README.fr.md) · [Русский](i18n/README.ru.md) · [Português](i18n/README.pt.md) · [Bahasa Indonesia](i18n/README.id.md)

**Read LessWrong in two languages, paragraph by paragraph.** Open an essay in the Android app, tap **翻译** and check the translation against the original as you read. Follow a footnote, jump into the discussion or save a passage without copying the post into a chat.

[Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [Self-host the web reader](portable/README.md) · [All releases](https://github.com/slirens/lesswrong-reader/releases)

![Android reading view showing the English sample essay “Why Agents Fail Silently” beside its Chinese translation](docs/assets/compare.png)

*Android layout preview with the bundled sample. [See the outline in dark mode](docs/assets/contents.png).*

## Choose your edition

| Device | Get started | What you can read |
| --- | --- | --- |
| Android 8+ · phone, tablet or foldable | [Install the APK](docs/android.md) | Live LessWrong site, posts, available comments, bookmarks and text PDFs on supported devices |
| Windows · PC or Surface | [Choose x64 or ARM64](platforms/windows/README.md) | Paste a public post link to read the article and navigate its sections |
| Browser · self-hosted | [Run with Node.js](portable/README.md) | Public posts on your computer or over HTTPS on a tablet |
| iPadOS 17+ | [Xcode project](platforms/ipados/README.md) | Source only. No signed iPad app published |
| HarmonyOS NEXT | [DevEco Studio project](platforms/harmonyos/README.md) | Source only. Reading mode uses your own HTTPS web reader |

Android v1.0.0 is a **debug APK**. The two Windows v1.0.1 installers are **unsigned**. Check the [SHA-256 hashes](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt) before installing. Android was tested on an OPPO Pad 3 Pro. The Windows x64 build was smoke-tested. ARM64 hardware testing is still pending.

## Try a post on Android

1. **Start with the original.** Open a post from the homepage or share a link to Reader. Tap the arrow beside **翻译** → **原文排版** for a clean reading view. No AI account is needed for the original.
2. **Compare the wording.** Choose **目标语言** (target language) and a translation service. Select **原文与中文对照** for English and Chinese. The label follows your language choice. Wide landscape windows show columns. Narrow windows keep each translation under its paragraph.
3. **Follow the discussion.** Tap **目录与评论** for sections and replies. Double-tap article text to save the post or hold a paragraph to save just that passage. **退出阅读模式** returns to the live page.

The reader prioritizes the text near your current position. On Android it can also translate visible post titles, footnotes, link text and accessible replies, including collapsed ones. The site keeps control of its filters and pagination.

## Languages, keys and cost

**The interface is mainly in Chinese.** The nine guides above cover the same app. Android offers Simplified Chinese, Traditional Chinese, English, Japanese and Korean as translation targets. Windows and the web edition offer both Chinese scripts and Japanese.

- **Android** accepts an eligible ChatGPT plan or your own API key for OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM or a compatible endpoint. You can choose a model and available reasoning settings, then review reported token usage on this device.
- **Windows and web** use the OpenAI API. The Windows key lasts for the session. A self-hosted server keeps its key on the host.
- **Translation is optional.** Translating or requesting an explanation sends text to your provider and can use paid quota. Check sensitive documents before translating. PDF scans without a text layer are view-only.

[Android guide and troubleshooting](docs/android.md) · [Build from source](docs/android.md#build-from-source) · [Report a problem](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [Contribute or improve a translation](CONTRIBUTING.md)

## Project and attribution

LessWrong Reader is an independent open-source project unaffiliated with LessWrong or the AI providers. The code is licensed under [Apache 2.0](LICENSE). Retain applicable notices when redistributing it. If you publish a fork, please link back to [LessWrong Reader](https://github.com/slirens/lesswrong-reader). See [NOTICE](NOTICE) for third-party credits and [font licenses](app/src/main/assets/fonts).

[How the documentation languages were selected](i18n/README.md)
