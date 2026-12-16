# Contributing to LessWrong Reader

[中文](#中文) · [Report a problem or suggest an improvement](https://github.com/slirens/lesswrong-reader/issues/new/choose)

**Report a reading problem.** Describe your device, system and Reader version, what you tapped, what you expected and what happened. For a translation delay, give the approximate wait for the first paragraph and the model name if known. A public post link is optional. Keep keys, passwords, tokens, login links and private documents out of reports, screenshots and commits.

**Improve a guide.** Find your language code in [languages.yml](docs/_data/languages.yml). Edit the guide listed there and its project page under `docs/`. English uses `README.md` and `docs/index.html`. Match the labels users actually see in that language. In an English Android guide, for example, the three choices under **Translate ▾** are **Original**, **Bilingual** and **Target language**. If a secondary screen still uses Chinese, describe what the control does in the guide's language.

**Check a language change.** Use an English source article with a translation in the guide's language. For the English guide, show a Chinese translation. Check the language switcher, example image, device information and download links. On Android, test **Follow system**, then pick a different target and reopen the app. The target should persist while the toolbar follows the system. In the article, long-press a word and drag the handles before choosing **Selection** or **Whole paragraph**. Describe any hardware checks still pending.

**Send a change.** Keep each pull request focused on one reader need. Explain the change, what you tested and any gaps. For a wording fix, checking the rendered text and links is enough.

## 中文

[反馈问题或提出建议](https://github.com/slirens/lesswrong-reader/issues/new/choose)

**反馈阅读问题。** 写明设备、系统和 Reader 版本，说明点了哪里、预期效果和实际结果。翻译慢时，可以补充首段译文大约等了多久，以及所用模型。可选填公开帖子链接。请勿在反馈、截图或提交中包含密钥、密码、令牌、登录或授权链接及私人文档。

**改进指南。** 在 [languages.yml](docs/_data/languages.yml) 查找语言代码和文件路径，同步修改指南与 `docs/` 中对应的项目介绍页。英文原稿分别在根目录的 `README.md` 和 `docs/index.html`。操作说明应使用对应系统语言下的实际按钮名称。例如，简体中文 Android 版的「翻译」下拉菜单只有「原文」「译文对照」「目标语言」。二级页面如仍只有中文，请用指南的语言说明控件作用。

**核对语言切换。** 示例图使用英文原文和该指南语言的译文，英文版演示英译中。检查语言切换、示例图、设备说明和下载链接。Android 上先测「跟随系统」，再手动选另一种目标语言并重启应用。确认翻译目标已记住，工具栏仍随系统显示。长按正文并拖动选区手柄，分别测试「选中文字」和「整段」。尚未完成的真机测试请注明。

**提交改动。** 每个拉取请求聚焦一个阅读需求，说明做了什么、如何验证和哪些情况尚未测试。仅修正文案时，检查排版与链接即可。

## Offline checks / 离线检查

Run the relevant checks from the repository root with Node.js 22.12 or later. These Android reading view checks need no extra packages or API key.

使用 Node.js 22.12 或更高版本，在仓库根目录按需运行。以下 Android 阅读界面检查无需额外依赖或 API 密钥。

```sh
node tools/verify-reader-navigation.cjs
node tools/verify-inline-translation.cjs
node tools/verify-reader-palette.cjs
```

For web and Windows reader changes, run `npm --prefix portable ci` once with network access. The tests then run locally with sample data.

改动 Web 和 Windows 共用的阅读功能时，先联网运行一次 `npm --prefix portable ci` 安装依赖。之后可使用样例数据在本机离线测试。

```sh
npm --prefix portable test
```

[Android build instructions / Android 构建说明](docs/android.md#build-from-source)
