# LessWrong Reader for Windows

[All platforms](../../README.md) · [中文](#中文) · [Release notes](https://github.com/slirens/lesswrong-reader/releases/tag/v1.0.2)

Read a public LessWrong post in a desktop window, jump between headings and compare paragraphs in two columns. The installer includes the reader and its local server. You can read the original without an API key or a separate Node.js installation.

## Choose an installer

Check **Settings → System → About → System type**, especially on a Microsoft Surface. Use the architecture shown there.

| Processor | Windows v1.0.2 |
| --- | --- |
| Intel or AMD x64 | [Download x64 installer](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) |
| ARM64, including Snapdragon | [Download ARM64 installer](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) |

The installers default to the current user and have no Authenticode signature. Windows may show an unknown publisher. Before running the file, compare its SHA-256 with the matching entry in [SHA256SUMS.txt](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt). Run this in PowerShell in the download folder. Stop if the values differ.

```powershell
Get-FileHash -Algorithm SHA256 -Path .\LessWrong-Reader-v1.0.2-windows-*-setup.exe
```

## Read your first post

The controls and default target language follow the Windows language preference, falling back to English. Both support English, Simplified Chinese, Traditional Chinese, Japanese, Korean, Spanish, German, French, Russian, Portuguese and Indonesian.

1. Copy a public post URL from [LessWrong](https://www.lesswrong.com/allPosts). Paste the `https://www.lesswrong.com/posts/…` link into **Post URL** and select **Open post**.
2. For translation, open **Translation settings**. Enter your OpenAI API key and a Responses API model ID available to your project. Choose **Save**.
3. Choose a **Target language** and select **Translate**. Reader remembers your choice across restarts until you select **Follow system**. This leaves the controls in your Windows language.
4. Switch between **Original**, **Translation** and **Bilingual**. Widen the window for two columns.

Translation sends text to OpenAI and uses your API project's quota. A key entered in the app lasts only for the current session. Save a blank key to disable translation. If a model request fails, re-enter the key when changing the model. The desktop reader covers titles and article text. [Android](../../README.md) also supports comment translation, PDFs and additional providers.

## Build from source

From the repository root on Windows, with Node.js 22.12+ and npm, run the command for each architecture you need. The first build downloads Electron and NSIS.

```powershell
cd platforms/windows
npm ci
npm run build:x64 -- --publish never
npm run build:arm64 -- --publish never
```

Output folders are `build/windows-x64` and `build/windows-arm64` at the repository root.

## 中文

[返回项目首页](../../README.md) · [v1.0.2 发布说明](https://github.com/slirens/lesswrong-reader/releases/tag/v1.0.2)

Windows 版把 LessWrong 公开文章整理成可按章节跳转的阅读页。安装包已包含本地服务，阅读原文无需 API 密钥，也无需单独安装 Node.js。

### 下载和安装

在 Windows「设置 → 系统 → 系统信息」查看「系统类型」。Surface 有不同处理器版本，请按系统显示的架构选择。

| 处理器 | Windows v1.0.2 |
| --- | --- |
| Intel 或 AMD x64 | [下载 x64 安装包](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) |
| ARM64，包括骁龙 | [下载 ARM64 安装包](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) |

安装程序默认安装到当前用户。两个安装包均未进行 Authenticode 签名，Windows 可能提示发布者未知。请在下载目录中打开 PowerShell，运行以下命令。将对应文件的 SHA-256 与 [SHA256SUMS.txt](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt) 逐一比对，若不一致请停止安装。

```powershell
Get-FileHash -Algorithm SHA256 -Path .\LessWrong-Reader-v1.0.2-windows-*-setup.exe
```

### 阅读第一篇文章

界面和默认翻译语言跟随 Windows 的首选语言，未匹配时使用英语。两者都支持英语、简体中文、繁体中文、日语、韩语、西班牙语、德语、法语、俄语、葡萄牙语和印度尼西亚语。

1. 从 [LessWrong](https://www.lesswrong.com/allPosts) 复制以 `https://www.lesswrong.com/posts/` 开头的公开帖子链接，粘贴到「文章网址」，点「打开文章」。
2. 需要翻译时，点「翻译设置」，填入个人 OpenAI API 密钥和该项目有权限使用的 Responses API 模型 ID，再点「保存」。
3. 选择「目标语言」，点「翻译」。应用重启后仍会沿用所选语言，直到改回「跟随系统」。切换目标语言不影响界面语言。
4. 随时切换「原文」「译文」或「对照」。拉宽窗口即可左右对照。

翻译时，文章文本会发给 OpenAI，消耗该 API 项目的额度。在应用中输入的密钥只在本次运行中有效。留空并保存会关闭翻译，因此更换模型时请同时重新输入密钥。Windows 版处理标题与正文，评论翻译、PDF 文库和更多翻译服务见 [Android 版](../../README.md)。

### 从源码构建

在 Windows 上安装 Node.js 22.12 及以上版本和 npm，从仓库根目录执行[构建命令](#build-from-source)，按需选择 x64 或 ARM64。首次构建会下载 Electron 和 NSIS，安装包输出至仓库根目录的 `build/windows-x64` 或 `build/windows-arm64`。
