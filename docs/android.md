# LessWrong Reader for Android

[中文指南](#中文指南) · [Download APK](https://github.com/slirens/lesswrong-reader/releases/latest) · [Build from source](#build-from-source) · [All platforms](../README.md)

**Try the original first.** Open a public LessWrong post and tap the arrow beside **翻译** → **原文排版**. You can read, follow footnotes and save the article without connecting an AI service. The app interface is primarily in Chinese. This guide uses the labels you’ll see on screen.

## Install and open a post

1. On the [release page](https://github.com/slirens/lesswrong-reader/releases/latest), open **Assets** and choose the file ending in `-android-debug.apk`. The v1.0.0 Android build is a debug APK. You can check the file’s SHA-256 against `SHA256SUMS.txt` on the release page.
2. On Android 8.0 or later, open the downloaded APK and follow the system installer. If prompted, allow installation from the app that opened the file. You can revoke that permission after installation.
3. Open **LessWrong 阅读器**. The live LessWrong homepage opens in the app. Pick a post, paste a link in the address bar or use **Share → LessWrong 阅读器** from another Android app.

The OPPO Pad 3 Pro has been tested on hardware. The view adapts to the window size on tablets, phones and foldables. Individual models and hinge placement in partially folded layouts still need testing.

## Choose how to read

| Goal | Tap |
| --- | --- |
| Read a clean copy in the original language | Arrow beside **翻译** → **原文排版** |
| Translate the current page | **翻译**. A gray button opens connection setup. |
| Change the target language | Arrow → **目标语言** → 简体中文, 繁體中文, English, 日本語 or 한국어. Selecting a language can start translation immediately. |
| Check a phrase against the original | Arrow → **原文与中文对照**. The language in this label changes with your choice. A wide landscape window shows columns. Narrow or portrait windows stack each pair of paragraphs. |
| Return to the live page | **退出阅读模式**, or Android Back after closing any open panel or footnote |

The homepage, lists and interactive pages keep the site's own pagination and filters. Reader translates text in place, starting with visible post titles. Open a supported post to carry your reading mode into the article.

## Navigate and save

Tap the upper-left sidebar icon or swipe right from just inside the left edge. **LessWrong 站点** opens site sections. Tap a section name to visit it or its arrow to expand it. **Reader 工具** contains your reading history, bookmarks, settings, models and PDF library.

| While reading | What happens |
| --- | --- |
| Tap **目录与评论** or the progress indicator | Jump to a section or the discussion. Tap outside to close without moving. At a narrow split-screen width such as 560 dp, the outline drops down across the window. |
| Tap a footnote, then **收起 · 返回原段** | Return to the reference in the article. |
| Double-tap ordinary article text | Save the whole post. Tap **撤销** to undo. Links, images, code, tables and comments don’t trigger this gesture. **收藏本文** in the sidebar also works. |
| Press and hold a paragraph | Choose **收藏这段** to save a passage, **翻译本段** to translate or **解释这段** to ask for an explanation. |
| Open **我的收藏** or **阅读记录** | Revisit a bookmark or resume from a saved reading position. |
| Open **阅读设置** | Change type size, line spacing and appearance, or opt into automatic translation for posts. |

## Connect a translation service

Tap **翻译** or the top row of the sidebar. If you already have a connection, choose **添加连接** to add another.

- **使用 ChatGPT 套餐** uses an eligible ChatGPT account’s allowance. Complete the official authorization in the browser tab. Reader can resume the translation that prompted sign-in if you stay on the same page.
- **使用 API 密钥** accepts OpenAI, Gemini, Claude, DeepSeek, Kimi, GLM or an OpenAI-compatible HTTPS Chat Completions endpoint. Gemini and Claude use keys in this build. For Kimi and GLM, choose the region that issued your key. API usage is billed to the provider project separately from ChatGPT plan usage.

Check the receiving domain **before** entering a key. Tap **检查连接** to request the model list. Choose **确认并翻译** to start, **设为当前连接** from settings, or **仅添加** to keep the current service. New keys last for the current app process unless you select **在本机加密保存密钥**.

Under **翻译模型**, choose a model for this connection. **推理强度** lists the reasoning options Reader supports for that model. Some models offer only the default. Seeing a model in the list does not guarantee permission to use it. Switching connections from settings stops the old work. Completed text stays visible and you can choose **继续翻译**.

Tap the **Token** row below the account for this device’s monthly usage by model. Requests without complete token counts are marked separately. For billing and remaining quota, check the provider.

## What gets translated and stored

- **Web pages.** Once connected, Reader may fetch a public post in advance for reuse within 90 seconds. This uses network data. Prefetch alone sends no article text to the model.
- **Translation and explanations.** The selected provider receives text and relevant context, which can include the article title. Full translation can include headings, table cells, footnotes, link labels and accessible comments, even collapsed replies. An open footnote or visible reply gets priority. Code and formulas stay in their original form. Private or unavailable content may be missing.
- **Speed.** Reader can stream the first paragraph while processing the rest, with up to four batches in parallel on long posts. Reopening the same post with unchanged settings can reuse work in progress. A slow batch or possible omission can trigger a suggestion. You decide whether to switch models.
- **On device.** Reading positions, bookmarks, preferences, recent article content, cached translations and usage records can remain locally. Saved API keys and ChatGPT credentials use Android Keystore-backed encryption. Removing a connection under **管理** leaves previous translations and usage records on the device.

## Read a PDF

Open **Reader 工具 → PDF 文库 → 选择 PDF**. Reader extracts and stores selectable text locally. Import alone sends no text to the translation service. Translating or explaining a passage sends the relevant text to your provider. For a password-protected PDF, enter its opening password when prompted. The password is temporary.

PDF import requires Android 15 or later, or a device with Android SDK 30+ and Android S extension 13+. The limits are 50 MiB and 300 pages per file. Very dense documents may also need splitting. Scans without selectable text can be saved locally for page-by-page viewing. OCR is unavailable.

## Quick fixes

| Symptom | Try this |
| --- | --- |
| ChatGPT authorization stays on `127.0.0.1` | After confirming on the official page, tap the authorization tab’s checkmark **检查连接** if available. If the attempt expires, return to Reader and reconnect. Use a default browser that supports Android Custom Tabs. Keep the full callback URL private. |
| A model fails or the list is empty | Check the account, region, quota and model permission. For GLM or a compatible endpoint, try **更多设置 → 模型 ID** if the catalog is unavailable. |
| One paragraph is incomplete | Tap **重试本段** on the affected paragraph. For a network error or rate limit, wait and select **继续翻译**. |
| The PDF importer is unavailable | Check Android and Google Play system updates. The device may lack the required PDF framework even when the APK installs. |

## 中文指南

[下载 Android APK](https://github.com/slirens/lesswrong-reader/releases/latest) · [本地构建](#build-from-source) · [其他平台](../README.md)

**先试读一篇原文。** 打开 LessWrong 公开帖子，点「翻译」旁的下拉箭头，选「原文排版」。阅读、查看脚注和收藏文章都无需连接 AI 服务。

### 安装与打开文章

1. 在发布页展开 **Assets**，选择以 `-android-debug.apk` 结尾的文件。Android v1.0.0 提供调试版 APK，可用同页的 `SHA256SUMS.txt` 核对文件。
2. 在 Android 8.0 或以上设备打开 APK，按系统提示安装。如果系统要求允许当前来源安装应用，可在安装后收回该权限。
3. 启动「LessWrong 阅读器」即可看到官网首页。直接点帖子，在地址栏粘贴链接，或在其他应用选择「分享 → LessWrong 阅读器」。

已在 OPPO Pad 3 Pro 真机上验证。界面会随平板、手机和折叠屏的可用宽度调整。其他机型仍需逐一验证，半折叠时尚未专门避让铰链。

### 阅读与导航

| 想做什么 | 操作 |
| --- | --- |
| 翻译当前页 | 点「翻译」。按钮为灰色时，点击即可配置服务。 |
| 更换语言 | 下拉箭头 →「目标语言」，可选简体中文、繁體中文、English、日本語、한국어。选定后可能立即开始翻译。 |
| 对照原文 | 下拉箭头 →「原文与中文对照」。选项名称随目标语言变化。宽横屏左右对照，竖屏及窄分屏按段上下对照。 |
| 回到原网页 | 点「退出阅读模式」。也可先收起浮层或脚注，再用 Android 返回手势。 |
| 跳转章节、讨论或脚注 | 点「目录与评论」或进度条。点面板外可原地收起。560 dp 窄分屏下目录从工具栏下方全宽展开。查看脚注后点「收起 · 返回原段」。 |
| 收藏文章 | 双击正文文字，或在左侧栏点「收藏本文」。底部提示可「撤销」。链接、图片、代码、表格和评论区不触发双击收藏。 |
| 只处理一段 | 长按段落，选「收藏这段」「翻译本段」或「解释这段」。 |

首页、列表和互动页直接在原网页翻译，优先处理可见的帖子标题。分页和筛选仍由 LessWrong 提供。打开支持的站内帖子会沿用当前阅读方式。

点左上角侧栏图标，或从屏幕左边缘稍靠内的位置向右滑。**LessWrong 站点**列出网站栏目，点名称进入，点箭头展开子项。**Reader 工具**中可从「我的收藏」「阅读记录」接着读，在「阅读设置」调整字号、行距、外观或开启帖子自动翻译。

### 连接翻译服务

点「翻译」或侧栏顶部的账号行。已有连接时，点「添加连接」。

- **使用 ChatGPT 套餐**。符合条件的账号可在浏览器的官方授权页确认，使用套餐额度。从翻译发起授权时，留在当前页即可在连接成功后续译。
- **使用 API 密钥**。支持 OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM，以及兼容 OpenAI Chat Completions 的 HTTPS 接口。此版本通过 API 密钥连接 Gemini 和 Claude。Kimi、GLM 需选与密钥匹配的国内或国际站点。API 费用由对应项目承担，与 ChatGPT 套餐分开。

输入密钥前先核对接收域名。点「检查连接」读取模型列表，按需选「确认并翻译」「设为当前连接」或「仅添加」。新密钥默认仅在本次应用进程内有效，勾选「在本机加密保存密钥」后才会持久保存。

「翻译模型」按连接记住模型选择，「推理强度」随模型变化，部分模型只有默认档。目录列出的模型仍需相应调用权限。从设置切换服务时，旧任务会停止，已完成的译文仍可阅读，点「继续翻译」即可使用新服务。

点账号下方的 **Token** 行，查看本机当前连接的月度用量和各模型明细。未报告完整用量的请求会单独标出。实际账单和剩余额度请以服务商为准。

### 翻译范围与本机数据

- 连接服务后，Reader 可能提前读取公开帖正文，供 90 秒内进入阅读模式时复用。预读会消耗网络流量，预读本身不会把正文发给模型。
- 翻译或解释时，当前服务会收到相关文字及文章标题等上下文。全文翻译可覆盖标题、章节、表格文字、脚注、链接文字和可读取的评论，包括折叠回复。当前可见的回复和已打开的脚注优先。代码与公式保留原样，私密或未能提取的内容可能缺失。
- 首段可边生成边读，长文最多同时处理四批。使用相同设置快速重开文章可复用进行中的任务。等待过久或疑似漏译时，Reader 会给出建议，是否切换模型由你决定。
- 阅读位置、收藏、设置、近期文章、缓存译文和用量记录可保存在本机。持久保存的 API 密钥和 ChatGPT 凭据通过 Android Keystore 支持的加密机制保护。在「管理」里移除连接后，已有译文和历史用量仍会保留。

### PDF 文库

进入「Reader 工具 → PDF 文库 → 选择 PDF」。可选取的文字在本机提取和保存。单纯导入不会发送文字，翻译或解释时才会将相关文字发送到当前服务。加密 PDF 按提示输入打开密码，密码仅临时使用。

导入需要 Android 15 及以上，或 Android SDK 30 及以上且 Android S 扩展版本达到 13 的设备。单个文件最多 50 MiB、300 页，文字过多时也需要拆分。扫描件可保存到本机逐页看原图，暂不提供 OCR 文字识别。

### 常见问题

| 遇到的情况 | 可以尝试 |
| --- | --- |
| ChatGPT 授权停在 `127.0.0.1` | 在官方页面确认后，若授权窗口工具栏显示勾号「检查连接」，点一次。超时后回 Reader 重新连接。默认浏览器需支持 Android 自定义标签页。请勿公开完整回调地址。 |
| 无法使用模型或列表为空 | 核对账号、地区、额度和模型权限。GLM 或兼容接口的目录不可用时，可在「更多设置 → 模型 ID」手动填写。 |
| 个别段落没译完 | 在原段点「重试本段」。如遇断网或限流，稍后点「继续翻译」。 |
| 无法导入 PDF | 检查 Android 和 Google Play 系统更新。能安装 APK 的设备仍可能缺少新版 PDF 框架。 |

## Build from source

Use JDK 17 and Android SDK 35. Run from the repository root. On Windows x64, the setup script installs the toolchain under `.toolchain`. Review any SDK license prompts during setup.

本地构建需要 JDK 17 和 Android SDK 35。从仓库根目录运行。Windows x64 下，以下脚本会将工具链放入 `.toolchain`，安装时请阅读 SDK 许可提示。

```powershell
pwsh -NoProfile -File .\setup-android-tools.ps1
pwsh -NoProfile -File .\build.ps1 assembleDebug
```

With an existing toolchain, use the Gradle wrapper. 已配置工具链时可直接使用 Gradle Wrapper。

```sh
./gradlew assembleDebug
```

Gradle downloads dependencies on the first build. Add `--offline` after caching them. 首次构建需联网下载依赖，缓存完整后可加 `--offline`。

**APK** · `app/build/outputs/apk/debug/app-debug.apk`

[Android source / 原生层](../app/src/main/java/com/lesswrongreader) · [Reading UI / 阅读界面](../app/src/main/assets) · [Project home / 项目首页](../README.md)
