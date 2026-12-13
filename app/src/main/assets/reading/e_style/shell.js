"use strict";

let lastEShellPayload = "";
const eTitleStates = new Map();
let pdfPageSession = null;
let pdfPasswordPrompt = 0;
const eNativeScreens = new Set([
  "translation-settings", "history", "usage", "login", "authorizing", "auth-error", "quota",
  "pdf-importing", "pdf-error", "pdf-library"
]);

function publishEShell() {
  if (pdfPageSession && (tab !== "reading" || active?.url !== pdfPageSession.url)) pdfPageSession = null;
  if (typeof host?.presentEShell !== "function") return;
  const state = eShellState();
  floating.classList?.toggle("native-represented", !!layer && eNativeScreens.has(layer.name));
  const payload = JSON.stringify({ dark: root.dataset.theme === "dark", ...state });
  if (payload === lastEShellPayload) return;
  lastEShellPayload = payload;
  host.presentEShell(payload);
}

function eControl(action, label, value = "", primary = false) {
  return { action, label, value, primary };
}

function eTitleKey(key, url) {
  return key + "|" + url;
}

function eSetTitleState(entries, key, status) {
  for (const entry of entries) {
    const state = eTitleKey(key, entry.url);
    if (status) eTitleStates.set(state, status);
    else eTitleStates.delete(state);
  }
}

function retryFeedTitle(url) {
  const entry = feed.find(item => item.url === url);
  const profile = translationProfile();
  const key = profileKey(profile);
  const epoch = navEpoch;
  const isCurrent = () => tab === "home" && navEpoch === epoch && profileKey() === key && translatedFeed;
  if (!entry || !isCurrent() || eTitleStates.get(eTitleKey(key, url)) === "translating") return;
  withConnection(async () => {
    if (!isCurrent() || eTitleStates.get(eTitleKey(key, url)) === "translating") return;
    const item = { ...entry, text: entry.title };
    eSetTitleState([item], key, "translating");
    updateFeedView();
    try {
      const [translated] = await translateTexts([item], "Titles of LessWrong posts", profile, isCurrent);
      const storageKey = "feedTranslations:" + key;
      const existing = readLocal(storageKey, {});
      delete existing[url];
      existing[url] = { original: entry.title, text: translated };
      writeLocal(storageKey, Object.fromEntries(Object.entries(existing).slice(-120)));
      eSetTitleState([item], key, "");
    } catch (error) {
      eSetTitleState([item], key, "failed");
      if (isCurrent()) translationError(error, () => { if (isCurrent()) retryFeedTitle(url); });
    } finally { updateFeedView(); }
  }, true, isCurrent);
}

async function openPdfLibrary(cancelled = false) {
  showLayer("pdf-library", { loading: true, cancelled });
  const current = layer;
  try { current.files = await rpc("pdf-library"); }
  catch { current.error = true; }
  finally {
    current.loading = false;
    if (layer === current) renderLayer();
  }
}

function isPdfPasswordError(code) {
  return code === "pdf_password" || code === "pdf_bad_password";
}

function showPdfError(error, extra = {}) {
  showLayer("pdf-error", { ...extra, code: error.code, detail: error.detail || (extra.pdfPage
    ? "无法读取这一页。" : "无法导入这份 PDF。"),
    pdfPrompt: isPdfPasswordError(error.code) ? String(++pdfPasswordPrompt) : "" });
}

