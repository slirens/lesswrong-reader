# LessWrong Reader for HarmonyOS NEXT

`v1.0.0` 的 HarmonyOS 原生入口工程使用 ArkTS、ArkUI 和 ArkWeb，适用目标为 HarmonyOS 5.0（API 12）及以上的手机、折叠手机和平板。首次启动可在应用内浏览 LessWrong 首页。设置了阅读器服务后，可在站内帖子页面用「在阅读器中打开」进入原文、译文或对照阅读。

阅读与翻译使用 [Reader Web 服务](../../portable/README.md)。服务部署在自己的 HTTPS 地址后，在应用中点「连接设置」输入站点地址，再输入服务设置的访问密码。原生应用记住站点地址。OpenAI API 密钥设置在服务端，翻译的可用模型和费用取决于对应 API 账户。正文覆盖和服务能力与 Web 版一致。

## 构建与安装

1. 安装 [DevEco Studio 与 HarmonyOS SDK](https://developer.huawei.com/consumer/en/doc/harmonyos-guides/ide-software-install/)。在 DevEco Studio 中打开 `platforms/harmonyos` 并完成项目同步。项目最低兼容 API 12。
2. 调试真机时，先连接设备。在 DevEco Studio 的 **File → Project Structure → Project → Signing Configs** 中使用华为开发者账号为测试设备配置签名，再选择该设备运行。调试签名和配置文件的适用设备由华为工具链管理。 [华为应用签名说明](https://developer.huawei.com/consumer/en/doc/hmscore-common-Guides/harmony-signature-info-0000001167185654/)
3. 在已配置对应 HarmonyOS SDK 和签名的 DevEco 命令行中，可构建调试 HAP。

   ```powershell
   hvigorw assembleHap --mode module -p product=default -p buildMode=debug --no-daemon
   ```

   构建结果位于 `entry/build/default/outputs/default/`。通过 `hdc install <已签名的 HAP 路径>` 安装到已连接且匹配签名配置的测试设备。 [Hvigor 命令行构建](https://developer.huawei.com/consumer/en/doc/harmonyos-guides-V13/ide-command-line-building-app-V13/)
4. 正式分发需要在 AppGallery Connect 注册应用，为项目中的 `io.github.slirens.lesswrongreader` 包名配置发布证书和 Profile，再通过 DevEco Studio 构建签名 App Pack 并提交。请将本机签名信息留在环境中，提交源码前检查 `build-profile.json5`。 [华为应用发布流程](https://developer.huawei.com/consumer/en/doc/HarmonyOS-Guides/ide-publish-app/)

当前交付为源码。这套工程尚未在 DevEco Studio 中编译或在华为真机安装验证。发布前应检查首页、帖子跳转、服务访问密码、翻译并排显示，以及手机和平板的横竖屏布局。
