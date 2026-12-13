const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("readerDesktop", {
  updateTranslation: (key, model) => ipcRenderer.invoke("reader:translation-settings", { key, model })
});
