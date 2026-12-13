# LessWrong 阅读器 Web 版

这是一个可自托管的浏览器版，可让 iPad、Surface Windows 和华为平板访问同一个阅读服务。界面支持键盘、横竖屏和窄窗口。宽窗口的对照模式采用双栏，窄窗口逐段上下对照。

Web 版读取 LessWrong 的公开文章，保留标题、作者、分段、章节跳转和原文链接。OpenAI API 支持简体中文、繁体中文和日文翻译。翻译优先处理阅读位置附近的段落，可以暂停并继续。本版范围为文章正文和标题。站内登录、评论、图片、原生 PDF 阅读和 Android 版的其他翻译服务目前由各自的版本处理。

## 在本机运行

需要 Node.js 22.12 及以上版本。在本目录运行：

```sh
npm ci
npm start
```

打开 [本机阅读器](http://127.0.0.1:8733/)。将 LessWrong 公开文章的链接贴入地址框，即可阅读原文。

翻译需要在服务端进程中配置 `OPENAI_API_KEY`。服务器默认用 `gpt-6-luna`，可通过 `READER_OPENAI_MODEL` 选择账户有权限的 Responses API 文本模型。PowerShell 可以这样为本次运行设置密钥：

```powershell
$env:OPENAI_API_KEY = Read-Host 'OpenAI API Key' -MaskInput
npm start
```

配置仅影响当前进程及其子进程。API 密钥留在服务器，浏览器收到原文和译文。只有点击翻译后才会把要翻译的正文发送给 OpenAI，并消耗所配置 API 项目的额度。服务端发出请求时禁用 Responses API 的响应存储选项。 [OpenAI Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create) · [GPT-6 Luna](https://developers.openai.com/api/docs/models/gpt-6-luna)

## 从平板访问

服务只监听主机的 `127.0.0.1`。在自己的网络中通过 HTTPS 反向代理访问。以证书可用的 `https://reader.example.com` 为例，将这两个变量设在同一服务进程，再运行 `npm start`：

```powershell
$env:READER_PUBLIC_ORIGIN = 'https://reader.example.com'
$env:READER_ACCESS_PASSWORD = Read-Host 'Reader access password' -MaskInput
npm start
```

访问密码至少 16 个字符，建议随机生成。下列 Caddy 站点配置保留原始 Host，并将请求转发给本机服务：

```caddyfile
reader.example.com {
    reverse_proxy 127.0.0.1:8733
}
```

在设备浏览器中打开配置的 HTTPS 地址。用用户名 `reader` 和设置的访问密码登录。所有获准登录的读者共用服务端配置的 API 额度，请只分享给信任的使用者。浏览器根据系统主题选择浅色或深色。折叠机优先适配当前窗口宽度和浏览器支持的视口分区。

## 验证

`npm test` 验证文章提取、输入边界、跨站跳转拦截、翻译请求构造和 HTTP 入口。浏览器版按响应式网页交付。各品牌真机、折叠状态以及系统独立应用安装包另需验证。
