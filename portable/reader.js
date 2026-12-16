import { nativeNames, preference, resolveTarget, systemLanguage } from "./languages.mjs";
import { labels } from "./labels.mjs";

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
const preferenceKey = "reader.targetLanguage";
let ui;
let target;
let label;

async function applyLocale(manual) {
  const previous = target;
  ui = systemLanguage(navigator.language);
  try {
    if (desktop) {
      const settings = await desktop.languages();
      ui = settings.system;
      manual ??= settings.saved;
    } else manual ??= localStorage.getItem(preferenceKey);
  } catch { /* A private window can still use the system locale. */ }
  manual = preference(manual);
  label = labels[ui];
  document.documentElement.lang = ui;
  for (const element of document.querySelectorAll("[data-label]")) {
    element.textContent = label[element.dataset.label];
  }
  language.replaceChildren(new Option(label.system + " · " + nativeNames[ui], "system"));
  for (const [code, name] of Object.entries(nativeNames)) {
    const option = new Option(name, code);
    option.lang = code;
    language.add(option);
  }
  language.value = manual;
  switchTarget(previous);
}

function switchTarget(previous) {
  target = resolveTarget(language.value, ui);
  if (target !== previous) {
    running?.controller.abort();
    running = null;
    status.textContent = "";
    for (const entry of active?.entries || []) entry.error = "";
  }
  if (active) preserveAnchor(redraw);
}

await applyLocale();
window.addEventListener("languagechange", () => applyLocale(language.value));

async function request(path, data, signal) {
  const response = await fetch(path, {
    method: "POST", headers: { "content-type": "application/json" },
    body: JSON.stringify(data), signal, cache: "no-store"
  });
  const result = await response.json();
  if (!response.ok) {
    const hint = path === "/api/article" ? (response.status === 400 ? label.invalid : label.postError)
      : response.status === 429 ? label.quotaError : label.modelError;
    throw new Error((ui === "zh-CN" && result.error) || hint);
  }
  return result;
}

function translationFor(entry) {
  return entry.translations.get(target) || "";
}

// Leave unchanged text nodes in place so pending responses don't clear the user's selection.
function setText(element, value) {
  if (element.textContent !== value) element.textContent = value;
}

function displayEntry(entry) {
  const translation = translationFor(entry);
  if (entry.id === "title") {
    const translated = article.dataset.mode === "translation" && translation;
    setText(entry.source, translated || entry.text);
    entry.source.lang = translated ? target : "en";
    setText(entry.target, translation);
    entry.target.lang = target;
    entry.target.hidden = !translation || article.dataset.mode !== "parallel";
    return;
  }
  if (entry.outline) {
    const translated = article.dataset.mode !== "original" && translation;
    setText(entry.outline, translated || entry.text);
    entry.outline.lang = translated ? target : "en";
  }
  const pending = running?.pending.has(entry.id);
  entry.source.toggleAttribute("data-fallback", !translation);
  setText(entry.target, translation || (pending ? label.busy : entry.error || label.missing));
  entry.target.dataset.state = translation ? "ready" : "missing";
  entry.target.lang = translation ? target : ui;
  entry.target.hidden = entry.kind === "code";
  if (entry.button) {
    entry.button.hidden = !enabled || entry.kind === "code" || Boolean(translation) || article.dataset.mode === "original";
    entry.button.disabled = Boolean(running);
    entry.button.textContent = entry.error ? label.retry : label.single;
  }
}

function redraw() {
  if (!active) return;
  for (const entry of active.entries) displayEntry(entry);
  active.done = active.entries.filter(translationFor).length;
  updateProgress();
}

function updateProgress() {
  const { done, total } = active;
  const hint = enabled ? label.privacy : desktop ? label.needKey : label.needHost;
  byId("service").textContent = enabled && done > 0 ? done + " / " + total + " " + label.done + " · " + model : hint;
  translateButton.hidden = Boolean(running);
  translateButton.disabled = !enabled || done === total;
  translateButton.textContent = done && done < total ? label.resume : label.translate;
  stopButton.hidden = !running;
}

function currentAnchor() {
  const visible = blocks.children[firstBelow(blocks.children, (element) => element)];
  if (!visible) return null;
  const { top } = visible.getBoundingClientRect();
  return top < window.innerHeight ? [visible, top] : null;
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
  source.lang = "en";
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
      entry.outline = link;
      item.append(link);
      outline.append(item);
    }
  }
  active = { entries, total: entries.filter(entry => entry.kind !== "code").length };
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
  status.textContent = label.loading;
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
    if (!controller.signal.aborted) status.textContent = error instanceof TypeError ? label.error : error.message;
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

// Blocks and pending entries are in document order. Avoid scanning every rect per response.
function firstBelow(items, element) {
  let low = 0;
  let high = items.length;
  while (low < high) {
    const middle = (low + high) >>> 1;
    if (element(items[middle]).getBoundingClientRect().bottom <= 12) low = middle + 1;
    else high = middle;
  }
  return low;
}

function selectNext(queue) {
  const element = entry => entry.wrapper || entry.source;
  let nearest = firstBelow(queue, element);
  if (nearest > 0 && (nearest === queue.length ||
      element(queue[nearest]).getBoundingClientRect().top - window.innerHeight >
      12 - element(queue[nearest - 1]).getBoundingClientRect().bottom)) nearest--;
  return queue.splice(nearest, 1)[0];
}

async function startTranslation(entries = active?.entries || []) {
  if (!active || !enabled || running) return;
  const lang = target;
  const queue = entries.filter((entry) => entry.kind !== "code" && !entry.translations.has(lang));
  if (!queue.length) return;
  if (article.dataset.mode === "original") setMode("parallel");
  const task = { controller: new AbortController(), pending: new Set(), failed: 0 };
  running = task;
  status.textContent = label.progress;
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
            displayEntry(entry);
            active.done++;
            updateProgress();
          });
        }
      } catch (error) {
        if (running !== task) return;
        entry.error = error instanceof TypeError ? label.error : error.message;
        task.failed++;
        queue.length = 0;
      } finally {
        task.pending.delete(entry.id);
        if (running === task && entry.error) displayEntry(entry);
      }
    }
  }

  await Promise.all(Array.from({ length: Math.min(3, queue.length) }, worker));
  if (running !== task) return;
  running = null;
  status.textContent = task.failed ? label.partial : label.complete;
  redraw();
}

form.addEventListener("submit", (event) => {
  event.preventDefault();
  openArticle(address.value);
});
byId("view").addEventListener("change", (event) => setMode(event.target.value));
language.addEventListener("change", async () => {
  const code = language.value;
  switchTarget(target);
  try {
    if (desktop) await desktop.saveLanguage(code);
    else localStorage.setItem(preferenceKey, code);
  } catch { status.textContent = label.rememberError; }
});
translateButton.addEventListener("click", () => startTranslation());
stopButton.addEventListener("click", () => {
  stopTranslation();
  status.textContent = label.paused;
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
    byId("service").textContent = label.error;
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
    keyInput.placeholder = enabled ? label.savedKey : "OpenAI API key";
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
      error.textContent = label.saveError;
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
