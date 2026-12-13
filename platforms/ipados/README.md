# LessWrong Reader for iPadOS

这是面向 iPadOS 17 及以上的 SwiftUI 应用项目。首页直接打开 LessWrong，网页留在应用内的 WKWebView 中。打开公开文章后，可以提取标题、正文、作者和章节目录，并切换原文、译文或逐段对照。退出阅读模式会回到原网页和原网页的阅读位置。

翻译使用 OpenAI Responses API，支持 GPT-6 Luna、GPT-6.1 Terra、简体中文、繁体中文和日文。翻译先处理标题和首段，再分批显示，支持暂停和继续。个人 API 密钥存入本机钥匙串，翻译时发往 `api.openai.com`。正文从用户开始翻译时发送，消耗该 API 项目的额度。 [Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create) · [API 数据处理](https://developers.openai.com/api/docs/guides/your-data)

此版本的阅读模式翻译文章文本。图片、交互内容和评论可在原网页查看。Android 版本另有评论翻译、PDF、ChatGPT 套餐授权和其他翻译服务。

## 编译和试用

在 Mac 上用 Xcode 打开 `LessWrongReader.xcodeproj`，选择 `LessWrongReader` 和 iPad 模拟器，运行应用。项目没有第三方 Swift 包依赖。也可直接构建模拟器版本：

```sh
xcodebuild -project LessWrongReader.xcodeproj -scheme LessWrongReader \
  -configuration Debug -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

真机测试时，用 Xcode 连接 iPad，在「Signing & Capabilities」为目标选择自己的开发团队。如标识符已注册，选择自己具备权限的 Bundle ID。然后选择连接的 iPad 并运行。确认启动、在站内打开文章、提取正文、配置密钥前后的翻译流程、暂停和恢复、退出后网页位置、横竖屏和分屏。

## 分发到真机

公开测试用 Apple 的 TestFlight，正式发布走 App Store。需在适用的 Xcode 和 SDK 中构建归档，用有权限的 Apple Developer 团队签名，再通过 App Store Connect 分发。向已登记的设备分发 `.ipa` 时需要相应的签名和设备描述文件。模拟器构建只能在模拟器上运行。当前仓库提供 Xcode 工程源码，尚无已签名的 iPadOS 安装包。 [Xcode 构建要求](https://developer.apple.com/support/upcoming-requirements/) · [TestFlight](https://developer.apple.com/testflight/) · [登记设备安装](https://developer.apple.com/documentation/xcode/distributing-apps-to-your-development-devices)
