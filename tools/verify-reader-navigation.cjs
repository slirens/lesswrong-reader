// Exercise reader navigation and the native bridge contract without a network or browser.
const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const assets = path.join(__dirname, "../app/src/main/assets");
const original = "https://www.lesswrong.com/posts/navigationFixture/sample";
const commands = [];
const handlers = new Map();
const storage = new Map();
const elements = new Map();
let articleBookmarkStorageBlocked = false;

function element() {
  const listeners = new Map();
  return {
    dataset: {},
    scrollTop: 0,
    scrollHeight: 848,
    clientHeight: 848,
    addEventListener(type, callback) {
      if (!listeners.has(type)) listeners.set(type, []);
      listeners.get(type).push(callback);
    },
    emit(type, event) {
      for (const callback of listeners.get(type) || []) callback(event);
    },
    setAttribute() {},
    querySelector(selector) {
      if (selector === ".bookmark-preview-copy" && this.innerHTML?.includes('class="bookmark-preview-copy"')) {
        return { replaceChildren: message => {
          this.innerHTML = this.innerHTML.replace(/(class="bookmark-preview-copy">).*?(<\/span>)/, "$1" + message + "$2");
        } };
      }
      return [".bar-title b", ".document-title"].includes(selector) ? { textContent: "" } : null;
    },
    querySelectorAll() { return []; },
    replaceChildren() { this.innerHTML = ""; }
  };
}

const browser = { addEventListener() {} };
const sandbox = vm.createContext({
  window: browser,
  document: {
    documentElement: element(),
    getElementById() { return null; },
    querySelector(id) {
      if (!elements.has(id)) elements.set(id, element());
      return elements.get(id);
    },
    addEventListener(name, handle) { handlers.set(name, handle); }
  },
  localStorage: {
    getItem(key) { return storage.get(key) ?? null; },
    setItem(key, value) {
      if (articleBookmarkStorageBlocked && key === "readerArticleBookmarks") throw Error("Test storage is full");
      storage.set(key, value);
    },
    removeItem(key) { storage.delete(key); }
  },
  URL,
  innerWidth: 1200,
  innerHeight: 848,
  setTimeout,
  clearTimeout
});

function load(name) {
  vm.runInContext(readFileSync(path.join(assets, name), "utf8"), sandbox, { filename: name });
}

