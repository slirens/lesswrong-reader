# LessWrong Reader · 双语阅读器

[English](../README.md) · **简体中文** · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md) · [한국어](README.ko.md) · [繁體中文](README.zh-TW.md)

**在 LessWrong 打开一篇长文，选择「翻译 ▾ → 译文对照」，就能逐段对照原文。** 在 Android 上，看到拿不准的术语可以随时核对英文，读完脚注能回到原段，也能直接跳到评论里看作者和读者的讨论。全程不用把链接复制给聊天机器人。

[下载 Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-android-debug.apk) · [下载 Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-x64-setup.exe) · [下载 Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/LessWrong-Reader-v1.0.2-windows-arm64-setup.exe) · [自托管 Web 版](../portable/README.md#中文) · [全部版本](https://github.com/slirens/lesswrong-reader/releases)

![示例 · 英文原文与简体中文译文](../docs/assets/compare-zh.png)

*示例 · 英文原文与简体中文译文 · [深色模式](../docs/assets/contents-zh.png) · [试读示例](https://slirens.github.io/lesswrong-reader/zh/)*

## 选哪个版本

| 设备 | 安装与使用 | 阅读范围 |
| --- | --- | --- |
| Android 8.0 及以上的手机、平板和折叠屏 | [APK 安装说明](../docs/android.md#中文指南) | 官网首页、帖子、可读取的评论、文章与段落收藏。支持新版 PDF 框架的设备还能导入 PDF |
| Windows 电脑或 Surface | [选择 x64 或 ARM64](../platforms/windows/README.md#中文) | 粘贴公开帖子链接，按目录阅读正文或双语对照 |
| 浏览器 | [用 Node.js 自托管](../portable/README.md#中文) | 在电脑上阅读公开文章，或从平板通过 HTTPS 访问 |
| iPadOS 17 及以上 | [Xcode 工程](../platforms/ipados/README.md#中文) | 提供源码，暂无已签名的 iPad 安装包 |
| HarmonyOS NEXT | [DevEco Studio 工程](../platforms/harmonyos/README.md#中文) | 提供源码，阅读模式需连接自己部署的 HTTPS 服务 |

Android v1.0.2 为调试版 APK，两个 Windows 安装包均未签名。安装前请核对 [SHA-256 校验值](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.2/SHA256SUMS.txt)。ARM64 仍待真机验证。

## 在 Android 上试读第一篇

1. 打开公开帖子，点 **翻译 ▾ → 原文** 即可排版阅读，无需登录。
2. 点 **目标语言** 选简体中文，再点 **译文对照**。只看译文时直接点 **翻译**。点 **退出阅读模式** 回到原网页。
3. 点 **目录与评论** 跳转，双击正文收藏整篇。长按后拖动选区手柄，再点 **选中文字**，即可复制、翻译、解释或收藏所选片段。首次双击和首次打开收藏页各提示一次。

Reader 优先翻译你正在看的段落。Android 版还会翻译列表里可见的帖子标题、脚注、链接文字，以及能从原站读取的评论和折叠回复。翻页和筛选沿用 LessWrong 的操作。

## 翻译语言、账号与费用

Android、Windows 和 Web 支持上面列出的 11 种翻译选项。主要阅读按钮和初始翻译语言跟随系统。手动选择后会记住所选语言，选择 **跟随系统** 即可恢复默认。

- **Android** 可用符合条件的 ChatGPT 套餐，或自备 OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM 及兼容接口的 API 密钥。可按连接选择模型、调整支持的推理选项，并查看本机记录的 Token 用量。
- **Windows 和 Web** 使用 OpenAI API。Windows 只在本次运行中使用密钥，自托管版由服务端保管密钥。
- **翻译与解释会将相关文本发送给所选服务，可能消耗付费额度。** 翻译前请确认文档适合发送。没有文字层的扫描件可以按页查看，暂不支持 OCR。

[Android 操作与排错](../docs/android.md#中文指南) · [从源码构建](../docs/android.md#build-from-source) · [反馈问题](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [参与翻译和开发](../CONTRIBUTING.md#中文)

## 开源与署名

LessWrong Reader 是独立开源项目，与 LessWrong 及各 AI 服务商无隶属关系。代码使用 [Apache 2.0 许可证](../LICENSE)。再分发时请保留适用的声明。公开 fork 时也请附上[上游项目链接](https://github.com/slirens/lesswrong-reader)。第三方署名见 [NOTICE](../NOTICE) 和[字体授权](../app/src/main/assets/fonts)。

[文档语言的选择依据](README.md)