function renderPdfPasswordError(title) {
  let form = floating.querySelector("#pdf-password-form");
  if (form?.dataset.pdfPrompt !== layer.pdfPrompt) {
    const input = `<form id="pdf-password-form" class="pdf-password" data-pdf-prompt="${html(layer.pdfPrompt)}">
      <label>PDF 密码 <input type="password" required autocomplete="off"></label>
      <button class="button primary" type="submit">解锁并重试</button></form>`;
    floating.innerHTML = modal(title, layer.detail, input
      + '<progress max="100" aria-label="导入进度" hidden></progress>'
      + button("close-layer", "关闭", { style: "button quiet" }));
    form = floating.querySelector("#pdf-password-form");
  }
  if (!form) return;
  floating.querySelector(".dialog p").textContent = layer.detail || "";
  const busy = !!layer.pdfBusy;
  form.querySelector('button[type="submit"]').disabled = busy;
  const progress = floating.querySelector("progress");
  progress.hidden = !busy;
  if (busy && layer.progress >= 0) progress.value = layer.progress;
  else progress.removeAttribute("value");
  const close = floating.querySelector('[data-action="close-layer"]');
  if (close) close.textContent = busy && !layer.pdfPage ? "取消导入" : "关闭";
  if (!busy && typeof host?.presentEShell !== "function") {
    form.querySelector("input")?.focus({ preventScroll: true });
  }
}

async function openPdfImage(page, password) {
  const article = active;
  if (!article?.imageOnly || !Number.isInteger(page) || page < 1 || page > article.pageCount || layer?.pdfBusy) return;
  const credential = password ?? (pdfPageSession?.url === article.url ? pdfPageSession.password : "");
  const passwordRetry = typeof password === "string" && layer?.name === "pdf-error"
    && layer.pdfPage === page && isPdfPasswordError(layer.code);
  if (passwordRetry) {
    layer.pdfBusy = true;
    renderLayer();
  } else showLayer("pdf-page-loading", { page });
  const current = layer;
  try {
    const result = await rpc("read-pdf-page", { url: article.url, page, password: credential });
    if (active !== article || layer !== current) return;
    if (!/^data:image\/png;base64,[A-Za-z0-9+/]+=*$/.test(result?.image || "")) {
      throw { code: "pdf_unreadable", detail: "无法显示这一页。" };
    }
    if (credential) pdfPageSession = { url: article.url, password: credential };
    jump({ id: "pdf-page-" + page, y: 0 });
    markPosition(page);
    showLayer("pdf-page-image", { page, image: result.image });
  } catch (error) {
    if (active !== article || layer !== current) return;
    if (isPdfPasswordError(error.code)) pdfPageSession = null;
    if (passwordRetry && isPdfPasswordError(error.code)) {
      current.pdfBusy = false;
      current.code = error.code;
      current.detail = error.detail;
      renderLayer();
    } else showPdfError(error, { pdfPage: page });
  }
}

function eHomeState() {
  const key = profileKey();
  const saved = translatedFeed ? readLocal("feedTranslations:" + key, {}) : {};
  const last = readLocal("lastPosition", null);
  const selectedMode = preferences.readingMode || "original";
  const lastRow = last ? [{
    title: last.title, subtitle: last.section || last.heading || `上次读到 ${Math.round((last.ratio || 0) * 100)}%`,
    detail: modeLabel(last.mode, last.language), action: "resume", status: "selected"
  }] : [];
  const feedRows = feed.map(entry => {
    const translated = feedTitleTranslation(entry, saved, key);
    const status = translatedFeed && !translated ? eTitleStates.get(eTitleKey(key, entry.url)) || "" : "";
    return {
      title: translated || entry.title,
      subtitle: translated || status === "translating" ? entry.title : "",
      detail: entry.detail,
      action: "open",
      value: entry.url,
      status,
      retryAction: status === "failed" ? "retry-feed-title" : "",
      retryValue: entry.url
    };
  });
  if (!feedRows.length) {
    feedRows.push(feedState === "failed"
      ? { title: "暂时无法加载帖子", subtitle: "仍可打开 LessWrong 原站。", status: "failed", retryAction: "reload-feed" }
      : feedState === "loading" ? { title: "正在加载帖子", status: "loading" } : { title: "暂无帖子" });
  }
  const actions = [
    eControl("lesswrong", "打开原站"),
    eControl("usage", "阅读记录与用量"),
    eControl("pdf-library", "导入 PDF", "", true),
    eControl("feed-translate", connected ? "翻译标题" : "连接翻译服务并翻译标题"),
    eControl("translation-settings", "翻译模型"),
    eControl("settings", "阅读设置"),
    eControl("bookmarks", "收藏")
  ];
  if (translatedFeed) actions.push(eControl("feed-original", "显示原题"));
  return {
    screen: "home",
    title: "READER",
    status: `LESSWRONG READER · ${modeLabel(selectedMode)} · ${selectedMode === "compare" && innerWidth >= 980 && innerWidth > innerHeight ? "双栏阅读" : "阅读模式"}`,
    message: feedRun ? "正在翻译帖子标题" : feedState === "loading" ? "正在同步 LessWrong 帖子" : `LESSWRONG · ${feed.length} 篇帖子`,
    actions,
    sections: [
      ...(lastRow.length ? [{ title: "继续阅读", rows: lastRow }] : []),
      { title: "首页帖子聚合", rows: feedRows }
    ]
  };
}

