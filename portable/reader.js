const byId = (id) => document.getElementById(id);
const form = byId("open");
const address = byId("address");
const article = byId("article");
const blocks = byId("blocks");
const status = byId("status");
const language = byId("language");
const translateButton = byId("translate");
const stopButton = byId("stop");
let active = null;
let opening = null;
let running = null;
let enabled = false;
let model = "";
const desktop = globalThis.readerDesktop;

async function request(path, data, signal) {
  const response = await fetch(path, {
    method: "POST", headers: { "content-type": "application/json" },
    body: JSON.stringify(data), signal, cache: "no-store"
  });
  const result = await response.json();
  if (!response.ok) throw new Error(result.error || "暂时无法完成请求。");
  return result;
}

function translationFor(entry) {
  return entry.translations.get(language.value) || "";
}

function displayEntry(entry) {
  const translation = translationFor(entry);
  const pending = running?.pending.has(entry.id);
  entry.source.toggleAttribute("data-fallback", !translation);
  entry.target.textContent = translation || (pending ? "正在翻译…" : entry.error || "暂未翻译");
  entry.target.dataset.state = translation ? "ready" : "missing";
  entry.target.lang = language.value;
  if (entry.button) {
    entry.button.hidden = !enabled || entry.kind === "code" || Boolean(translation) || article.dataset.mode === "original";
    entry.button.disabled = Boolean(running);
    entry.button.textContent = entry.error ? "重试此段" : "翻译此段";
  }
}

function redraw() {
  if (!active) return;
  for (const entry of active.entries) {
    if (entry.id === "title") {
      const heading = translationFor(entry);
      entry.source.textContent = article.dataset.mode === "translation" && heading ? heading : entry.text;
      entry.target.textContent = heading;
      entry.target.lang = language.value;
      entry.target.hidden = !heading || article.dataset.mode !== "parallel";
    } else displayEntry(entry);
  }
  const selected = active.entries.filter((entry) => entry.kind !== "code");
  const done = selected.filter(translationFor).length;
  const hint = enabled ? "翻译请求会发送给 OpenAI，使用配置的 API 额度。" :
    desktop ? "在顶部「翻译设置」中填入 OpenAI API Key 后即可翻译。" : "服务端配置 OpenAI API 密钥后即可翻译。";
  byId("service").textContent = enabled && done > 0 ? done + " / " + selected.length + " 段已翻译 · " + model : hint;
  translateButton.hidden = Boolean(running);
  translateButton.disabled = !enabled || done === selected.length;
  translateButton.textContent = done ? "继续翻译" : "翻译当前页";
  stopButton.hidden = !running;
}

function currentAnchor() {
  const visible = [...blocks.children].find((element) => element.getBoundingClientRect().bottom > 12);
  return visible ? [visible, visible.getBoundingClientRect().top] : null;
}

function preserveAnchor(change) {
  const anchor = currentAnchor();
  change();
  if (anchor) window.scrollBy(0, anchor[0].getBoundingClientRect().top - anchor[1]);
}

function setMode(value) {
  if (!active || !["original", "translation", "parallel"].includes(value)) return;
  preserveAnchor(() => {
    article.dataset.mode = value;
    document.querySelector("#view input[value=" + value + "]").checked = true;
    redraw();
  });
}

function makeBlock(block) {
  const wrapper = document.createElement("section");
  wrapper.className = "reader-block";
  wrapper.dataset.kind = block.kind;
  wrapper.id = block.id;
  const tags = { heading: "h2", quote: "blockquote", code: "pre" };
  const tag = tags[block.kind] || "p";
  const source = document.createElement(tag);
  source.dataset.side = "original";
  source.textContent = block.text;
  source.dir = "auto";
  source.tabIndex = -1;
  wrapper.append(source);

  const target = document.createElement(tag);
  target.dataset.side = "translation";
  target.dir = "auto";
  wrapper.append(target);
  const button = document.createElement("button");
  button.type = "button";
  button.className = "article-action";
  const entry = { ...block, wrapper, source, target, button, translations: new Map(), error: "" };
  button.addEventListener("click", () => startTranslation([entry]));
  wrapper.append(button);
  blocks.append(wrapper);
  return entry;
}

function showArticle(result) {
  blocks.replaceChildren();
  const outline = byId("outline");
  outline.replaceChildren();
  const entries = [{
    id: "title", text: result.title, translations: new Map(), error: "",
    source: byId("title"), target: byId("title-translation")
  }];
  for (const block of result.blocks) {
    const entry = makeBlock(block);
    entries.push(entry);
    if (entry.kind === "heading") {
      const item = document.createElement("li");
      const link = document.createElement("a");
      link.href = "#" + block.id;
      link.dir = "auto";
      link.textContent = block.text;
      item.append(link);
      outline.append(item);
    }
  }
  active = { entries };
  byId("contents").hidden = !outline.childElementCount;
  byId("contents").open = false;
  byId("author").textContent = result.author;
  byId("author").hidden = !result.author;
  byId("source").href = result.url;
  byId("welcome").hidden = true;
  article.hidden = false;
  setMode("original");
  byId("title").focus();
}