async function main() {
  load("demo.js");
  let connected = false;
  let authorizationStage = "idle";
  let pendingAuthorization = null;
  let pendingConnectionCheck = null;
  let nextTranslationError = "";
  let heldTranslations = null;
  let nextArticleError = "";
  let nextPdfImport = "scan";
  let pendingPdfImport = null;
  let shell;
  const localPdf = { url: "reader-pdf:195ac571-58a1-4677-927c-e1d57e1cc101", title: "Local scan fixture",
    imageOnly: true, pageCount: 1, footnotes: [], comments: [],
    blocks: [{ id: "page-1", kind: "pdf-image", page: 1, skipTranslation: true }] };
  const done = () => new Promise(setImmediate);
  const count = action => commands.filter(command => command.action === action).length;
  const translationCount = () => count("translate") + count("translate-batch");
  const run = source => vm.runInContext(source, sandbox);
  function completeAuthorization(ok, failure = "canceled") {
    assert.ok(pendingAuthorization);
    const pending = pendingAuthorization;
    pendingAuthorization = null;
    connected = ok;
    authorizationStage = ok ? "ok" : failure;
    browser.ReaderNative.complete(pending, ok, ok ? "" : failure, "");
  }
  browser.ReaderBridge = {
    initialized() {},
    presentEShell(json) { shell = JSON.parse(json); },
    request(id, action, input) {
      const values = JSON.parse(input);
      commands.push({ action, values });
      let response;
      if (action === "feed") response = [];
      if (action === "authorization-status") response = authorizationStage;
      if (action === "connection") response = connected;
      if (action === "account-state") response = { connected, name: "Fixture Account", monthTokens: 1240 };
      if (action === "models") response = values.connectionId === "api-b" ? [{
        id: "fixture-kimi", label: "Kimi fixture", recommended: true,
        reasoningEfforts: ["budget_1024"], effortLabels: { budget_1024: "预算 1024" },
        defaultReasoningEffort: "default"
      }] : [
        { id: "fixture-current", label: "Current fixture model", recommended: true,
          reasoningEfforts: ["none", "low"], defaultReasoningEffort: "low" },
        { id: "fixture-sol", label: "Suggested fixture model",
          reasoningEfforts: ["low", "medium", "high"], defaultReasoningEffort: "low" },
        { id: "gpt-5.6-luna", label: "GPT-5.6 Luna",
          reasoningEfforts: ["none", "low", "medium", "high"], defaultReasoningEffort: "low" },
        { id: "fixture-fixed", label: "Fixed fixture model", reasoningEfforts: [], defaultReasoningEffort: "default" }
      ];
      if (action === "verify-connection") {
        assert.equal(pendingConnectionCheck, null);
        pendingConnectionCheck = id;
        return;
      }
      if (action === "pdf-library") response = [localPdf];
      if (action === "import-pdf") {
        queueMicrotask(() => {
          browser.ReaderNative.pdfProgress(42);
          assert.equal(shell.progress, 42);
          if (nextPdfImport === "cancel") pendingPdfImport = id;
          else if (nextPdfImport === "password") browser.ReaderNative.complete(id, null, "pdf_password", "需要密码");
          else browser.ReaderNative.complete(id, null, "pdf_no_text", "扫描件测试");
        });
        return;
      }
      if (action === "cancel-pdf-import") {
        const pending = pendingPdfImport;
        pendingPdfImport = null;
        queueMicrotask(() => browser.ReaderNative.complete(pending, null, "canceled", "已取消导入"));
        return;
      }
      if (action === "retry-pdf" && nextPdfImport === "password" && values.password !== "synthetic-good") {
        queueMicrotask(() => browser.ReaderNative.complete(id, null, "pdf_bad_password", "密码错误，请重试。"));
        return;
      }
      if (action === "retry-pdf") response = localPdf;
      if (action === "read-pdf" && values.url === localPdf.url) response = localPdf;
      if (action === "read-pdf-page") response = { image: "data:image/png;base64,AAAA" };
      if (action === "authorize") {
        assert.equal(pendingAuthorization, null);
        pendingAuthorization = id;
        authorizationStage = "pending";
        return;
      }
      if (["translate", "translate-batch"].includes(action)) {
        if (nextTranslationError) {
          const code = nextTranslationError;
          nextTranslationError = "";
          if (code === "expired") connected = false;
          queueMicrotask(() => browser.ReaderNative.complete(id, null, code, ""));
          return;
        }
        const result = text => `[${values.language}] ${text}`;
        response = action === "translate-batch" ? values.texts.map(result) : result(values.text);
        if (heldTranslations) {
          heldTranslations.push({ id, response, values });
          return;
        }
        if (action === "translate-batch") response.forEach((text, index) => {
          queueMicrotask(() => browser.ReaderNative.delta(id, { index, text }));
        });
      }
      if (action === "article") {
        if (nextArticleError) {
          const code = nextArticleError;
          nextArticleError = "";
          queueMicrotask(() => browser.ReaderNative.complete(id, null, code, ""));
          return;
        }
        response = { ...browser.ReaderDemo, url: values.url, footnotes: [], comments: [], commentsPending: false,
          blocks: [
            { id: "p1", kind: "paragraph", text: "Article for reader navigation." },
            { id: "p2", kind: "paragraph", text: "A second example paragraph." }
          ] };
        if (values.url.includes("/threadFixture/")) {
          response.comments = [{ id: "thread", text: "Initial comment text.", author: "Reader" }];
          response.commentsPending = true;
          response.commentsTotal = 2;
        }
        if (values.url.includes("/speedFixture/")) {
          response.blocks[0].html = '<p>Article for ' + '<a href="https://www.lesswrong.com/">reader navigation</a> '.repeat(7) + '.</p>';
        }
        if (values.url.includes("/longSpeedFixture/")) {
          response.blocks = Array.from({ length: 16 }, (_, i) => ({
            id: "p" + i, kind: "paragraph", text: "A unique test paragraph, number " + i
          }));
        }
      }
      if (action === "comments") response = {
        commentsPending: false, commentsTotal: 2,
        comments: [...values.comments, { id: "nested", parentId: "thread", depth: 1,
          text: "A reply loaded from another page.", author: "Reply author", collapsed: true }]
      };
      if (id) queueMicrotask(() => browser.ReaderNative.complete(id, response, "", ""));
    }
  };
  load("reading/e_style/shell.js");
  load("reader.js");
  await new Promise(setImmediate);
  assert.equal(shell.screen, "", "The embedded website owns the startup screen");
  assert.equal(count("feed"), 0, "Android should not load a second homepage feed");

  vm.runInContext('handle("lesswrong")', sandbox);
  assert.deepEqual(commands.at(-1), {
    action: "browse", values: { url: "https://www.lesswrong.com/" }
  });

  handlers.get("submit")({
    target: { id: "address", querySelector() { return { value: original, blur() {} }; } },
    preventDefault() {}
  });
  assert.deepEqual(commands.at(-1), { action: "browse", values: { url: original } });

  browser.ReaderNative.openFromBrowser(original, false);
  await new Promise(setImmediate);
  assert.match(elements.get("#scroll").innerHTML, /Article for reader navigation/);
  assert.ok(commands.some(({action, values}) => action === "article" && values.url === original));
  assert.match(elements.get("#topbar").innerHTML, /data-action="translate-primary"/);
  assert.match(elements.get("#topbar").innerHTML, /data-action="translation-menu"/);
  assert.match(elements.get("#topbar").innerHTML, /data-action="exit-reading"/);
  assert.match(elements.get("#topbar").innerHTML, /class="toolbar-location">\s*<button[^>]+id="toc-button"[\s\S]+class="address-display"/);
  assert.doesNotMatch(elements.get("#topbar").innerHTML, /reading-progress-row/);
  run('handle("translation-menu")');
  assert.match(elements.get("#floating").innerHTML, /data-value="original"\s+aria-pressed="true"/);
  run('handle("translation-format", "original")');
  assert.equal(count("authorize"), 0, "Original reading is available without logging in");
  assert.equal(run("translationProfile().followSystem"), true);
  browser.ReaderNative.selectWebsiteLanguage("zh-CN");
  assert.equal(run("translationProfile().followSystem"), false, "An explicit target equal to the system still pins it");
  assert.equal(JSON.parse(storage.get("preferences")).languageChosen, true);
  browser.ReaderNative.selectWebsiteLanguage("system");
  assert.equal(run("translationProfile().followSystem"), true);
  assert.equal(JSON.parse(storage.get("preferences")).language, "system");

  vm.runInContext('handle("original-page")', sandbox);
  assert.equal(commands.at(-1).action, "resume-browser");
  assert.equal(commands.at(-1).values.url, original);

  const interactive = "https://www.lesswrong.com/reviewVoting/2025?page=2";
  const extractions = count("article");
  browser.ReaderNative.openFromBrowser(interactive, true);
  assert.equal(count("article"), extractions, "Interactive pages never use article extraction");
  assert.deepEqual(commands.at(-1), { action: "inline-reading", values: { url: interactive, format: "chinese" } });
  browser.ReaderNative.websiteTool("history");
  assert.equal(shell.screen, "history");
  browser.ReaderNative.eAction("close-layer", "");
  assert.equal(commands.at(-1).action, "website-tool-closed");

  browser.ReaderNative.openFromBrowser(original, true);
  await new Promise(setImmediate);
  assert.match(elements.get("#floating").innerHTML, /登录后继续翻译本页/);
  vm.runInContext('handle("read-original")', sandbox);
  assert.match(elements.get("#scroll").innerHTML, /Article for reader navigation/);
  assert.equal(elements.get("#floating").innerHTML, "");

  assert.equal(count("authorize"), 0);
  browser.ReaderNative.openFromBrowser(original, true, true);
  await done();
  assert.equal(count("authorize"), 1);
  assert.equal(translationCount(), 0);
  assert.equal(JSON.parse(storage.get("pendingAuthorizationReading")).url, original);
  assert.deepEqual(shell.actions.map(action => action.action), ["read-original"]);
  assert.match(shell.message, /尚未收到授权结果/);
  await done();
  assert.equal(shell.title, "等待 ChatGPT 授权");
  authorizationStage = "verifying";
  browser.ReaderNative.resume();
  await done();
  assert.equal(shell.title, "正在连接 ChatGPT");
  assert.match(elements.get("#floating").innerHTML, /已收到授权结果/);
  browser.ReaderNative.authorizationProgress(pendingAuthorization, "verifying");
  await done();
  assert.equal(shell.title, "正在连接 ChatGPT");
  assert.equal(translationCount(), 0, "Verification must finish before translation is sent");
  run('handle("authorize")');
  assert.equal(count("authorize"), 1, "Only one official sign-in may be open");
  completeAuthorization(true);
  await done();
  const firstRequests = commands.filter(command => /^translate(?:-batch)?$/.test(command.action));
  const sentTexts = firstRequests.flatMap(({ values }) => values.texts || [values.text]);
  assert.equal(firstRequests[0].values.text, "Article for reader navigation.", "The first paragraph streams on its own");
  assert.equal(sentTexts.filter(text => text === "Article for reader navigation.").length, 1,
    "Completing sign-in resumes the requested translation without sending the paragraph twice");
  const afterInitialTranslation = translationCount();
  assert.match(JSON.stringify([...storage]), /\[zh-CN\] Article for reader navigation/);

  run('handle("translate-primary")');
  assert.doesNotMatch(elements.get("#floating").innerHTML, /data-value="chinese"/);
  assert.equal((elements.get("#floating").innerHTML.match(/class="translation-menu-row"/g) || []).length, 3);
  run('handle("translation-format", "compare")');
  await done();
  assert.equal(run("mode"), "compare");
  run('handle("translate-primary")');
  await done();
  assert.equal(run("mode"), "chinese");
  assert.equal(translationCount(), afterInitialTranslation, "Changing the layout reuses cached translations");
  run('handle("translation-menu"); handle("translation-languages")');
  assert.match(elements.get("#floating").innerHTML, /data-value="system"\s+aria-pressed="true"/);
  assert.equal((elements.get("#floating").innerHTML.match(/data-action="translation-language"/g) || []).length, 12);
  nextTranslationError = "expired";
  run('handle("translation-language", "ja")');
  await done();
  assert.match(elements.get("#reading-feedback").innerHTML, /重新连接 ChatGPT/);
  assert.equal(elements.get("#floating").innerHTML, "");
  assert.equal(count("authorize"), 1, "A failed background request must wait for the user to reconnect");
  const beforeRetry = translationCount();
  const scroller = elements.get("#scroll");
  const priorQueries = scroller.querySelectorAll;
  const priorLookup = sandbox.document.getElementById;
  const anchorRow = {
    dataset: { anchor: "p1" },
    getBoundingClientRect: () => ({ top: 310 - scroller.scrollTop, bottom: 430 - scroller.scrollTop, height: 120 }),
    querySelector() { return null; },
    classList: { add() {}, remove() {} }
  };
  scroller.getBoundingClientRect = () => ({ top: 0 });
  let layoutReads = 0;
  const longArticle = Array.from({length: 4096}, (_, index) => ({
    dataset: { anchor: "line-" + index },
    getBoundingClientRect() {
      layoutReads++;
      const top = index * 35 - scroller.scrollTop;
      return { top, bottom: top + 35, height: 35 };
    }
  }));
  scroller.querySelectorAll = () => longArticle;
  scroller.scrollTop = 3333 * 35 + 17;
  const located = run("currentAnchor()");
  assert.deepEqual([located.id, located.y], ["line-3333", -17]);
  assert.ok(layoutReads <= 13, "A long post should not require measuring every preceding paragraph");
  scroller.querySelectorAll = selector => selector === "[data-anchor]" ? [anchorRow] : [];
  sandbox.document.getElementById = id => id === "ra-p1" ? anchorRow : null;
  scroller.scrollTop = 335;
  run('handle("retry-auth-issue")');
  const authAnchor = JSON.parse(storage.get("pendingAuthorizationReading"));
  assert.deepEqual([authAnchor.id, authAnchor.y], ["p1", -25]);
  scroller.scrollTop = 50;
  authorizationStage = "verifying";
  browser.ReaderNative.authorizationProgress(pendingAuthorization, "verifying");
  await done();
  assert.equal(shell.title, "正在连接 ChatGPT");
  assert.deepEqual(JSON.parse(storage.get("pendingAuthorizationReading")), authAnchor);
  assert.equal(translationCount(), beforeRetry);
  completeAuthorization(true);
  await done();
  assert.equal(scroller.scrollTop, 335, "Successful authorization must restore the prior paragraph offset");
  run('changeMode("original"); preferences.auto = true');
  browser.ReaderNative.eAction("home", "");
  browser.ReaderNative.eAction("history", "");
  assert.equal(shell.screen, "history");
  const historyEntry = shell.sections[0].rows.find(row => row.value === original);
  assert.equal(historyEntry?.action, "open-history");
  scroller.scrollTop = 0;
  const beforeOriginalResume = translationCount();
  browser.ReaderNative.eAction(historyEntry.action, historyEntry.value);
  await done();
  assert.equal(scroller.scrollTop, 335, "Opening an article from history must restore its saved paragraph offset");
  assert.equal(run("mode"), "original", "Automatic translation must respect an explicitly saved original reading mode");
  assert.equal(translationCount(), beforeOriginalResume);
  run('changeMode("compare")');
  browser.ReaderNative.eAction("home", "");
  browser.ReaderNative.eAction(historyEntry.action, historyEntry.value);
  await done();
  assert.equal(run("mode"), "compare", "Automatic translation must preserve the saved comparison layout");
  run('preferences.auto = false; changeMode("chinese")');
  scroller.scrollTop = 0;
  scroller.querySelectorAll = priorQueries;
  sandbox.document.getElementById = priorLookup;
  const resumedTexts = commands.filter(command => /^translate(?:-batch)?$/.test(command.action)).slice(beforeRetry)
    .flatMap(({ values }) => values.texts || [values.text]);
  assert.deepEqual(resumedTexts, ["Article for reader navigation."],
    "Reconnect retries the unfinished lead and reuses the completed parallel batch");
  assert.match(JSON.stringify([...storage]), /\[ja\] Article for reader navigation/);

  run('delete readTranslations()["block:p2"]; drawReading()');
  nextTranslationError = "network";
  run('handle("translation-format", "compare")');
  await done();
  assert.match(elements.get("#reading-feedback").innerHTML, /网络连接失败/);
  assert.match(elements.get("#scroll").innerHTML, /\[ja\] Article for reader navigation/);
  assert.equal(elements.get("#floating").innerHTML, "");
  const beforeNetworkRetry = translationCount();
  run('handle("retry-auth-issue")');
  await done();
  assert.equal(translationCount(), beforeNetworkRetry + 1);
  assert.equal(elements.get("#reading-feedback").hidden, true);
  run('drawReading()');
  assert.match(elements.get("#scroll").innerHTML, /\[ja\] A second example paragraph/);

  for (const error of ["quota", "ineligible"]) {
    run(`translationError({ code: "${error}" }, () => {})`);
    assert.match(elements.get("#reading-feedback").innerHTML, /查看原文/);
    if (error === "quota") assert.match(elements.get("#reading-feedback").innerHTML, /继续翻译/);
    else assert.doesNotMatch(elements.get("#reading-feedback").innerHTML, /retry-auth-issue/);
    assert.match(elements.get("#scroll").innerHTML, /\[ja\] Article for reader navigation/);
    run('handle("dismiss-reading-feedback")');
  }

  connected = false;
  browser.ReaderNative.resume();
  await done();
  run('handle("translation-language", "ko")');
  assert.equal(run("layer.name"), "login");
  run('handle("authorize")');
  await done();
  assert.equal(count("authorize"), 3);
  authorizationStage = "verifying";
  browser.ReaderNative.resume();
  await done();
  assert.equal(shell.title, "正在连接 ChatGPT");
  const beforeCancel = translationCount();
  completeAuthorization(false);
  await done();
  assert.equal(translationCount(), beforeCancel, "Canceling sign-in must not send the article");
  assert.equal(elements.get("#floating").innerHTML, "");
  assert.equal(elements.get("#reading-feedback").hidden, true);

  run('handle("translation-format", "compare"); handle("authorize")');
  await done();
  completeAuthorization(false, "callback_timeout");
  await done();
  assert.match(elements.get("#reading-feedback").innerHTML, /尚未收到授权结果/);
  run('handle("retry-auth-issue")');
  await done();
  assert.equal(count("authorize"), 5, "Reconnecting starts another official attempt without an extra prompt");
  run('handle("read-original")');
  completeAuthorization(true);
  await done();
  assert.equal(run("mode"), "original");
  assert.equal(translationCount(), beforeCancel, "Choosing original reading detaches the pending translation");

  run('handle("dismiss-reading-feedback")');
  storage.set("pendingAuthorizationReading", JSON.stringify(authAnchor));
  authorizationStage = "verifying";
  browser.ReaderNative.resume();
  await done();
  assert.equal(shell.title, "正在连接 ChatGPT", "A recreated reader must recognize the active native attempt");
  assert.deepEqual(JSON.parse(storage.get("pendingAuthorizationReading")), authAnchor);
  assert.equal(count("authorize"), 5);
  connected = true;
  authorizationStage = "ok";
  browser.ReaderNative.resume();
  await done();
  assert.equal(shell.screen, "");
  assert.equal(JSON.parse(storage.get("pendingAuthorizationReading")), null);
  assert.equal(translationCount(), beforeCancel, "Restoring the reader must not start an unrequested translation");

  const settingsMarkup = () => elements.get("#floating").innerHTML;
  function finishConnectionCheck(code = "") {
    assert.ok(pendingConnectionCheck);
    const pending = pendingConnectionCheck;
    pendingConnectionCheck = null;
    browser.ReaderNative.complete(pending, code ? null : true, code, "");
  }
  browser.ReaderNative.eAction("usage", "");
  await done();
  assert.match(settingsMarkup(), /data-action="authorize"[^>]*data-value="new-account"[^>]*>更换账号/);
  const settingsAuthorizationCount = count("authorize");
  browser.ReaderNative.eAction("verify-connection", "");
  assert.match(settingsMarkup(), /正在检查连接/);
  browser.ReaderNative.eAction("verify-connection", "");
  assert.equal(count("verify-connection"), 1, "An active check suppresses duplicate requests");
  finishConnectionCheck();
  await done();
  assert.match(settingsMarkup(), /ChatGPT 连接正常/);
  assert.equal(count("authorize"), settingsAuthorizationCount);
  assert.equal(JSON.parse(storage.get("pendingAuthorizationReading")), null);
  browser.ReaderNative.eAction("verify-connection", "");
  finishConnectionCheck("network");
  await done();
  assert.match(settingsMarkup(), /检查网络后重试/);
  assert.match(settingsMarkup(), /更换账号/);
  assert.doesNotMatch(settingsMarkup(), /用 ChatGPT 登录/);
  browser.ReaderNative.eAction("verify-connection", "");
  finishConnectionCheck("expired");
  await done();
  assert.match(settingsMarkup(), /会话已失效/);
  assert.match(settingsMarkup(), /用 ChatGPT 登录/);
  assert.equal(count("authorize"), settingsAuthorizationCount, "An expired check waits for explicit login");
  browser.ReaderNative.eAction("close-layer", "");

  const unreadable = "https://www.lesswrong.com/posts/unreadable/sample";
  nextArticleError = "extraction";
  browser.ReaderNative.openFromBrowser(unreadable, true);
  await done();
  assert.deepEqual(commands.at(-1), { action: "inline-reading", values: { url: unreadable, format: "chinese" } });

  assert.equal(commands.some(({action}) => action === "external"), false);
  browser.ReaderNative.eAction("pdf-library", "");
  await done();
  assert.equal(shell.screen, "pdf-library");
  const pdfEntry = shell.rows[0];
  assert.equal(pdfEntry.value, localPdf.url);
  browser.ReaderNative.eAction(pdfEntry.action, pdfEntry.value);
  await done();
  assert.deepEqual(commands.filter(command => command.action === "read-pdf").at(-1), {
    action: "read-pdf", values: { url: localPdf.url }
  });
  assert.match(elements.get("#scroll").innerHTML, /查看本页图像/);
  browser.ReaderNative.eAction("pdf-library", "");
  await done();
  browser.ReaderNative.eAction("import-pdf", "");
  await done();
  assert.equal(shell.screen, "pdf-error");
  assert.ok(shell.actions.some(action => action.action === "pdf-image-only"));
  const beforePdf = translationCount();
  browser.ReaderNative.eAction("pdf-image-only", "");
  await done();
  assert.equal(shell.screen, "");
  assert.match(elements.get("#scroll").innerHTML, /查看本页图像/);
  assert.doesNotMatch(elements.get("#topbar").innerHTML, /data-action="translate-primary"/);
  browser.ReaderNative.eAction("open-pdf-image", "1");
  await done();
  assert.match(elements.get("#floating").innerHTML, /data:image\/png;base64/);
  assert.equal(translationCount(), beforePdf, "Importing or viewing a scan must not send it for translation");
  assert.equal(JSON.parse(storage.get("positions"))[localPdf.url].imagePage, 1);

  nextPdfImport = "cancel";
  browser.ReaderNative.eAction("import-pdf", "");
  await done();
  assert.equal(shell.screen, "pdf-importing");
  assert.ok(shell.actions.some(action => action.action === "cancel-pdf-import"));
  browser.ReaderNative.eAction("cancel-pdf-import", "");
  await done();
  assert.equal(shell.screen, "pdf-library");
  assert.equal(shell.rows.length, 1, "Canceling must not add an incomplete entry to the library");
  assert.match(shell.message, /已取消导入/);

  nextPdfImport = "password";
  browser.ReaderNative.eAction("import-pdf", "");
  await done();
  assert.equal(shell.screen, "pdf-error");
  const prompt = shell.input.prompt;
  browser.ReaderNative.eAction("pdf-retry-password", "synthetic-wrong");
  await done();
  assert.equal(shell.input.prompt, prompt, "A bad password keeps the original password editor");
  assert.equal(shell.input.busy, false);
  assert.match(shell.message, /密码错误，请重试/);
  assert.doesNotMatch(JSON.stringify([...storage]), /synthetic-wrong/);
  browser.ReaderNative.eAction("pdf-retry-password", "synthetic-good");
  await done();
  assert.equal(shell.screen, "");
  assert.doesNotMatch(JSON.stringify([...storage]), /synthetic-good/);

  browser.ReaderNative.eAction("open", browser.ReaderDemo.url);
  await done();
  let focusedWithoutScrolling = false;
  let expanded;
  const tocButton = {
    setAttribute(name, value) { if (name === "aria-expanded") expanded = value; },
    focus(options) { focusedWithoutScrolling = options?.preventScroll === true; }
  };
  let scrollTop = 270;
  let scrollWrites = 0;
  Object.defineProperty(scroller, "scrollTop", {
    get: () => scrollTop,
    set: value => { scrollTop = value; scrollWrites++; }
  });
  const chapter = {
    dataset: { anchor: "h2" },
    classList: { add() {}, remove() {} },
    getBoundingClientRect: () => ({ top: 680 - scrollTop, bottom: 720 - scrollTop, height: 40 })
  };
  const discussion = {
    dataset: { anchor: "comments" },
    getBoundingClientRect: () => ({ top: 1050 - scrollTop, bottom: 1090 - scrollTop, height: 40 })
  };
  scroller.querySelectorAll = selector => selector === "[data-anchor]" ? [chapter, discussion] : [];
  sandbox.document.getElementById = id => ({
    "toc-button": tocButton, "ra-h2": chapter, "ra-comments": discussion
  })[id] || null;
  scroller.scrollHeight = 2200;
  sandbox.innerWidth = 560;
  browser.ReaderNative.eAction("directory", "");
  assert.match(settingsMarkup(), /data-side="top"/);
  assert.match(settingsMarkup(), /文章开头/);
  assert.match(settingsMarkup(), /评论（2）/);
  assert.equal(expanded, "true");
  handlers.get("click")({ target: { closest: () => null, matches: selector => selector === "[data-overlay]" } });
  assert.equal(scrollWrites, 0, "Closing with the scrim must not write the scroll position");
  assert.equal(expanded, "false");
  assert.equal(focusedWithoutScrolling, true);
  focusedWithoutScrolling = false;
  browser.ReaderNative.eAction("directory", "");
  browser.ReaderNative.eAction("directory", "");
  assert.equal(scrollWrites, 0, "Closing with the toolbar must not write the scroll position");
  assert.equal(focusedWithoutScrolling, true);
  focusedWithoutScrolling = false;
  browser.ReaderNative.eAction("directory", "");
  assert.match(settingsMarkup(), /data-action="toc-section" data-value="h2"/);
  browser.ReaderNative.eAction("toc-section", "h2");
  assert.equal(scrollTop, 680);
  assert.equal(scrollWrites, 1, "Selecting a chapter must scroll exactly once");
  assert.equal(focusedWithoutScrolling, true);
  assert.equal(expanded, "false");
  assert.equal(run("readingProgress().label"), "目录与评论");
  assert.equal(run("readingProgress().current"), "h2");
  assert.equal(run("readingProgress().percent"), 64, "Progress uses the body's height before comments");
  browser.ReaderNative.eAction("directory", "");
  browser.ReaderNative.eAction("toc-section", "comments");
  assert.equal(scrollTop, 1050);
  assert.equal(run("readingProgress().label"), "评论");
  assert.equal(run("readingProgress().percent"), 100);
  for (const [width, height] of [[848, 1200], [1200, 848]]) {
    sandbox.innerWidth = width;
    sandbox.innerHeight = height;
    browser.ReaderNative.eAction("directory", "");
    assert.match(settingsMarkup(), /data-side="left"/);
    browser.ReaderNative.eAction("close-toc", "");
  }
  connected = true;
  browser.ReaderNative.accountState({ connected: true, name: "Fixture Account", monthTokens: 1240 });
  const topic = "https://www.lesswrong.com/posts/threadFixture/title?view=postCommentsNew";
  browser.ReaderNative.openFromBrowser(topic, true, true);
  await done();
  assert.equal(count("comments"), 1, "Reader fetches the rest of the public discussion in the background");
  assert.ok(commands.some(({ action, values }) => action.startsWith("translate")
    && (values.texts || [values.text]).includes("A reply loaded from another page.")),
  "A folded reply is translated without opening it");
  assert.doesNotMatch(scroller.innerHTML, /A reply loaded from another page/);
  run('handle("toggle-comment", "thread"); handle("toggle-comment", "nested")');
  assert.match(scroller.innerHTML, /\[ko\] A reply loaded from another page/);
  run('adviseTranslation("slow", () => true)');
  assert.match(elements.get("#reading-feedback").innerHTML, /查看建议/);
  assert.equal(elements.get("#floating").innerHTML, "", "Translation advice must leave the article interactive");
  run('handle("review-translation-advice")');
  assert.match(settingsMarkup(), /超过 18 秒/);
  run('handle("translation-advice", "models")');
  await done();
  assert.match(settingsMarkup(), /Suggested fixture model/);
  assert.notEqual(run("preferences.model"), "fixture-sol");
  run('handle("translation-advice", "switch")');
  await done();
  assert.equal(run("preferences.model"), "fixture-sol");
  run('adviseTranslation("slow", () => true)');
  assert.equal(settingsMarkup(), "", "The same delay should not interrupt the same article twice");

  run('handle("translation-settings")');
  await done();
  const effort = () => shell.sections.find(section => section.title === "推理强度");
  const selectedEffort = () => effort().rows.find(row => row.status === "selected");
  const beforeEffortChanges = translationCount();
  assert.deepEqual(effort().rows.map(row => row.value), ["default", "low", "medium", "high"]);
  assert.equal(selectedEffort().value, "low");
  run('handle("choose-effort", "medium")');
  assert.equal(selectedEffort().value, "medium");
  assert.equal(commands.findLast(command => command.action === "translation-profile").values.effort, "medium");
  run('handle("choose-effort", "none")');
  assert.equal(selectedEffort().value, "medium", "Unsupported settings are ignored");
  run('preferences.effort = "high"; handle("choose-model", "gpt-5.6-luna")');
  assert.equal(selectedEffort().value, "high", "Legacy Luna preference is preserved");
  run('handle("choose-model", "fixture-fixed")');
  assert.equal(selectedEffort().title, "模型默认");
  assert.equal(selectedEffort().action, undefined);
  run('handle("choose-model", ""); handle("choose-effort", "none")');
  assert.equal(selectedEffort().value, "none");
  run('handle("choose-model", "fixture-sol")');
  assert.equal(selectedEffort().value, "medium", "Switching back restores the model's selected strength");
  assert.equal(translationCount(), beforeEffortChanges, "An effort change does not retranslate cached content");
  await run('translateTexts([{text:"Performance settings fixture."}], "", translationProfile())');
  const batchCheck = await run(`(async () => {
    const drafts = [];
    const translated = await translateTexts(["same", "other", "same"].map(text => ({text})), "",
      translationProfile(), () => true, (index, text) => drafts.push([index, text]));
    return { drafts, translated };
  })()`);
  assert.deepEqual(commands.at(-1).values.texts, ["same", "other"]);
  assert.deepEqual(Array.from(batchCheck.drafts, item => item[0]), [0, 2, 1]);
  assert.equal(batchCheck.translated[2], batchCheck.translated[0]);
  assert.equal(commands.findLast(command => command.action === "translate").values.effort, "medium");
  run('handle("choose-effort", "default")');
  assert.equal(commands.findLast(command => command.action === "translation-profile").values.effort, "default");
  run('handle("choose-model", "fixture-sol"); handle("close-layer")');

  // Simulate a WebView word selection followed by a drag over more text.
  const rangeBlock = { dataset: { anchor: "p1" } };
  const range = {
    commonAncestorContainer: rangeBlock,
    startContainer: { parentElement: { closest: () => rangeBlock } },
    getBoundingClientRect: () => ({ top: 60, bottom: 100 })
  };
  let selectionText = "";
  const selection = {
    get rangeCount() { return selectionText ? 1 : 0; },
    getRangeAt: () => range,
    removeAllRanges: () => { selectionText = ""; },
    toString: () => selectionText
  };
  const selected = elements.get("#selection-actions");
  const originalRect = scroller.getBoundingClientRect;
  selected.style = {};
  scroller.getBoundingClientRect = () => ({ top: 0, bottom: 840 });
  scroller.contains = node => node === rangeBlock;
  browser.getSelection = () => selection;
  const choose = (text, scope = "selection") => {
    selectionText = text;
    run("updateSelectionActions()");
    browser.ReaderNative.eAction("selection-scope", scope);
    assert.equal(selectionText, "");
  };
  scroller.emit("contextmenu", { pointerType: "touch", target: { closest: () => rangeBlock },
    preventDefault() { assert.fail("The system owns touch selection"); } });
  selectionText = "Article";
  const selectionRequests = translationCount();
  run("updateSelectionActions(); updateTranslationView(active, active.blocks); drawReading()");
  assert.equal(selected.hidden, false);
  assert.equal(run("deferredArticle === active"), true, "Streaming cannot destroy the native drag handles");
  assert.equal(run("layer"), null, "The selection toolbar must not steal focus");
  assert.equal(translationCount(), selectionRequests);
  choose("Article for reader");
  assert.equal(run("deferredArticle"), null);
  run('handle("copy-selection", "p1")');
  assert.deepEqual(commands.at(-1), { action: "copy", values: { text: "Article for reader" } });
  choose("Article", "paragraph");
  run('handle("share-selection", "p1")');
  assert.deepEqual(commands.at(-1), { action: "share", values: { text: "Article for reader navigation." } });
  const cachedParagraph = run("getTranslation(active.blocks[0])");
  for (const action of ["translate-one", "explain"]) {
    choose("reader navigation");
    browser.ReaderNative.eAction(action, "p1");
    await done();
    const request = commands.findLast(command => command.action === "translate");
    assert.equal(request.values.text, "reader navigation");
    assert.equal(request.values.explain, action === "explain");
    assert.equal(run("getTranslation(active.blocks[0])"), cachedParagraph);
    browser.ReaderNative.back();
  }
  choose("reader navigation");
  run('handle("bookmark-block", "p1")');
  assert.equal(JSON.parse(storage.get("readerBookmarks"))[0].text, "reader navigation");
  run('handle("bookmark-block", "p1")');
  scroller.getBoundingClientRect = originalRect;
  delete browser.getSelection;

  run('handle("bookmarks")');
  assert.match(settingsMarkup(), /文章<\/h3>[\s\S]*收藏本文[\s\S]*段落<\/h3>/);
  assert.match(settingsMarkup(), /双击正文即可收藏文章/);
  assert.equal(storage.get("bookmarkListHintSeen"), "true");
  assert.equal(storage.has("bookmarkDoubleTapSeen"), false);
  browser.ReaderNative.back();
  const pointer = (x, interactive = "") => ({
    pointerId: 1, pointerType: "touch", isPrimary: true, button: 0, clientX: x, clientY: 400,
    target: { closest: selector => interactive && selector.includes(interactive) ? {} : null }
  });
  const tap = (x, interactive) => {
    const event = pointer(x, interactive);
    scroller.emit("pointerdown", event);
    scroller.emit("pointerup", event);
  };
  tap(225);
  tap(225, "[data-action]");
  assert.equal(storage.has("readerArticleBookmarks"), false, "Links and other interactive elements keep their normal gestures");
  for (const excluded of [".comment-list", "figure", "pre", "table", ".footnote"]) {
    tap(225, excluded);
    tap(225, excluded);
    assert.equal(storage.has("readerArticleBookmarks"), false, "Double taps leave " + excluded + " untouched");
  }
  tap(225);
  scroller.emit("pointerdown", pointer(225));
  scroller.emit("pointermove", pointer(290));
  scroller.emit("pointerup", pointer(225));
  assert.equal(storage.has("readerArticleBookmarks"), false, "A reading swipe must not save the article");

  scrollTop = 680;
  const writesBeforeBookmark = scrollWrites;
  tap(225);
  tap(225);
  const articleFavorites = () => JSON.parse(storage.get("readerArticleBookmarks") || "[]");
  const favoriteCard = elements.get("#bookmark-card");
  assert.equal(scrollWrites, writesBeforeBookmark, "Saving an article must not scroll its contents");
  assert.equal(articleFavorites()[0].url, topic);
  assert.equal(articleFavorites()[0].anchor.id, "h2");
  assert.equal(elements.get("#article-bookmark-mark").dataset.saved, "true");
  assert.match(favoriteCard.innerHTML, /双击已收藏文章[\s\S]*撤销/);
  assert.equal(storage.get("bookmarkDoubleTapSeen"), "true");
  const firstSave = articleFavorites()[0];
  browser.ReaderNative.eAction("undo-article-bookmark", "stale-operation");
  assert.equal(articleFavorites().length, 1, "A stale undo cannot delete an article");
  browser.ReaderNative.eAction("undo-article-bookmark", firstSave.operationId);
  assert.equal(articleFavorites().length, 0);
  assert.match(favoriteCard.innerHTML, /已撤销收藏/);
  articleBookmarkStorageBlocked = true;
  tap(225);
  tap(225);
  assert.equal(articleFavorites().length, 0);
  assert.equal(elements.get("#article-bookmark-mark").hidden, true);
  assert.match(favoriteCard.innerHTML, /收藏失败[\s\S]*重试/);
  articleBookmarkStorageBlocked = false;
  browser.ReaderNative.eAction("retry-article-bookmark");
  assert.equal(articleFavorites().length, 1, "Retry succeeds when storage becomes writable");
  browser.ReaderNative.eAction("undo-article-bookmark", articleFavorites()[0].operationId);
  tap(225);
  tap(225);
  tap(225);
  tap(225);
  assert.equal(articleFavorites().length, 1, "Repeated double taps must not toggle or duplicate a bookmark");
  assert.match(favoriteCard.innerHTML, /已在收藏中[\s\S]*撤销/, "A repeated gesture preserves the first undo action");
  assert.equal(count("bookmark-haptic"), 2, "Only successful new double taps trigger haptics");
  assert.equal(browser.ReaderNative.articleBookmarked(topic), true);
  const webFavorite = "https://www.lesswrong.com/posts/fixtureInline/not-extracted";
  assert.equal(browser.ReaderNative.websiteBookmark(webFavorite, "Web fallback fixture", "chinese"), "saved");
  assert.equal(browser.ReaderNative.websiteBookmark(webFavorite, "Web fallback fixture", "chinese"), "duplicate");
  assert.equal(browser.ReaderNative.websiteBookmark("https://www.lesswrong.com/", "Home", "chinese"), "failed");
  assert.equal(browser.ReaderNative.articleBookmarked(webFavorite), true);
  run('handle("bookmarks")');
  assert.match(settingsMarkup(), /data-action="open-article-bookmark"/);
  assert.doesNotMatch(settingsMarkup(), /bookmark-hint/);
  browser.ReaderNative.eAction("open-article-bookmark", encodeURIComponent(topic));
  await done();
  assert.equal(scrollTop, 680, "The saved article's reading position must be reopened");

  const nativeOpens = [];
  browser.ReaderBridge.openNavigation = (...args) => nativeOpens.push(args);
  const readingFormat = run("mode");
  const beforeNativeMenu = scrollWrites;
  run('handle("tools"); handle("tools")');
  assert.deepEqual(nativeOpens, [[topic, true, readingFormat, true, true]], "The shared native menu reflects this article's bookmark");
  assert.equal(settingsMarkup(), "", "The native menu owns the overlay");
  browser.ReaderNative.navigationClosed();
  browser.ReaderNative.eAction("bookmarks");
  assert.match(settingsMarkup(), /收藏/);
  browser.ReaderNative.back();
  assert.equal(scrollWrites, beforeNativeMenu, "Returning from an article tool must preserve its reading position");
  delete browser.ReaderBridge.openNavigation;
  run('handle("tools")');
  await done();
  assert.match(settingsMarkup(), /Fixture Account.*1,240 Token/);
  browser.ReaderNative.back();
  browser.ReaderNative.back();
  assert.equal(commands.at(-1).action, "resume-browser");
  assert.equal(commands.at(-1).values.url, topic);

  const leaving = "https://www.lesswrong.com/posts/leavingFixture/post";
  const beforeLeaving = translationCount();
  browser.ReaderNative.openFromBrowser(leaving, "compare", true);
  browser.ReaderNative.leavingForSite();
  const menu = { setAttribute() {}, focus() { throw new Error("Hidden Reader stole focus"); } };
  const readerBar = elements.get("#topbar");
  const findInBar = readerBar.querySelector;
  readerBar.querySelector = selector => selector === '[data-action="tools"]' ? menu : findInBar.call(readerBar, selector);
  sandbox.document.hidden = true;
  browser.ReaderNative.navigationClosed();
  await done();
  assert.equal(run("active"), null, "A late article response must not reopen the article after site navigation");
  assert.equal(translationCount(), beforeLeaving, "No new translation batch starts after site navigation");
  sandbox.document.hidden = false;
  sandbox.document.createElement = () => ({
    content: { querySelectorAll: selector => selector === "a[href]" ? Array.from({ length: 7 }, () => ({
      textContent: "reader navigation", getAttribute: () => "https://www.lesswrong.com/"
    })) : [] }
  });
  const speedStart = commands.length;
  browser.ReaderNative.openFromBrowser("https://www.lesswrong.com/posts/speedFixture/post", "chinese", true);
  await done();
  const speedCalls = commands.slice(speedStart).filter(c => ["translate", "translate-batch"].includes(c.action));
  assert.equal(speedCalls.length, 2, "A link in the streaming lead must not create a trailing third request");
  assert.ok(speedCalls.some(c => c.values.texts?.includes("reader navigation")));
  assert.equal(speedCalls.flatMap(c => c.values.texts || [c.values.text]).filter(t => t === "reader navigation").length, 1);
  browser.ReaderNative.leavingForSite();
  const longPost = "https://www.lesswrong.com/posts/longSpeedFixture/sample";
  const beforePreparation = count("article");
  const beforeWarm = translationCount();
  browser.ReaderNative.prepareArticle(longPost + "?key=private");
  browser.ReaderNative.prepareArticle("https://www.lesswrong.com/account");
  assert.equal(count("article"), beforePreparation);
  browser.ReaderNative.prepareArticle(longPost);
  browser.ReaderNative.prepareArticle(longPost);
  assert.equal(count("article"), beforePreparation + 1);
  assert.equal(translationCount(), beforeWarm, "Preparing public text must not translate it");
  assert.equal(run("tab"), "home");
  heldTranslations = [];
  browser.ReaderNative.openFromBrowser(longPost, "chinese", true);
  assert.equal(count("article"), beforePreparation + 1, "Opening must share the public download");
  await Promise.resolve();
  await Promise.resolve();
  assert.equal(translationCount() - beforeWarm, 4, "Keep four independent batches for this long article");
  const firstTexts = heldTranslations.map(({ values }) => (values.texts || [values.text])[0]);
  assert.deepEqual(firstTexts, Array.from({length: 4}, (_, i) => "A unique test paragraph, number " + i));
  assert.ok(heldTranslations.every(({ values }) => values.texts.length <= 6));
  const firstRun = run("translationRun");
  browser.ReaderNative.leavingForSite();
  browser.ReaderNative.openFromBrowser(longPost, "compare", true);
  await done();
  assert.equal(run("translationRun"), firstRun);
  assert.equal(translationCount() - beforeWarm, 4, "Reopening an in-flight article must not resubmit it");
  const held = heldTranslations;
  heldTranslations = null;
  for (const { id, response } of held.reverse()) browser.ReaderNative.complete(id, response, "", "");
  await done();
  assert.equal(run("active.blocks.every(b => !!getTranslation(b))"), true);
  assert.equal(run("translationRun"), null);
  assert.equal(run("pendingTranslations.size"), 0);
  const shortGroups = run(`(() => {
    const rows = active.blocks.slice(0, 4);
    const items = [
      { kind:"title", savedKey:"title", text:"Post title" },
      ...rows.map((row, index) => ({ kind:"block", row, index, savedKey:"block:" + row.id, text:row.text })),
      { kind:"block", row:rows[0], index:0, savedKey:"block:p0:link:0", text:"Link label" }
    ];
    return openingArticleBatches(items, active).map(group => group.map(item => item.savedKey).join(","));
  })()`);
  assert.deepEqual(Array.from(shortGroups), ["block:p0", "block:p1,block:p2,title,block:p3,block:p0:link:0"],
    "Stream the lead separately and put paragraphs two and three ahead of the title and link");
  const tail = run(`(() => {
    const items = [208, 220, 207, 238, 310, 159, 4, 4].map((len, i) => ({
      kind:"block", index:i, row:active.blocks[i], savedKey:"block:p" + i, text:String(i).repeat(len)
    }));
    const first = nextArticleBatch(items, active);
    const rest = items.filter(i => !first.includes(i));
    const last = nextArticleBatch(rest, active);
    return [first.length, last.length, first.concat(last).map(i => i.index).join()];
  })()`);
  assert.deepEqual(Array.from(tail), [4, 4, "0,1,2,3,4,5,6,7"], "Balance long paragraphs without dropping the last labels");
  assert.equal(count("article"), beforePreparation + 1);
  browser.ReaderNative.leavingForSite();
  browser.ReaderNative.prepareArticle(longPost);
  assert.equal(count("article"), beforePreparation + 1, "Previously saved articles do not need another warmup");

  const service = (id, revision) => browser.ReaderNative.accountState({
    connectionId: id, revision, connected: true, name: id, isPlan: false, monthTokens: 0
  });
  service("api-a", "rev-1");
  await done();
  run('changePreference("model", "fixture-sol"); changePreference("efforts", {"fixture-sol":"medium"})');
  browser.ReaderNative.openFromBrowser(original, false);
  await done();
  heldTranslations = [];
  run('translateArticle("chinese")');
  await done();
  const oldApi = heldTranslations;
  heldTranslations = null;
  assert.ok(oldApi.length > 0);
  assert.ok(oldApi.every(({ values }) => values.connectionId === "api-a" && values.revision === "rev-1"
    && values.model === "fixture-sol" && values.effort === "medium"));
  service("api-b", "rev-2");
  await done();
  assert.equal(run("translationProfile().actualModel"), "fixture-kimi");
  assert.equal(run("translationProfile().effort"), "");
  run('handle("translation-settings")');
  await done();
  assert.match(settingsMarkup(), /预算 1024/);
  assert.doesNotMatch(settingsMarkup(), /Suggested fixture model/);
  run('handle("close-layer")');
  service("api-a", "rev-3");
  await done();
  for (const { id, response } of oldApi.reverse()) browser.ReaderNative.complete(id, response, "", "");
  await done();
  assert.equal(run("translationProfile().model"), "fixture-sol");
  assert.equal(run("translationProfile().effort"), "medium");
  assert.deepEqual(Object.keys(run("readTranslations(active)")), [],
    "A late result must not reappear after switching from A to B and back to A");
  console.log("PASS: website and article routing, shared menu, directory focus, authorization, folded replies, article bookmarks, account summary, and PDF recovery.");
  console.log("PASS: per-connection models and efforts, and stale translation after A → B → A.");
}

main().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