function eHistoryRows() {
  return Object.values(positions).filter(item => item?.url)
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0)).slice(0, 60)
    .map(item => ({
      title: item.title,
      subtitle: item.section || item.heading || `上次读到 ${Math.round((item.ratio || 0) * 100)}%`,
      detail: [isPdfAddress(item.url) ? "PDF" : "LESSWRONG", modeLabel(item.mode, item.language)].join(" · "),
      action: "open-history",
      value: item.url
    }));
}

function eUsageSections(current) {
  const stats = current.stats;
  const number = new Intl.NumberFormat("zh-CN");
  const format = count => Number.isFinite(count) ? number.format(count) : "未记录";
  const tokenDetail = day =>
    `输入 ${format(day.inputTokens)} · 输出 ${format(day.outputTokens)} · 总计 ${format(day.totalTokens)} Token`;
  const measuredRow = (title, day) => {
    const missing = day.requests - day.usageReportedRequests;
    return {
      title,
      subtitle: `${format(day.requests)} 次请求 · 翻译 ${format(day.translateRequests)} · 解释 ${format(day.explainRequests)}`,
      detail: day.usageReportedRequests > 0
        ? tokenDetail(day) + (missing > 0 ? ` · ${format(missing)} 次未返回完整 Token` : "")
        : "接口尚未返回完整 Token"
    };
  };
  const rows = current.loading ? [{ title: "正在读取本机记录", status: "loading" }]
    : current.error ? [{ title: "暂时无法读取用量", status: "failed", retryAction: "usage" }]
      : stats?.measured?.days?.length ? [
        measuredRow("本机合计", stats.measured),
        ...stats.measured.days.map(day => measuredRow(day.date, day))
      ] : [{ title: "暂无本机实际请求记录" }];
  const sections = [{ role: "measured", title: "来源：本机实际请求日志", rows }];
  if (stats?.models?.length) {
    sections.push({ role: "models", title: "当前连接本月 · 按模型", rows: stats.models.map(model => ({
      title: model.model,
      subtitle: format(model.requests) + " 次请求 · " + format(model.totalTokens) + " Token",
      detail: model.incomplete || model.unreported
        ? format(model.incomplete) + " 次未完成 · " + format(model.unreported) + " 次未报告完整用量" : ""
    })) });
  }
  if (Array.isArray(stats?.legacy) && stats.legacy.length) {
    sections.push({
      role: "legacy", title: "历史记录 · 格式较旧",
      rows: [{ title: "格式较旧，可能不包含完整 Token 统计" }, ...stats.legacy.map(day => ({
        title: day.date,
        subtitle: Number.isFinite(day.requests) ? `${format(day.requests)} 次请求` : "请求次数未记录",
        detail: tokenDetail(day)
      }))]
    });
  }
  if (!multiProvider || account.isPlan && connected) sections.push({
    role: "plan", title: "ChatGPT 账号计划",
    rows: [{ title: "前往 ChatGPT 账号页查看实时余额", subtitle: "设置 → 用量", action: "chatgpt-usage" }]
  });
  return sections;
}

