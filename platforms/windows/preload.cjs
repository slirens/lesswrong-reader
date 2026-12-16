const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("readerDesktop", {
  languages: () => ipcRenderer.invoke("reader:languages"),
  saveLanguage: (code) => ipcRenderer.invoke("reader:save-language", code),
  updateTranslation: (key, model) => ipcRenderer.invoke("reader:translation-settings", { key, model })
});
