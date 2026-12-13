# LessWrong Reader · 双语阅读器

[English](../README.md) · **简体中文** · [日本語](README.ja.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Русский](README.ru.md) · [Português](README.pt.md) · [Bahasa Indonesia](README.id.md)

**在 LessWrong 打开一篇长文，点一下「翻译」，就能逐段对照原文。** 在 Android 上，看到拿不准的术语可以随时核对英文，读完脚注能回到原段，也能直接跳到评论里看作者和读者的讨论。全程不用把链接复制给聊天机器人。

[下载 Android APK](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.0-android-debug.apk) · [下载 Windows x64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-x64-setup.exe) · [下载 Windows ARM64](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/LessWrong-Reader-v1.0.1-windows-arm64-setup.exe) · [自托管 Web 版](../portable/README.md#中文) · [全部版本](https://github.com/slirens/lesswrong-reader/releases)

![Android 横屏双栏阅读示例，左侧为英文原文 Why Agents Fail Silently，右侧为中文译文《为何智能体会静默失效》](../docs/assets/compare.png)

*使用应用内置样文渲染的阅读界面。[查看深色模式下的窄屏目录](../docs/assets/contents.png)。*

## 选哪个版本

| 设备 | 安装与使用 | 阅读范围 |
| --- | --- | --- |
| Android 8.0 及以上的手机、平板和折叠屏 | [APK 安装说明](../docs/android.md#中文指南) | 官网首页、帖子、可读取的评论、文章与段落收藏。支持新版 PDF 框架的设备还能导入 PDF |
| Windows 电脑或 Surface | [选择 x64 或 ARM64](../platforms/windows/README.md#中文) | 粘贴公开帖子链接，按目录阅读正文或双语对照 |
| 浏览器 | [用 Node.js 自托管](../portable/README.md#中文) | 在电脑上阅读公开文章，或从平板通过 HTTPS 访问 |
| iPadOS 17 及以上 | [Xcode 工程](../platforms/ipados/README.md#中文) | 提供源码，暂无已签名的 iPad 安装包 |
| HarmonyOS NEXT | [DevEco Studio 工程](../platforms/harmonyos/README.md#中文) | 提供源码，阅读模式需连接自己部署的 HTTPS 服务 |

Android v1.0.0 提供**调试版 APK**，Windows v1.0.1 的两个安装包均**未签名**。安装前请核对 [SHA-256 校验值](https://github.com/slirens/lesswrong-reader/releases/download/v1.0.1/SHA256SUMS.txt)。Android 已在 OPPO Pad 3 Pro 上实测，Windows x64 已验证启动与公共文章读取，ARM64 仍待真机验证。

## 在 Android 上试读第一篇

1. **先读原文。** 从首页点进帖子，或在其他应用把链接分享给 Reader。点「翻译」旁的下拉箭头，选「原文排版」，无需登录 AI 账号。
2. **逐段对照。** 在「目标语言」里选简体中文，再选「原文与中文对照」。首次翻译按提示连接服务。宽屏横向显示两栏，竖屏或窄分屏把译文放在对应段落下方。
3. **看讨论，留住想法。** 点「目录与评论」跳章节或看回复。双击正文收藏整篇，长按可只收藏这一段。点「退出阅读模式」回到当前网页。

Reader 优先翻译你正在看的段落。Android 版还会翻译列表里可见的帖子标题、脚注、链接文字，以及能从原站读取的评论和折叠回复。翻页和筛选沿用 LessWrong 的操作。

## 翻译语言、账号与费用

应用界面以中文为主。**九种语言指项目说明。** Android 的目标语言有简体中文、繁體中文、英语、日语和韩语。Windows 和 Web 版可选简体中文、繁體中文和日语。

- **Android** 可用符合条件的 ChatGPT 套餐，或自备 OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM 及兼容接口的 API 密钥。可按连接选择模型、调整支持的推理选项，并查看本机记录的 Token 用量。
- **Windows 和 Web** 使用 OpenAI API。Windows 只在本次运行中使用密钥，自托管版由服务端保管密钥。
- **翻译与解释会将相关文本发送给所选服务，可能消耗付费额度。** 翻译前请确认文档适合发送。没有文字层的扫描件可以按页查看，暂不支持 OCR。

[Android 操作与排错](../docs/android.md#中文指南) · [从源码构建](../docs/android.md#build-from-source) · [反馈问题](https://github.com/slirens/lesswrong-reader/issues/new/choose) · [参与翻译和开发](../CONTRIBUTING.md#中文)

## 开源与署名

LessWrong Reader 是独立开源项目，与 LessWrong 及各 AI 服务商无隶属关系。代码使用 [Apache 2.0 许可证](../LICENSE)。再分发时请保留适用的声明。公开 fork 时也请附上[上游项目链接](https://github.com/slirens/lesswrong-reader)。第三方署名见 [NOTICE](../NOTICE) 和[字体授权](../app/src/main/assets/fonts)。

[九种文档语言的选择依据](README.md)
