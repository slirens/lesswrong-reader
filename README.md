# LessWrong 阅读器

LessWrong Reader 是独立的 Android 阅读器。地址栏、LessWrong 首页、文章原网页、阅读模式和翻译都在应用内打开。横屏可左右对照，竖屏和窄分屏按段上下对照。

## 安装和使用

从 [GitHub Releases](https://github.com/slirens/lesswrong-reader/releases) 下载安装包。Android 版启动后直接打开 LessWrong 官网首页，也可以从 Android 分享菜单接收网页链接。以下功能说明适用于 Android 版。

点左上角的侧栏图标或从左侧向右滑，在网页和文章中都能打开同一个抽屉。「LessWrong 站点」提供首页、全部帖子、概念索引、文库、社区活动和更多站点入口。点栏目名打开原站页面，点右侧箭头展开子项。菜单会从官网更新，也会保存最近读到的站点导航。「Reader 工具」提供阅读记录、收藏、设置、翻译模型和 PDF 文库。顶部提供翻译服务与本机用量。

地址栏旁的「翻译」直接进入译文阅读。轻点旁边的三角箭头可选原文排版、译文、对照或目标语言。首次翻译时可以选择账号授权或 API Key。阅读模式中的站内链接沿用阅读方式。「退出阅读模式」或 Android 返回手势可回到当前网址的原网页。首页、列表和互动页在原网页上翻译文字，分页和筛选由 LessWrong 处理。

正文优先流式显示当前阅读位置附近的一段译文，后续分批翻译全文、目录、脚注、链接文字和可读取的评论回复。官网列表先翻译可见的帖子标题。折叠回复也会加入队列，展开时优先翻译。地址栏左端的「目录与评论」随正文更新进度，点击即可选章节或跳到评论。560dp 窄分屏全宽展开目录，较宽视口在工具栏下方展开左侧面板。点面板外或再次点进度会就地收起。双击正文可收藏整篇，触点附近显示书签，底部提供撤销。明显延迟或疑似漏译时会显示建议，切换模型须确认。

在「翻译服务」选择「使用 API Key」，可配置 OpenAI、Gemini、Claude、DeepSeek、Kimi、GLM 或兼容接口。Kimi 与 GLM 提供国内与国际端点。可以临时使用密钥，也可以选择在本机加密保存。账号授权支持已获准的 ChatGPT 套餐。Gemini 项目授权和 Claude 组织授权显示开通条件与 API Key 入口。

选择连接后，「翻译模型」会刷新目录。模型页显示该连接下模型支持的推理等级、思考开关或预算，按连接和实际模型记住选择。用量页按当前连接统计，并显示当月各模型的用量和未收到完整统计的次数。

登录后，Reader 回到前台时会检查翻译会话。浏览 LessWrong 公开帖子时，Reader 会提前下载并提取当前帖的公开正文，供接下来 90 秒内进入阅读模式时复用。预读会使用网络流量，只有启动翻译才会把文字发给模型。

短文优先单独翻译首段，另一组从接下来的正文开始。长文最多同时翻译四组，把阅读位置附近的连续段落分给不同请求优先处理。快速退出再打开同一篇文章，模型和目标语言不变时可复用还在进行的翻译。段落、评论和网站标题可以边生成边读，整批校验通过后才保存译文。同一网页退出再进入翻译时，可以复用已译的帖子标题。切换账号、语言、模型或网页后，会清除这份临时标题缓存。

日常翻译复用已连接的 ChatGPT 会话，需要时在后台续期。首次连接、会话无法续期或更换账号时，Reader 会请求浏览器打开 ChatGPT 官方授权页。收到有效回调后，Reader 会关闭授权窗口并完成登录。如果已确认却停在 `127.0.0.1`，可点授权窗口工具栏的「检查连接」。翻译发起的授权成功后可自动续译，已切到原文或其他页面时仅更新账号。抽屉的账号行进入翻译服务，用量行直接打开当前连接的本机用量明细。从设置切换服务会停下旧请求，并等待用户继续翻译。

PDF 使用 Android 文件选择器导入，需要设备支持新版 PDF 框架。Reader 在本机提取文字，用户主动翻译时才发送相关文字给当前服务。扫描件可以导入并按页看原始图像，有文字层的文件可在阅读模式内翻译。导入可中途取消并返回 PDF 文库。加密文件可以输入密码重试，密码仅在打开时临时使用。

## 本地构建

构建需要 JDK 17 和 Android SDK 35。Windows 可用以下脚本准备本地工具链。首次构建由 Gradle 下载依赖，缓存完整后可附加 `--offline`。

```powershell
pwsh -NoProfile -File .\setup-android-tools.ps1
pwsh -NoProfile -File .\build.ps1 assembleDebug
```

已配置 JDK 和 Android SDK 的系统也可执行 `./gradlew assembleDebug`。测试 APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。原站提取和 ChatGPT 授权位于 Android 原生层，阅读界面和字体随 APK 安装。

## 平台支持

| 设备或系统 | 当前状态 |
| --- | --- |
| OPPO Pad 3 Pro | 已进行 Android 真机验证。 |
| 三星 Galaxy Tab、Galaxy Z Fold 和其他 Android 设备 | APK 最低要求 Android 8.0。界面按可用窗口宽度为横屏、竖屏及分屏调整，逐机型验收待完成。 |
| 华为支持 Android APK 的设备 | 适用 Android 构建，安装能力和界面表现需按具体设备及系统版本验证。 |
| Microsoft Surface 和其他 Windows 电脑 | 提供 x64、ARM64 安装包。支持公开文章原文、目录与 OpenAI API 翻译。详见 [Windows 安装说明](platforms/windows/README.md)。 |
| Apple iPadOS | 提供 [iPadOS 源码与构建说明](platforms/ipados/README.md)。设备安装需经 Apple 签名。 |
| 华为 HarmonyOS NEXT | 提供 [HarmonyOS 源码与构建说明](platforms/harmonyos/README.md)。设备安装需使用 DevEco Studio 和华为签名。 |

Android 端按当前窗口宽度重排。窄窗口中地址栏和翻译工具分两行，保留可编辑地址与阅读模式退出入口。折叠手机可使用不同宽度的布局，半折叠的铰链避让仍待实现。

浏览器版可以在自己的服务器运行。浏览器通过 HTTPS 打开阅读器，OpenAI API 密钥只保存在服务端进程。浏览器版的范围为公开文章的标题和正文，详情见[安装与运行](portable/README.md)。

## 许可证与署名

项目源代码采用 [Apache License 2.0](LICENSE)。发布原版或修改版时，按许可证条款提供许可证副本，并保留适用的版权与 [NOTICE](NOTICE) 署名。

公开 fork 或移植时，请在 README 留下上游 [LessWrong Reader](https://github.com/slirens/lesswrong-reader) 的链接，方便读者找到原项目。

内置字体 Inter Tight 和 Noto Serif SC 使用 SIL Open Font License 1.1。完整许可文本随[字体文件](app/src/main/assets/fonts)提供。依赖组件沿用各自的许可证。