async function openArticle(value) {
  if (opening) opening.abort();
  stopTranslation();
  const controller = new AbortController();
  opening = controller;
  article.setAttribute("aria-busy", "true");
  status.textContent = "正在读取公开文章…";
  try {
    const result = await request("/api/article", { url: value }, controller.signal);
    if (opening !== controller) return;
    showArticle(result);
    address.value = result.url;
    status.textContent = "";
    const current = new URL(location.href);
    current.searchParams.set("post", result.url);
    current.hash = "";
    history.replaceState(null, "", current);
  } catch (error) {
    if (!controller.signal.aborted) status.textContent = error.message;
  } finally {
    if (opening === controller) {
      opening = null;
      article.setAttribute("aria-busy", "false");
    }
  }
}

function stopTranslation() {
  if (!running) return;
  running.controller.abort();
  running = null;
  redraw();
}

function selectNext(queue) {
  const top = 12;
  const bottom = window.innerHeight;
  let nearest = 0;
  let distance = Infinity;
  for (const [index, entry] of queue.entries()) {
    const rect = (entry.wrapper || entry.source).getBoundingClientRect();
    const offset = rect.bottom < top ? top - rect.bottom : rect.top > bottom ? rect.top - bottom : 0;
    if (offset < distance) {
      nearest = index;
      distance = offset;
    }
  }
  return queue.splice(nearest, 1)[0];
}

async function startTranslation(entries = active?.entries || []) {
  if (!active || !enabled || running) return;
  const lang = language.value;
  const queue = entries.filter((entry) => entry.kind !== "code" && !entry.translations.has(lang));
  if (!queue.length) return;
  if (article.dataset.mode === "original") setMode("parallel");
  const task = { controller: new AbortController(), pending: new Set(), failed: 0 };
  running = task;
  status.textContent = "正在翻译阅读位置附近的段落…";
  redraw();

  async function worker() {
    while (queue.length && running === task) {
      const entry = selectNext(queue);
      task.pending.add(entry.id);
      entry.error = "";
      if (entry.id !== "title") displayEntry(entry);
      try {
        const result = await request("/api/translate", { text: entry.text, language: lang }, task.controller.signal);
        if (running === task) {
          preserveAnchor(() => {
            entry.translations.set(lang, result.translation);
            redraw();
          });
        }
      } catch (error) {
        if (running !== task) return;
        entry.error = error.message;
        task.failed++;
        queue.length = 0;
      } finally {
        task.pending.delete(entry.id);
        if (running === task && entry.id !== "title") displayEntry(entry);
      }
    }
  }

  await Promise.all(Array.from({ length: Math.min(3, queue.length) }, worker));
  if (running !== task) return;
  running = null;
  status.textContent = task.failed ? "有段落翻译失败。已有译文已保留，可以重试单段或继续翻译。" : "翻译已完成。";
  redraw();
}

form.addEventListener("submit", (event) => {
  event.preventDefault();
  openArticle(address.value);
});
byId("view").addEventListener("change", (event) => setMode(event.target.value));
language.addEventListener("change", () => {
  stopTranslation();
  for (const entry of active?.entries || []) entry.error = "";
  preserveAnchor(redraw);
});
translateButton.addEventListener("click", () => startTranslation());
stopButton.addEventListener("click", () => {
  stopTranslation();
  status.textContent = "已暂停翻译。";
  translateButton.focus();
});
async function refreshTranslationStatus() {
  try {
    const response = await fetch("/api/status", { cache: "no-store" });
    if (!response.ok) throw new Error("Translation status unavailable.");
    const settings = await response.json();
    enabled = Boolean(settings.translationEnabled);
    model = settings.model || "";
    if (active) redraw();
  } catch {
    byId("service").textContent = "暂时无法读取翻译服务配置。";
  }
}

if (desktop) {
  const settingsButton = byId("desktop-settings");
  const translationDialog = byId("desktop-translation");
  const settingsForm = byId("desktop-translation-form");
  const keyInput = byId("desktop-key");
  const modelInput = byId("desktop-model");
  const error = byId("desktop-settings-error");
  const save = settingsForm.querySelector("[type=submit]");
  settingsButton.hidden = false;
  settingsButton.addEventListener("click", () => {
    modelInput.value = model || "gpt-6.1-terra";
    if (enabled) keyInput.placeholder = "已配置，输入新密钥替换；留空并保存可关闭";
    else keyInput.placeholder = "输入 OpenAI API Key";
    error.textContent = "";
    translationDialog.showModal();
  });
  byId("desktop-cancel").addEventListener("click", () => translationDialog.close());
  translationDialog.addEventListener("close", () => {
    keyInput.value = "";
    settingsButton.focus();
  });
  settingsForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    save.disabled = true;
    error.textContent = "";
    try {
      await desktop.updateTranslation(keyInput.value.trim(), modelInput.value.trim());
      stopTranslation();
      await refreshTranslationStatus();
      translationDialog.close();
    } catch {
      error.textContent = "无法保存设置，请检查密钥和模型名称。";
    } finally {
      save.disabled = false;
    }
  });
}
void refreshTranslationStatus();
const sharedPost = new URL(location.href).searchParams.get("post");
if (sharedPost) {
  address.value = sharedPost;
  openArticle(sharedPost);
}
