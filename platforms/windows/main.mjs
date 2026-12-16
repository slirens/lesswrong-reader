import { randomBytes } from "node:crypto";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { once } from "node:events";
import { fileURLToPath } from "node:url";
import { app, BrowserWindow, dialog, ipcMain, Menu, shell } from "electron";

const readerServer = existsSync(new URL("./portable/server.mjs", import.meta.url))
  ? new URL("./portable/server.mjs", import.meta.url)
  : new URL("../../portable/server.mjs", import.meta.url);
const { createReaderServer } = await import(readerServer.href);
const { systemLanguage, preference } = await import(new URL("languages.mjs", readerServer).href);
const defaultModel = process.env.READER_OPENAI_MODEL || "gpt-6.1-terra";
let settings = { key: process.env.OPENAI_API_KEY?.trim() || "", model: defaultModel };
let readerWindow;
let backend;
let origin;
const smokeOption = process.argv.find((argument) => argument.startsWith("--smoke-log="));
const smokePath = smokeOption?.slice("--smoke-log=".length);
const smokePost = "https://www.lesswrong.com/posts/nQWavk9mnwcv6ScMR/new-lesswrong-editor-also-an-update-to-our-llm-policy";

function allowedExternal(value) {
  if (!URL.canParse(value)) return false;
  const url = new URL(value);
  return url.protocol === "https:" && !url.port && !url.username && !url.password &&
    ["www.lesswrong.com", "lesswrong.com"].includes(url.hostname);
}

function isReaderFrame(event) {
  const frame = event.senderFrame;
  return Boolean(frame && event.sender === readerWindow?.webContents &&
    frame === event.sender.mainFrame && new URL(frame.url).origin === origin);
}

async function start() {
  const token = randomBytes(32).toString("hex");
  backend = createReaderServer({ port: 0, localToken: token, translationSettings: () => settings });
  backend.listen(0, "127.0.0.1");
  await once(backend, "listening");
  origin = "http://127.0.0.1:" + backend.address().port;

  Menu.setApplicationMenu(null);
  readerWindow = new BrowserWindow({
    title: "LessWrong Reader",
    width: 1120,
    height: 800,
    minWidth: 320,
    minHeight: 400,
    show: false,
    autoHideMenuBar: true,
    webPreferences: {
      sandbox: true,
      contextIsolation: true,
      nodeIntegration: false,
      devTools: !app.isPackaged,
      partition: "reader",
      preload: fileURLToPath(new URL("./preload.cjs", import.meta.url))
    }
  });
  const web = readerWindow.webContents;
  web.session.setPermissionCheckHandler(() => false);
  web.session.setPermissionRequestHandler((_contents, _permission, callback) => callback(false));
  web.session.webRequest.onBeforeSendHeaders({ urls: ["http://127.0.0.1/*"] }, (details, callback) => {
    const requestHeaders = { ...details.requestHeaders };
    if (new URL(details.url).origin === origin) requestHeaders["X-Reader-Session"] = token;
    callback({ requestHeaders });
  });
  web.setWindowOpenHandler(({ url }) => {
    if (allowedExternal(url)) void shell.openExternal(url).catch(() => {});
    return { action: "deny" };
  });
  web.on("will-navigate", (event) => {
    if (new URL(event.url).origin !== origin) event.preventDefault();
  });
  web.on("will-redirect", (event) => event.preventDefault());

  // The loopback origin changes at launch. Store only a validated language code,
  // never the API key, browsing data or the current page.
  const languagePath = join(app.getPath("userData"), "target-language.txt");
  ipcMain.handle("reader:languages", (event) => {
    if (!isReaderFrame(event)) throw new Error("Reader frame required.");
    let saved = "system";
    try { saved = preference(readFileSync(languagePath, "utf8").trim()); } catch { /* First launch. */ }
    return { system: systemLanguage(app.getPreferredSystemLanguages()[0]), saved };
  });
  ipcMain.handle("reader:save-language", (event, code) => {
    if (!isReaderFrame(event) || preference(code) !== code) throw new Error("Invalid language.");
    writeFileSync(languagePath, code);
  });

  ipcMain.handle("reader:translation-settings", (event, update) => {
    if (!isReaderFrame(event)) throw new Error("Reader frame required.");
    if (!update || typeof update.key !== "string" || typeof update.model !== "string" ||
        update.key.length > 512 || /[\s\u0000-\u001f\u007f-\uffff]/.test(update.key) ||
        !/^[A-Za-z0-9][A-Za-z0-9._:-]{0,99}$/.test(update.model)) {
      throw new Error("Invalid translation settings.");
    }
    settings = { key: update.key, model: update.model };
  });

  if (smokePath) {
    await web.loadURL(origin + "/?post=" + encodeURIComponent(smokePost));
    const result = await web.executeJavaScript(`
      (async () => {
        for (let i = 0; i < 200; i++) {
          const title = document.getElementById("title")?.textContent;
          const sections = document.getElementById("blocks")?.childElementCount;
          if (title && sections) {
            const initial = await (await fetch("/api/status")).json();
            await readerDesktop.updateTranslation("fixture-key", "fixture-model");
            const updated = await (await fetch("/api/status")).json();
            await readerDesktop.updateTranslation("", initial.model);
            return { title, sections, settings: !document.getElementById("desktop-settings").hidden,
              settingsUpdated: updated.translationEnabled && updated.model === "fixture-model",
              nodeExposed: typeof globalThis.require !== "undefined" };
          }
          await new Promise(resolve => setTimeout(resolve, 250));
        }
        throw new Error(document.getElementById("status")?.textContent ||
          document.body.textContent.slice(0, 180).trim() || "Reader timed out.");
      })()
    `);
    if (!result.settings || !result.settingsUpdated || result.nodeExposed) {
      throw new Error("Unexpected desktop capabilities.");
    }
    writeFileSync(smokePath, JSON.stringify({ ...result, arch: process.arch, packaged: app.isPackaged }));
    app.exit(0);
    return;
  }

  readerWindow.once("ready-to-show", () => readerWindow.show());
  await web.loadURL(origin);
}

app.on("window-all-closed", () => app.quit());
app.on("before-quit", () => backend?.close());
app.whenReady().then(start).catch((error) => {
  if (smokePath) {
    writeFileSync(smokePath, JSON.stringify({ error: error.message }));
  } else {
    dialog.showErrorBox("LessWrong Reader", "阅读器未能启动。请重新打开应用。");
  }
  app.exit(1);
});
