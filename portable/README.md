# LessWrong Reader for the web

[All platforms](../README.md) · [中文](#中文) · [Windows installer](../platforms/windows/README.md) · [HarmonyOS client](../platforms/harmonyos/README.md)

Host one reader for your laptop, iPad or tablet. Paste a public LessWrong link to read the article, jump to a heading or compare paragraphs. Parallel mode shows two columns in wide windows and stacks each translated paragraph below its source in narrow ones. The interface follows the system's light or dark theme.

## Run locally

Install Node.js 22.12+ and npm. From the repository root, run the following commands.

```sh
cd portable
npm ci
npm start
```

Open [http://127.0.0.1:8733/](http://127.0.0.1:8733/) on that computer. Paste a public `https://www.lesswrong.com/posts/…` link into **Post URL** and select **Open post**. You can also [load a sample post locally](http://127.0.0.1:8733/?post=https%3A%2F%2Fwww.lesswrong.com%2Fposts%2FnQWavk9mnwcv6ScMR%2Fnew-lesswrong-editor-also-an-update-to-our-llm-policy). No API key is required for the original.

The reader extracts the title, author, headings and body text. Use the source link to view images, comments, interactive content or sign in to LessWrong. For PDF reading and more translation providers, see [Android](../README.md).

## Enable translation

Stop the server with **Ctrl+C**. In PowerShell 7+, from `portable/`, set the API key for this session and restart.

```powershell
$env:OPENAI_API_KEY = Read-Host 'OpenAI API key' -MaskInput
npm start
```

The key stays on the server. Translation sends text to the [OpenAI Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create) with `store: false` and uses the configured project's quota. The default model ID in [server.mjs](server.mjs) is `gpt-6-luna`. Set `READER_OPENAI_MODEL` to an available Responses API text model before starting the server if your project needs a different one.

In v1.0.2, the controls and default translation language follow your browser language, falling back to English. Both support English, Simplified Chinese, Traditional Chinese, Japanese, Korean, Spanish, German, French, Russian, Portuguese and Indonesian.

- For an English post, choose the language you want under **Target language**, then select **Translate**. The reader starts near your current paragraph. The browser remembers your choice for this site until you select **Follow system** or clear site data. The controls keep their language.
- For just one passage, select **Bilingual** and **Translate paragraph**. Code blocks stay in the original language.
- Use **Pause** and **Resume** to control the queue, or **Retry paragraph** after an error. Keep the page open to retain completed translations.

## Access from a tablet

The server listens only on `127.0.0.1`. For a second device, put it behind an HTTPS reverse proxy on the same host. Replace `reader.example.com` with a domain you control. Before restarting, set the following in the same PowerShell session as the optional key.

```powershell
$env:READER_PUBLIC_ORIGIN = 'https://reader.example.com'
$env:READER_ACCESS_PASSWORD = Read-Host 'Reader access password' -MaskInput
npm start
```

Use a random password of at least 16 characters. Set the origin without a trailing slash, path or query string. This Caddy configuration forwards requests to the default port and preserves the original Host header.

```caddyfile
reader.example.com {
    reverse_proxy 127.0.0.1:8733
}
```

Open the HTTPS address in a browser and sign in as `reader` using the access password. Each signed-in reader can use the same server-side API quota. Share access only with people you trust.

| Symptom | Check |
| --- | --- |
| The port is busy | Set `READER_PORT` to a free port from 1024 to 65535. Update the local URL and proxy target. |
| A request returns 403 | Use the exact configured HTTPS origin, including the port if applicable. Public mode only accepts that host. |
| Translation is disabled | Set `OPENAI_API_KEY` in the server's environment and restart. Reload the page. |
| An API request fails | Check model access, project quota and rate limits. Retry the paragraph. |

Run `npm test` in `portable/` to check extraction, URL validation, redirect handling, translation requests and the HTTP server.

## 中文

[返回项目首页](../README.md) · [Windows 安装包](../platforms/windows/README.md#中文) · [鸿蒙客户端](../platforms/harmonyos/README.md#中文)

在自己的电脑或服务器上运行一套阅读器，笔记本、iPad 和其他平板都能访问。粘贴 LessWrong 公开帖子链接，即可阅读正文、跳转章节或对照译文。宽窗口左右对照，窄窗口每段下方显示译文。页面会跟随系统切换浅色和深色主题。

### 本机运行

安装 Node.js 22.12 及以上版本和 npm。从仓库根目录执行以下命令。

```sh
cd portable
npm ci
npm start
```

在这台电脑打开[本机阅读器](http://127.0.0.1:8733/)，粘贴以 `https://www.lesswrong.com/posts/` 开头的公开帖子链接，点「打开文章」。也可直接[在本机加载示例文章](http://127.0.0.1:8733/?post=https%3A%2F%2Fwww.lesswrong.com%2Fposts%2FnQWavk9mnwcv6ScMR%2Fnew-lesswrong-editor-also-an-update-to-our-llm-policy)。阅读原文无需 API 密钥。

Web 版提取标题、作者、章节与正文。查看图片、评论、互动内容或登录 LessWrong 时，可点原文链接回到原站。PDF 阅读和更多翻译服务见 [Android 版](../README.md)。

### 开启翻译

按 **Ctrl+C** 停止服务。在 PowerShell 7 及以上版本中，进入 `portable/` 目录，为当前会话设置 API 密钥并重启。

```powershell
$env:OPENAI_API_KEY = Read-Host 'OpenAI API key' -MaskInput
npm start
```

密钥留在服务端。发起翻译后，相关文本会发送到 [OpenAI Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create)，请求设置 `store: false`，消耗服务端配置的 API 项目额度。[服务代码](server.mjs)中的默认模型 ID 为 `gpt-6-luna`。如项目无权使用，请在启动前将 `READER_OPENAI_MODEL` 设为有权限使用的 Responses API 文本模型。

从 v1.0.2 起，界面和默认翻译语言跟随浏览器语言，未匹配时使用英语。两者都支持英语、简体中文、繁体中文、日语、韩语、西班牙语、德语、法语、俄语、葡萄牙语和印度尼西亚语。

- 在「目标语言」中选择想读的语言，点「翻译」，优先处理阅读位置附近的段落。浏览器会为当前站点记住选择，直到改回「跟随系统」或清除站点数据。切换目标语言不影响界面语言。
- 只想翻译一段时，切到「对照」，再点「翻译此段」。代码块保留原文。
- 支持「暂停」「继续翻译」和「重试此段」。保留当前页面即可继续阅读已有译文。

### 从平板访问

服务只监听主机的 `127.0.0.1`。在同一主机上配置 HTTPS 反向代理，将下方的 `reader.example.com` 替换为自己的域名。使用翻译时，请与 API 密钥设置在同一个 PowerShell 会话中。

```powershell
$env:READER_PUBLIC_ORIGIN = 'https://reader.example.com'
$env:READER_ACCESS_PASSWORD = Read-Host 'Reader access password' -MaskInput
npm start
```

请使用至少 16 个字符的随机密码。站点地址结尾不加斜杠、路径或查询参数。以下 Caddy 配置会保留原始 Host，并转发到本机默认端口。

```caddyfile
reader.example.com {
    reverse_proxy 127.0.0.1:8733
}
```

在平板浏览器打开 HTTPS 地址，用用户名 `reader` 和设置的访问密码登录。所有获准访问的读者共用服务端的 API 额度，请只向信任的人提供访问权限。

| 遇到的问题 | 检查步骤 |
| --- | --- |
| 端口被占用 | 将 `READER_PORT` 设为 1024 到 65535 之间的空闲端口，同步修改本机访问地址和代理目标。 |
| 收到 403 | 请使用配置的 HTTPS 站点地址，若有指定端口也需一致。开启对外访问后，服务只接受该站点的请求。 |
| 翻译按钮不可用 | 在服务端环境中设置 `OPENAI_API_KEY`，重启服务，再刷新页面。 |
| API 请求失败 | 检查模型权限、项目额度与请求频率限制，再重试相应段落。 |

在 `portable/` 目录运行 `npm test`，可验证文章提取、网址校验、重定向处理、翻译请求和 HTTP 服务。
