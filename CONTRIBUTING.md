# Contributing to LessWrong Reader

[中文](#中文) · [Report a problem or suggest an improvement](https://github.com/slirens/lesswrong-reader/issues/new/choose)

**Report a reading problem.** Describe your device, system and Reader version, what you tapped, what you expected and what happened. For a translation delay, give the approximate wait for the first paragraph and the model name if known. A public post link is optional. Keep keys, passwords, tokens, login links and private documents out of reports, screenshots and commits.

**Improve a guide.** Find your language code in [languages.yml](docs/_data/languages.yml). Edit `i18n/README.<code>.md` for the guide and `docs/<code>/index.html` for the project page. The English originals are `README.md` and `docs/index.html`. Keep the Chinese button labels alongside their translations. Check the platform details, download links and language switcher in your preview.

**Send a change.** Keep each pull request focused on one reader need. Explain the change, what you tested and any gaps. For a wording fix, checking the rendered text and links is enough.

## 中文

[反馈问题或提出建议](https://github.com/slirens/lesswrong-reader/issues/new/choose)

**反馈阅读问题。** 写明设备、系统和 Reader 版本，说明点了哪里、预期效果和实际结果。翻译慢时，可以补充首段译文大约等了多久，以及所用模型。可选填公开帖子链接。请勿在反馈、截图或提交中包含密钥、密码、令牌、登录或授权链接及私人文档。

**改进指南。** 在 [languages.yml](docs/_data/languages.yml) 查找语言代码。指南在 `i18n/README.<code>.md`，项目介绍页在 `docs/<code>/index.html`。英文原稿分别在根目录的 `README.md` 和 `docs/index.html`。翻译时保留界面上的中文按钮名称，并在预览中核对平台说明、下载链接和语言切换。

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
