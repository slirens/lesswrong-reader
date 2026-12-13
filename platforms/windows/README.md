# Windows 安装与构建

从 [GitHub Releases](https://github.com/slirens/lesswrong-reader/releases) 下载与 Windows 系统类型对应的安装包。

| 系统类型 | 文件名后缀 |
| --- | --- |
| Intel / AMD 64 位 Windows | `windows-x64-setup.exe` |
| Snapdragon 等 ARM64 Windows | `windows-arm64-setup.exe` |

在 Windows「设置 → 系统 → 系统信息」查看系统类型。安装程序默认按当前 Windows 用户安装。项目暂未配置 Authenticode 代码签名，Windows 可能显示未经验证的发行者提示。下载后可比对发布页的 SHA-256。

Windows 版使用独立的桌面窗口。粘贴 LessWrong 公开文章链接，即可查看正文和章节目录，以及切换原文、译文和对照。「翻译设置」接受 OpenAI API Key 和模型名，密钥只在本次运行的进程内使用。Windows 版使用 API 额度。ChatGPT 套餐授权、多供应商连接、评论翻译和 PDF 文库目前由 Android 版提供。

## 构建

在 Windows 安装 Node.js 22.12 或以上，从仓库根目录运行：

```powershell
cd platforms/windows
npm ci
npm run build:x64 -- --publish never
npm run build:arm64 -- --publish never
```

安装包分别写入仓库根目录的 `build/windows-x64` 和 `build/windows-arm64`。首次构建需要下载 Electron 和 NSIS。桌面应用内置文章提取与翻译服务，安装后无需额外配置 Node.js 或服务器。
