# LessWrong Reader for iPadOS

[All platforms](../../README.md) · [中文](#中文) · [Web edition](../../portable/README.md)

**Source project for iPadOS 17+.** This SwiftUI app opens LessWrong in a built-in WKWebView. Reader mode keeps the original page open while you compare the text and translation paragraph by paragraph. The Xcode build and device behavior still need verification. There is no signed IPA download.

To read on an iPad without building the app, open a [self-hosted Reader instance](../../portable/README.md) in Safari.

## Run in Xcode

1. On a Mac, open [LessWrongReader.xcodeproj](LessWrongReader.xcodeproj), select the **LessWrongReader** scheme and choose an iPad simulator. The project has no third-party Swift package dependencies.
2. Press **Run**. For a physical iPad, select your team under **Signing & Capabilities**, use a bundle identifier available to your team and choose the connected device.
3. Check the home page, a public post, reading mode and the return to the web page. Try portrait, landscape and Split View. Test translation separately if you have an API key.

For a simulator build from the repository root, run the following on macOS. The result targets the simulator only.

```sh
cd platforms/ipados
xcodebuild -project LessWrongReader.xcodeproj -scheme LessWrongReader \
  -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

## Read and translate

Open a public post, wait for it to load and select **… → Read original** to read without a key. **Contents** lists the headings when available. Select **Exit** to go back to the original page for images, comments and interactive elements.

The v1.0.2 project includes controls and translation targets for English, Simplified Chinese, Traditional Chinese, Japanese, Korean, Spanish, German, French, Russian, Portuguese and Indonesian. The target defaults to **Follow system**. Choosing a language saves it for future sessions without changing the interface language.

Under **… → Translation settings**, enter an OpenAI API key, tap **Save key** and choose a **Model** and **Target language**. Tap **Done**, then **Translate** to translate the title and article. **Bilingual** shows the translation below each original paragraph. Pause and resume within the same article. Changing the model or target language clears the current translations.

The app stores the key in the device Keychain. Use **Remove saved key** to delete it. Translation sends text directly to `api.openai.com` and uses your API project's quota. The [model selector](Reader/Translation.swift) lists `gpt-6-luna` and `gpt-6.1-terra`. Availability depends on your project. If both fail, check model access and API quota.

## Distribution

Use [TestFlight](https://developer.apple.com/testflight/) for beta distribution. Before a public release, check the [App Store Connect submission requirements](https://developer.apple.com/support/upcoming-requirements/). For device-specific distribution, see [Apple's guide for development devices](https://developer.apple.com/documentation/xcode/distributing-apps-to-your-development-devices).

## 中文

[返回项目首页](../../README.md) · [浏览器版](../../portable/README.md)

**iPadOS 17 及以上版本的源码工程。** 应用使用 SwiftUI 和内置 WKWebView，阅读时保留原网页，可逐段对照译文。Xcode 构建和真机运行尚待验证，目前没有已签名的 IPA 安装包。无需本地编译的使用方式是通过 Safari 打开[自托管的阅读器服务](../../portable/README.md)。

### 编译和试用

1. 在 Mac 上用 Xcode 打开 [LessWrongReader.xcodeproj](LessWrongReader.xcodeproj)，选择 **LessWrongReader** 方案和 iPad 模拟器，点击 **Run**。工程没有第三方 Swift 包依赖。也可从仓库根目录执行[模拟器构建命令](#run-in-xcode)，产物仅适用于模拟器。
2. 真机测试时，在 **Signing & Capabilities** 中选择自己的开发团队，设置团队可用的 Bundle ID，连接 iPad 后选择该设备运行。
3. 依次验证首页、公开文章、阅读模式和退出后的网页位置。测试横屏、竖屏和分屏，有 API 密钥时再单独验证翻译。

### 阅读和翻译

等待公开帖子加载完成后，点「… → 阅读原文」，无需密钥。有章节标题时，可从「目录」跳转。查看图片、评论和交互内容时，点「退出」回到原网页。

v1.0.2 工程的界面和目标语言都支持英语、简体中文、繁体中文、日语、韩语、西班牙语、德语、法语、俄语、葡萄牙语和印度尼西亚语。目标语言默认「跟随系统」。手动选择后，下次启动仍沿用所选语言，不影响界面语言。

在「… → 翻译设置」输入个人 OpenAI API 密钥，点「保存密钥」，选择「模型」和「目标语言」。点「完成」后再点「翻译」处理标题与正文，点「对照」在原文各段下方显示译文。同一篇文章内可暂停和继续翻译。更换目标语言或模型会清空当前译文。

密钥保存在本机钥匙串，点「移除本机密钥」即可删除。翻译文本直接发送至 `api.openai.com`，消耗对应 API 项目的额度。[模型菜单](Reader/Translation.swift)列出 `gpt-6-luna` 和 `gpt-6.1-terra`，实际可用性取决于项目权限。请求失败时请检查模型权限和 API 额度。

### 分发

公开测试可通过 [TestFlight](https://developer.apple.com/testflight/)。正式发布前，请核对 [App Store Connect 提交要求](https://developer.apple.com/support/upcoming-requirements/)。向指定设备分发 IPA 时，参考 [Apple 开发设备分发说明](https://developer.apple.com/documentation/xcode/distributing-apps-to-your-development-devices)。