function eShellState() {
  const type = layer?.name;
  const close = eControl("close-layer", "返回");
  if (type && !eNativeScreens.has(type)) return { screen: "" };
  if (type === "translation-settings") {
    const current = translationProfile();
    const recommended = models.find(item => item.recommended);
    const currentModel = models.find(item => item.id === current.model) || (!current.model ? recommended : null);
    const choices = [{
      title: recommended ? "自动 · " + recommended.label : "自动选择推荐模型",
      action: "choose-model", value: "", status: current.model ? "" : "selected"
    }, ...models.map(item => ({
      title: item.label + (item.verified === false ? "（待验证）" : ""), status: current.model === item.id ? "selected" : "",
      action: "choose-model", value: item.id
    }))];
    if (layer.loading) choices.push({ title: "正在加载可用模型", status: "loading" });
    if (layer.error) choices.push({ title: "暂时无法获取模型", status: "failed", retryAction: "translation-settings" });
    const sections = [
      { title: "推理强度", rows: translationEffortRows(current, currentModel) },
      { title: "翻译模型", rows: choices }
    ];
    return {
      screen: type, title: "翻译模型", status: "LESSWRONG READER · 翻译设置",
      message: `当前模型 ${currentModel?.label || current.model || "自动推荐"}`,
      actions: connected ? [close, eControl("authorize", "切换翻译服务")] : [close, eControl("connect-models", "连接翻译服务", "", true)],
      sections
    };
  }
  if (type === "history") {
    const history = eHistoryRows();
    return {
      screen: type, title: "阅读记录", status: "LESSWRONG READER · 阅读记录",
      actions: [close, eControl("usage", "查看本机用量")],
      sections: [{ title: "阅读记录", rows: history.length ? history : [{ title: "还没有阅读记录" }] }]
    };
  }
  if (type === "usage") {
    const accountActions = layer.checkingConnection ? [] : connected ? [
      eControl("verify-connection", "检查连接"), eControl("authorize", "管理翻译服务")
    ] : [eControl("authorize", "连接翻译服务", "", true)];
    const service = account.isPlan ? "ChatGPT 套餐" : (account.name || account.provider || "当前翻译服务")
      .replace(/([^\s@])[^\s@]*@[^\s@]+/g, "$1•••");
    const today = new Date();
    const month = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}`;
    const days = layer.stats?.measured?.days;
    const hasTranslationRequests = days?.some(day => day.date?.startsWith(month) && day.translateRequests > 0);
    const reported = Number.isFinite(account.monthTokens) && account.monthTokens > 0;
    const total = reported ? new Intl.NumberFormat("zh-CN").format(account.monthTokens) + " Token"
      : !Array.isArray(days) ? "暂不可用"
        : hasTranslationRequests ? "本月尚无完整的翻译用量" : "本月还没有翻译";
    const monthSection = connected && !layer.loading && !layer.error ? [{
      role: "month", title: "本机本月翻译", rows: [{ title: total,
        detail: "仅统计当前连接中报告了完整用量的翻译请求。" }]
    }] : [];
    return {
      screen: type, title: "翻译用量", status: "LESSWRONG READER · 本机用量",
      message: layer.connectionNotice || `${service} · 统计来自这台设备`,
      actions: [close, ...accountActions],
      sections: [...monthSection, ...eUsageSections(layer)]
    };
  }
  if (type === "pdf-importing") return {
    screen: type, title: "导入 PDF", status: "LESSWRONG READER · PDF",
    message: "文字提取在设备本机完成。只有主动点击翻译时，才会把文字发送给当前翻译服务。",
    progress: Number.isFinite(layer.progress) ? layer.progress : -1,
    actions: [eControl("cancel-pdf-import", "取消导入")]
  };
  if (type === "pdf-library") return {
    screen: type, title: "PDF 文库", status: "LESSWRONG READER · PDF",
    message: layer.cancelled ? "已取消导入。" : "文字在本机提取，选择翻译后才发送给当前翻译服务。",
    actions: [close, eControl("import-pdf", "选择 PDF", "", true)],
    rows: layer.loading ? [{ title: "正在读取本机文库", status: "loading" }]
      : layer.error ? [{ title: "暂时无法读取文库", status: "failed", retryAction: "pdf-library" }]
        : layer.files?.length ? layer.files.map(file => ({
          title: file.title, subtitle: `${file.pageCount} 页 · ${file.imageOnly ? "页面图像" : "可选取文字"}`,
          action: "open-history", value: file.url
        })) : [{ title: "还没有导入的 PDF" }]
  };
  if (type === "pdf-error") {
    const password = isPdfPasswordError(layer.code);
    const actions = [layer.pdfBusy && !layer.pdfPage ? eControl("cancel-pdf-import", "取消导入") : close];
    if (!layer.pdfBusy) {
      if (!layer.pdfPage) actions.push(eControl("import-pdf", "选择其他文件"));
      else if (!password) actions.push(eControl("open-pdf-image", "重试", String(layer.pdfPage)));
    }
    if (layer.code === "pdf_no_text") actions.push(eControl("pdf-image-only", "仍要导入 · 仅查看原始页面图像", "", true));
    if (password) actions.push(eControl("pdf-retry-password", "解锁并重试", "", true));
    return {
      screen: type, title: layer.code === "pdf_no_text" ? "扫描件 PDF" : password ? "PDF 需要密码" : "无法导入 PDF",
      status: "LESSWRONG READER · PDF", message: layer.detail,
      ...(password ? { input: { label: "PDF 密码", placeholder: "输入密码", password: true,
        prompt: layer.pdfPrompt, busy: !!layer.pdfBusy } } : {}),
      ...(layer.pdfBusy ? { progress: Number.isFinite(layer.progress) ? layer.progress : -1 } : {}),
      actions
    };
  }
  if (type) {
    const readingAction = layer.returnPanel?.name === "usage" ? eControl("usage", "返回用量") : eControl("read-original", "查看原文");
    const [issueTitle, issueMessage, retryLabel] = authIssueDetails(layer.code);
    const auth = {
      login: ["连接翻译服务", "选择连接后继续翻译本页。", [eControl("close-layer", "取消"), eControl("authorize", "选择翻译服务", "", true)]],
      authorizing: [...authorizationProgressCopy(layer.verifying), [eControl("read-original", "继续看原文")]],
      quota: ["翻译额度已用尽", "已生成的译文可继续阅读。", [readingAction, eControl("usage", "查看本机用量")]]
    };
    const [title, message, actions] = auth[type] || [
      issueTitle, issueMessage, [readingAction, ...(retryLabel && layer.retry
        ? [eControl("retry-auth-issue", retryLabel, "", true)] : [])]
    ];
    return { screen: type, title, message, status: "LESSWRONG READER · CHATGPT", actions };
  }
  if (tab === "home") return host ? { screen: "" } : eHomeState();
  if (host && returnToWeb && (tab === "loading" || tab === "failed")) return { screen: "" };
  if (tab === "loading") return { screen: "loading", title: "正在提取正文", status: "LESSWRONG READER · 高级阅读", progress: -1 };
  if (tab === "failed") return {
    screen: "failed", title: banner === "network" ? "网络连接失败" : "暂无法解析此页面正文",
    status: "LESSWRONG READER · 阅读",
    message: banner === "network" ? "恢复网络连接后可以重试。" : "可以在浏览器中打开原文。",
    actions: isPdfAddress(lookupAddress) ? [eControl("back", "返回"), eControl("import-pdf", "重新导入", "", true)]
      : [eControl("back", "返回"), eControl("original-page", "在浏览器中打开原文"),
        ...(banner === "network" ? [eControl("retry-article", "重试", "", true)] : [])]
  };
  return { screen: "" };
}
