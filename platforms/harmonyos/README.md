# LessWrong Reader for HarmonyOS NEXT

[All platforms](../../README.md) · [中文](#中文) · [Web service setup](../../portable/README.md)

**Source project for phones and tablets running HarmonyOS 5.0 (API 12) or later.** The v1.0.2 project compiled locally with DevEco Studio 26.0.1.450 into an unsigned debug HAP. Emulator and device tests are still pending. No signed installation package is available.

The ArkTS app uses ArkUI and ArkWeb to open LessWrong on first launch. You can browse the site directly. Reader mode and translation require a [self-hosted Reader Web service](../../portable/README.md) with an HTTPS address. To try the reading experience without building the app, open that service in a browser.

## Connect the reader

1. Set up the [HTTPS service](../../portable/README.md#access-from-a-tablet). Check that its address opens on the tablet. Keep the OpenAI API key on the server.
2. In **Settings**, enter the origin only, such as `https://reader.example.com`. Choose **Connect**. The app remembers this address.
3. At **Sign in to Reader**, check the displayed address, enter the service access password and tap **Continue**. The app supplies the username `reader`.
4. Choose **LessWrong**, open a public post and tap **Open in Reader**. The home page and lists stay on the website.
5. In the web reader, choose a **Target language** and tap **Translate** to translate the title and text. The default is **Follow system**. A manual choice is saved for that site in ArkWeb.

Use the v1.0.2 web service for all 11 target languages. The app controls and web reader support English, Simplified Chinese, Traditional Chinese, Japanese, Korean, Spanish, German, French, Russian, Portuguese and Indonesian. API usage is charged to the server's configured project. If the connection fails, check the HTTPS certificate, the configured origin and the access password.

## Build and test

Open `platforms/harmonyos` in [DevEco Studio](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/ide-software-install/) with a compatible HarmonyOS SDK. Let the project sync. In a terminal with DevEco's `hvigorw` on PATH, run from the repository root.

```powershell
cd platforms/harmonyos
hvigorw --mode module -p product=default -p module=entry@default -p buildMode=debug assembleHap --no-daemon
```

Find the HAP under `entry/build/default/outputs/default/`. For a physical device, connect it and configure your Huawei developer account under **File → Project Structure → Project → Signing Configs**. Run on that device from the IDE or use `hdc install <signed-hap-path>` with a matching signed build. Verify navigation, password entry, translation, parallel reading and rotation.

For [public distribution](https://developer.huawei.com/consumer/en/doc/HarmonyOS-Guides/ide-publish-app/), register the app in AppGallery Connect, configure a release certificate and profile for the bundle, and build a signed App Pack. The [project's bundle name](AppScope/app.json5) is `io.github.slirens.lesswrongreader`. Use an identifier you control for a fork. Keep credentials and profiles out of version control and review `build-profile.json5` before committing.

## 中文

[返回项目首页](../../README.md) · [部署阅读器服务](../../portable/README.md#中文)

**面向 HarmonyOS 5.0（API 12）及以上手机和平板的鸿蒙原生源码工程。** v1.0.2 已用 DevEco Studio 26.0.1.450 在本地编译出未签名的调试 HAP。模拟器和真机均待验证，当前没有可供用户直接安装的签名包。

应用以 ArkTS、ArkUI 和 ArkWeb 实现。首次启动会直接打开 LessWrong 首页，浏览原站无需额外配置。阅读模式和翻译需要连接[自托管的 HTTPS 阅读器服务](../../portable/README.md#中文)。如果只想先体验阅读，也可以用浏览器直接打开该服务。

### 连接阅读器

1. [部署 Web 版](../../portable/README.md#中文)，先确认平板能打开服务的 HTTPS 地址。OpenAI API 密钥配置在服务端。
2. 点「连接设置」，只填站点地址，例如 `https://reader.example.com`，不附加路径、参数或锚点。点「连接」，应用会记住该地址。
3. 在「访问阅读器」核对地址，输入服务访问密码并点「继续」。应用自动填写用户名 `reader`。
4. 点「LessWrong」打开一篇公开帖子，再点「在阅读器中打开」。首页和列表页保留原站浏览方式。
5. 在网页阅读器中选择「目标语言」，点「翻译」处理标题与正文。默认「跟随系统」，手动选择后，ArkWeb 会为当前站点记住选择。

请同步部署 v1.0.2 版 Web 服务，以启用全部 11 种目标语言。应用界面和网页阅读器都支持英语、简体中文、繁体中文、日语、韩语、西班牙语、德语、法语、俄语、葡萄牙语和印度尼西亚语。翻译使用服务端配置的 API 项目额度。若无法连接，请检查 HTTPS 证书、服务地址和访问密码。

### 编译与测试

使用 [DevEco Studio 和 HarmonyOS SDK](https://developer.huawei.com/consumer/cn/doc/harmonyos-guides/ide-software-install/) 打开 `platforms/harmonyos` 并同步工程。在已配置 `hvigorw` 的终端中，从仓库根目录执行[调试构建命令](#build-and-test)。产物位于 `entry/build/default/outputs/default/`。

真机测试时，先连接设备。在 **File → Project Structure → Project → Signing Configs** 中使用华为开发者账号配置签名，再从 IDE 运行，或通过 `hdc install <已签名的 HAP 路径>` 安装与该设备匹配的调试包。请验证站内跳转、密码输入、翻译、对照阅读和横竖屏切换。

[正式发布](https://developer.huawei.com/consumer/cn/doc/HarmonyOS-Guides/ide-publish-app/)时，在 AppGallery Connect 注册应用，为包名配置发布证书和 Profile，构建已签名的 App Pack 并提交。[当前工程的包名](AppScope/app.json5)为 `io.github.slirens.lesswrongreader`。独立发布分支时请使用自己有权管理的包名。签名凭据和 Profile 留在本地，提交前请检查 `build-profile.json5`。
