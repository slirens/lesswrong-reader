"use strict";

const topbar = document.querySelector("#topbar");
const rail = document.querySelector("#sidebar");
const scroller = document.querySelector("#scroll");
const floating = document.querySelector("#floating");
const toast = document.querySelector("#toast");
const bookmarkCard = document.querySelector("#bookmark-card");
const articleBookmarkMark = document.querySelector("#article-bookmark-mark");
const articleBookmarkStatus = document.querySelector("#article-bookmark-status");
const root = document.documentElement;
const example = window.ReaderDemo;
const host = window.ReaderBridge;
const multiProvider = host?.multiProvider?.() === true;
const calls = new Map();
const articles = new Map();
const translationCache = new Map();
const translationJobs = new Map();
const pendingTranslations = new Map();
const languages = {"zh-CN":"简体中文","zh-TW":"繁體中文","en":"English","ja":"日本語","ko":"한국어","es":"Español","de":"Deutsch","fr":"Français","ru":"Русский","pt":"Português","id":"Bahasa Indonesia"};

function resolveReaderLocale(tag) {
  const normalized = String(tag || "").toLowerCase().replaceAll("_", "-");
  const [base] = normalized.split("-");
  if (base === "zh") return /-hant\b/.test(normalized) ||
    (!/-hans\b/.test(normalized) && /-(tw|hk|mo)\b/.test(normalized)) ? "zh-TW" : "zh-CN";
  if (base === "in") return "id";
  return Object.hasOwn(languages, base) ? base : "en";
}

const systemLanguage = resolveReaderLocale(host?.systemLanguage?.() || window.navigator?.language || "zh-CN");
root.lang = systemLanguage;
// The interface follows the device. A manual translation target never changes the UI.
const readerStrings = {
  doubleSaved: ["双击已收藏文章","點兩下已收藏文章","Double-tap saved this post","ダブルタップで記事を保存しました","두 번 탭하여 글을 저장했습니다","Artículo guardado con dos toques","Artikel per Doppeltipp gespeichert","Article enregistré par double appui","Статья сохранена двойным касанием","Artigo salvo com dois toques","Artikel disimpan dengan ketukan ganda"],
  alreadySaved: ["已在收藏中","已在收藏中","Already saved","保存済みです","이미 저장됨","Ya guardado","Bereits gespeichert","Déjà enregistré","Уже сохранено","Já salvo","Sudah disimpan"],
  saveFailed: ["收藏失败","收藏失敗","Could not save","保存できませんでした","저장 실패","No se pudo guardar","Speichern fehlgeschlagen","Échec de l’enregistrement","Не удалось сохранить","Falha ao salvar","Gagal menyimpan"],
  bookmarks: ["收藏","收藏","Bookmarks","ブックマーク","북마크","Marcadores","Lesezeichen","Favoris","Закладки","Favoritos","Markah"],
  articles: ["文章","文章","Articles","記事","글","Artículos","Artikel","Articles","Статьи","Artigos","Artikel"],
  passages: ["段落","段落","Passages","抜粋","문단","Pasajes","Textstellen","Extraits","Отрывки","Trechos","Kutipan"],
  savePost: ["收藏本文","收藏本文","Save post","記事を保存","글 저장","Guardar artículo","Artikel speichern","Enregistrer l’article","Сохранить статью","Salvar artigo","Simpan artikel"],
  emptyBookmarks: ["暂无收藏","尚無收藏","Nothing saved yet","まだありません","아직 저장한 항목이 없습니다","Nada guardado aún","Noch nichts gespeichert","Aucun favori","Пока пусто","Nada salvo ainda","Belum ada yang disimpan"],
  author: ["作者回应","作者回覆","Author","著者","작성자","Autor","Autor","Auteur","Автор","Autor","Penulis"],
  reference: ["正文引用","內文引用","Referenced","引用","인용","Cita","Zitiert","Citation","Цитата","Citação","Kutipan"],
  reader: ["读者评论","讀者留言","Reader","読者","독자","Lector","Leser","Lecteur","Читатель","Leitor","Pembaca"],
  expand: ["展开","展開","Show","表示","펼치기","Mostrar","Anzeigen","Afficher","Показать","Mostrar","Tampilkan"],
  collapse: ["收起","收合","Hide","非表示","접기","Ocultar","Ausblenden","Masquer","Скрыть","Ocultar","Sembunyikan"],
  empty: ["此页暂无可显示的评论。","目前沒有可顯示的留言。","No comments to show.","コメントはありません。","표시할 댓글이 없습니다.","No hay comentarios.","Keine Kommentare vorhanden.","Aucun commentaire.","Пока нет комментариев.","Nenhum comentário.","Belum ada komentar."],
  translating: ["正在翻译本段…","正在翻譯這一段…","Translating…","翻訳中…","번역 중…","Traduciendo…","Übersetzung läuft…","Traduction…","Идёт перевод…","Traduzindo…","Menerjemahkan…"],
  translate: ["翻译","翻譯","Translate","翻訳","번역","Traducir","Übersetzen","Traduire","Перевести","Traduzir","Terjemahkan"],
  original: ["原文","原文","Original","原文","원문","Original","Original","Original","Оригинал","Original","Teks asli"],
  compare: ["译文对照","譯文對照","Bilingual","対訳","대역","Bilingüe","Zweisprachig","Bilingue","Два языка","Bilíngue","Dwibahasa"],
  target: ["目标语言","目標語言","Target language","翻訳先の言語","도착어","Idioma de destino","Zielsprache","Langue cible","Язык перевода","Idioma de destino","Bahasa tujuan"],
  system: ["跟随系统","跟隨系統","Follow system","システムに合わせる","시스템 설정 따르기","Usar idioma del sistema","Systemsprache","Langue du système","Язык системы","Idioma do sistema","Ikuti sistem"],
  exit: ["退出阅读模式","退出閱讀模式","Exit reader","閲覧を終了","읽기 모드 종료","Salir del lector","Lesemodus beenden","Quitter la lecture","Выйти из режима чтения","Sair da leitura","Keluar dari mode baca"],
  toc: ["目录与评论","目錄與留言","Contents & comments","目次とコメント","목차 및 댓글","Índice y comentarios","Inhalt und Kommentare","Plan et commentaires","Разделы и комментарии","Índice e comentários","Daftar isi dan komentar"],
  contents: ["目录","目錄","Contents","目次","목차","Índice","Inhalt","Sommaire","Разделы","Índice","Daftar isi"],
  start: ["文章开头","文章開頭","Start of article","記事の冒頭","글 처음","Inicio del artículo","Artikelanfang","Début de l’article","Начало статьи","Início do artigo","Awal artikel"],
  comments: ["评论","留言","Comments","コメント","댓글","Comentarios","Kommentare","Commentaires","Комментарии","Comentários","Komentar"],
  options: ["阅读方式","閱讀方式","Reading options","表示方法","읽기 옵션","Opciones de lectura","Leseoptionen","Options de lecture","Режим чтения","Opções de leitura","Opsi baca"],
  tools: ["站点与工具","網站與工具","Site and tools","サイトとツール","사이트 및 도구","Sitio y herramientas","Website und Werkzeuge","Site et outils","Сайт и инструменты","Site e ferramentas","Situs dan alat"],
  close: ["关闭","關閉","Close","閉じる","닫기","Cerrar","Schließen","Fermer","Закрыть","Fechar","Tutup"],
  back: ["返回","返回","Back","戻る","뒤로","Volver","Zurück","Retour","Назад","Voltar","Kembali"],
  address: ["网页地址","網頁網址","Web address","ウェブアドレス","웹 주소","Dirección web","Webadresse","Adresse web","Адрес страницы","Endereço","Alamat web"],
  explain: ["解释","解釋","Explain","解説","설명","Explicar","Erklären","Expliquer","Объяснить","Explicar","Jelaskan"],
  save: ["收藏","收藏","Save","保存","저장","Guardar","Speichern","Enregistrer","Сохранить","Salvar","Simpan"],
  unsave: ["取消收藏","取消收藏","Unsave","保存を解除","저장 취소","Quitar","Entfernen","Retirer","Убрать","Remover","Hapus"],
  paragraph: ["整段","整段","Whole paragraph","段落全体","전체 문단","Párrafo completo","Ganzer Absatz","Paragraphe entier","Весь абзац","Parágrafo inteiro","Seluruh paragraf"],
  copy: ["复制","複製","Copy","コピー","복사","Copiar","Kopieren","Copier","Копировать","Copiar","Salin"],
  share: ["分享","分享","Share","共有","공유","Compartir","Teilen","Partager","Поделиться","Compartilhar","Bagikan"],
  copied: ["已复制","已複製","Copied","コピーしました","복사됨","Copiado","Kopiert","Copié","Скопировано","Copiado","Disalin"],
  saved: ["已收藏","已收藏","Saved","保存しました","저장됨","Guardado","Gespeichert","Enregistré","Сохранено","Salvo","Disimpan"],
  unsaved: ["已移除","已移除","Removed","削除しました","삭제됨","Eliminado","Entfernt","Retiré","Удалено","Removido","Dihapus"],
  working: ["处理中…","處理中…","Working…","処理中…","처리 중…","Procesando…","In Bearbeitung…","En cours…","Обработка…","Processando…","Memproses…"],
  selection: ["选中文字","選取文字","Selection","選択範囲","선택 영역","Selección","Auswahl","Sélection","Выделенный текст","Seleção","Pilihan"],
  connect: ["连接翻译服务","連接翻譯服務","Connect a translation service","翻訳サービスに接続","번역 서비스 연결","Conecta un servicio","Übersetzungsdienst verbinden","Connecter un service","Подключить сервис перевода","Conectar serviço de tradução","Hubungkan layanan terjemahan"],
  bookmarkHint: ["双击正文即可收藏文章","輕點內文兩下即可收藏文章","Double-tap the text to save this post","本文をダブルタップして保存","본문을 두 번 탭하여 저장","Toca dos veces para guardar el artículo","Zum Speichern zweimal auf den Text tippen","Touchez deux fois le texte pour enregistrer l’article","Дважды коснитесь текста, чтобы сохранить статью","Toque duas vezes no texto para salvar o artigo","Ketuk teks dua kali untuk menyimpan artikel"],
  sample: ["示例文章","範例文章","Sample essay","サンプル記事","예시 글","Texto de ejemplo","Beispielartikel","Exemple d’article","Пример статьи","Artigo de exemplo","Contoh artikel"],
  translated: ["译文","譯文","Translation","訳文","번역문","Traducción","Übersetzung","Traduction","Перевод","Tradução","Terjemahan"],
  end: ["正文已读完","內文已讀完","End of article","記事の終わり","본문 끝","Fin del artículo","Ende des Artikels","Fin de l’article","Конец статьи","Fim do artigo","Akhir artikel"],
  retry: ["重试","重試","Retry","再試行","다시 시도","Reintentar","Erneut versuchen","Réessayer","Повторить","Tentar novamente","Coba lagi"],
  undo: ["撤销","復原","Undo","元に戻す","실행 취소","Deshacer","Rückgängig","Annuler","Отменить","Desfazer","Urungkan"],
};
const localeIndex = Object.keys(languages).indexOf(systemLanguage);
function ui(key) { return readerStrings[key][localeIndex]; }

const reasoningEfforts = { default: "模型默认", none: "关闭推理", minimal: "极低", low: "低 · 快速",
  medium: "中 · 均衡", high: "高", xhigh: "很高", max: "最高" };
const defaults = { theme: "system", size: "medium", leading: "comfortable", auto: false, language: "system", model: "", efforts: {} };
const savedPreferences = readLocal("preferences", {});
const preferences = { ...defaults, ...savedPreferences };
// Earlier builds wrote zh-CN on every settings change, even without a language choice.
if ((!savedPreferences.languageChosen && preferences.language === "zh-CN") ||
    !Object.hasOwn(languages, preferences.language)) preferences.language = "system";
if (!savedPreferences.theme && savedPreferences.dark === true) preferences.theme = "dark";
const systemTheme = window.matchMedia?.("(prefers-color-scheme: dark)");
let androidSystemDark;
const loadedBookmarks = readLocal("readerBookmarks", []);
let bookmarks = Array.isArray(loadedBookmarks) ? loadedBookmarks : [];
const loadedArticleBookmarks = readLocal("readerArticleBookmarks", []);
let articleBookmarks = Array.isArray(loadedArticleBookmarks) ? loadedArticleBookmarks.filter(item => item?.url) : [];
const shownBookmarkTips = new Set();
function firstBookmarkTip(key) {
  if (shownBookmarkTips.has(key) || readLocal(key, false)) return false;
  shownBookmarkTips.add(key);
  writeLocal(key, true);
  return true;
}
let bookmarkCardTimer;
let bookmarkMarkTimer;
let bookmarkFeedback = null;
let bookmarkOperation = 0;
let bookmarkWritePending = null;
let bookmarkHover = false;
let bookmarkContact = false;
const commentTrees = new WeakMap();
const visibleParagraphs = new Set();
let paragraphObserver;
let counter = 0;
let toastTimer;
let resizeFrame;
let positionTimer;
let connected = false;
let account = {};
let catalogLoad;
let websiteToolOpen = false;
let nativeNavigationOpen = false;
let sourceAddress = "";
let adviceShown = new Set();
let commentRequest = null;
let awaitingAuthorization = false;
let authorizationPoll;
let readingIssue = null;
let pendingTranslationAdvice = null;
let readingHintRow = null;
let translationRun = null;
let preparedArticle = null;
let active = null;
let retainedTranslations = null;
let tab = "home";
let mode = "original";
let navEpoch = 0;
let toastEpoch = 0;
let keepAnchor = null;
let selectedSection = null;
let openFootnote = null;
let layer = null;
let positions = readLocal("positions", {});
let historyStack = [];
let returnToWeb = false;
let homeFromBrowser = false;
const cachedFeed = readLocal("cachedFeed", []);
let feed = Array.isArray(cachedFeed) ? cachedFeed : [];
let feedState = feed.length ? "ready" : "loading";
let feedEpoch = 0;
let translatedFeed = false;
let feedRun = null;
let translateWhenFeedReady = false;
let authorizeWhenFeedReady = false;
let models = [];
let homeToolsCollapsed = false;
let lookupAddress;
let translateAfterLoad = false;
let readingModeAfterLoad;
let authorizeAfterLoad = false;
let referenceHistory = [];
let expandedComments = new Set();
let continued = null;
const selectionActions = document.querySelector("#selection-actions");
let deferredArticle = null;
let selectionFrame = null;
let titleInput = "";
let banner = "";

function readLocal(name, fallback) {
  try { return JSON.parse(localStorage.getItem(name)) ?? fallback; }
  catch { return fallback; }
}

function writeLocal(name, value) {
  try { localStorage.setItem(name, JSON.stringify(value)); return true; }
  catch { return false; }
}

function rpc(action, values = {}, onUpdate) {
  if (!host) {
    if (action === "connection") return Promise.resolve(false);
    return Promise.reject({ code: "unsupported", detail: "请在安卓应用中使用此功能。" });
  }
  return new Promise((resolve, reject) => {
    const id = ++counter;
    calls.set(id, { resolve, reject, onUpdate });
    host.request(id, action, JSON.stringify(values));
  });
}

function tell(action, values = {}) {
  host?.request(0, action, JSON.stringify(values));
}

window.ReaderNative = {
  complete(id, result, code, detail) {
    const call = calls.get(id);
    if (!call) return;
    calls.delete(id);
    if (code) call.reject({ code, detail });
    else call.resolve(result);
  },
  delta(id, text) { calls.get(id)?.onUpdate?.(text); },
  authorizationProgress(id, phase) { calls.get(id)?.onUpdate?.(phase); },
  prepareArticle(url) {
    if (!connected || tab === "loading" || !isLessWrongPost(url) || !url.startsWith("https://")) return;
    const canonical = normalizedAddress(url);
    if (!canonical || /[?#]/.test(canonical) || readCached(canonical)) return;
    if (preparedArticle && Date.now() < preparedArticle.expires &&
        (preparedArticle.pending || preparedArticle.url === canonical)) return;
    // Share the normal public extraction with a subsequent tap. No history or model input until then.
    const slot = { url: canonical, pending: true, expires: Date.now() + 90_000 };
    preparedArticle = slot;
    slot.request = rpc("article", { url: canonical });
    slot.request.then(() => { slot.pending = false; }, () => {
      if (preparedArticle === slot) preparedArticle = null;
    });
  },
  openFromBrowser(address, format, direct = false) {
    const readingMode = format === true ? "chinese" : format === false ? "original" : format;
    if (isLessWrongPost(address)) openArticle(address, { fromWeb: true, readingMode, direct });
    else tell("inline-reading", { url: address, format: readingMode });
  },
  selectWebsiteLanguage(language) {
    if ((language === "system" || Object.hasOwn(languages, language)) && language !== preferences.language) changePreference("language", language);
  },
  accountState: updateAccount,
  applySuggestedModel(id) { if (typeof id === "string" && id.length <= 128) changePreference("model", id); },
  websiteTool(action) {
    if (!["settings","history","bookmarks","usage","pdf-library","translation-settings","import-pdf","authorize","new-account"].includes(action)) return;
    markPosition();
    navEpoch++;
    active = null;
    continued = null;
    layer = null;
    tab = "home";
    websiteToolOpen = true;
    draw();
    if (action === "new-account") authorize(true);
    else handle(action);
  },
  eAction(action, value) { handle(action, value); },
  articleBookmarked(address) {
    return isLessWrongPost(address) && !!findArticleBookmark(address);
  },
  websiteBookmark(address, title, format) {
    if (!isLessWrongPost(address)) return "failed";
    return storeArticleBookmark({
      url: address, title: typeof title === "string" && title.trim() ? title.slice(0, 400) : address,
      mode: ["original", "chinese", "compare"].includes(format) ? format : "original"
    }).result;
  },
  leavingForSite: leaveForWebsite,
  navigationClosed() {
    nativeNavigationOpen = false;
    const menu = topbar.querySelector('[data-action="tools"]');
    menu?.setAttribute("aria-expanded", "false");
    if (!layer && tab !== "home" && !document.hidden && document.visibilityState !== "hidden") {
      menu?.focus({ preventScroll: true });
    }
  },
  systemTheme(dark) {
    androidSystemDark = !!dark;
    if (preferences.theme === "system") {
      applyPreferences();
      publishEShell();
    }
  },
  fontScale(scale) {
    const zoom = Number(scale);
    if (!Number.isFinite(zoom) || zoom < 0.75 || zoom > 3) return;
    root.style.setProperty("--reader-ui-scale", String(zoom));
    root.dataset.readerLargeText = String(zoom >= 1.25);
    queueResize();
  },
  pdfProgress(progress) {
    if (layer?.name === "pdf-importing" || layer?.pdfBusy && !layer.pdfPage) {
      layer.progress = progress;
      renderLayer();
    }
  },
  sharedAuthorization(accepted) { completeSharedAuthorization(accepted); },
  back() { if (tab === "home" && !layer && !homeFromBrowser) tell("exit"); else goBack(); },
  resize() { queueResize(); },
  resume() { refreshAuthorization(); },
  notice(message) { announce(message); }
};

function html(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
}

function button(action, text, options = {}) {
  const { style = "button", value, name, expanded, pressed, disabled } = options;
  const attributes = [
    value !== undefined ? `data-value="${html(value)}"` : "",
    name ? `aria-label="${html(name)}" title="${html(name)}"` : "",
    expanded !== undefined ? `aria-expanded="${expanded}"` : "",
    pressed !== undefined ? `aria-pressed="${pressed}"` : "",
    disabled ? "disabled" : ""
  ].join(" ");
  return `<button type="button" class="${style}" data-action="${action}" ${attributes}>${html(text)}</button>`;
}

function icon(action, glyph, name, options = {}) {
  return button(action, glyph, { style: "icon", name, ...options });
}

const readerIcons = {
  panel: '<path class="reader-side-fill" d="M4 5a1 1 0 0 1 1-1h3v16H5a1 1 0 0 1-1-1z"/><rect x="3" y="3" width="18" height="18" rx="2"/><path d="M9 3v18"/>',
  down: '<path d="m6 9 6 6 6-6"/>',
  right: '<path d="m9 18 6-6-6-6"/>',
  close: '<path d="m18 6-12 12M6 6l12 12"/>',
  check: '<path d="m20 6-11 11-5-5"/>',
  bookmark: '<path d="m19 21-7-4-7 4V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/>'
};

function readerIcon(name, size = 24) {
  return `<svg class="reader-tool-icon" width="${size}" height="${size}" viewBox="0 0 24 24"
    fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round"
    stroke-linejoin="round" aria-hidden="true" focusable="false">${readerIcons[name]}</svg>`;
}

function normalizedAddress(value) {
  const text = String(value ?? "").trim();
  if (!text) return null;
  if (text === example.url || isPdfAddress(text)) return text;
  try {
    const url = new URL(text.includes("://") ? text : "https://" + text);
    if (!["http:", "https:"].includes(url.protocol) || !url.hostname || url.username || url.password) return null;
    if (url.hostname === "lesswrong.com") url.hostname = "www.lesswrong.com";
    if (url.hostname === "www.lesswrong.com" && url.pathname !== "/") {
      url.searchParams.delete("utm_source");
      url.searchParams.delete("utm_medium");
      url.searchParams.delete("utm_campaign");
    }
    return url.href;
  } catch { return null; }
}

function browseAddress(input) {
  const address = normalizedAddress(input);
  if (!address || address === example.url || isPdfAddress(address)) {
    announce("请输入有效的网页链接。");
    return;
  }
  markPosition();
  if (tab === "home") {
    navEpoch++;
    stopFeedTranslation();
  }
  tell("browse", { url: address });
}

function updateAccount(state) {
  if (!state || typeof state.connected !== "boolean") return;
  const previous = account;
  const changed = !!state.revision && state.revision !== previous.revision;
  const readingAnchor = changed && tab === "reading" && active ? currentAnchor() : null;
  if (changed) {
    if (readingAnchor && previous.revision && mode !== "original") {
      const profile = translationProfile();
      const fallback = retainedTranslations?.article === active && retainedTranslations.language === profile.language
        ? retainedTranslations.values : {};
      retainedTranslations = { article: active, language: profile.language,
        values: { ...fallback, ...readTranslations(active, profile) } };
    }
    models = [];
    catalogLoad = null;
    translationRun = null;
    pendingTranslations.clear();
    translationJobs.clear();
    preparedArticle = null;
    stopFeedTranslation();
  }
  account = state;
  setConnection(state.connected);
  if (changed && connected) refreshModels().catch(() => {});
  if (changed) {
    tell("translation-profile", translationProfile());
    if (readingAnchor && !deferWhileSelecting()) draw(readingAnchor);
    if (layer?.name === "usage") openUsage();
  }
  if (["tools", "translation-settings"].includes(layer?.name)) renderLayer();
}

function connectionPayload() {
  return account.revision ? { connectionId: account.connectionId, revision: account.revision } : {};
}

function activePreferences() {
  return account.connectionId ? preferences.connections?.[account.connectionId] || (account.isPlan
    && !preferences.legacyConnection ? preferences : {}) : preferences;
}

function refreshModels() {
  const revision = account.revision;
  if (catalogLoad?.revision === revision && catalogLoad) return catalogLoad.promise;
  const promise = rpc("models", connectionPayload()).then(available => {
    if (account.revision !== revision) throw { code: "canceled" };
    models = Array.isArray(available) ? available : [];
    if (account.isPlan && account.connectionId && !preferences.legacyConnection) {
      preferences.legacyConnection = account.connectionId;
      preferences.connections = { ...preferences.connections,
        [account.connectionId]: { model: preferences.model, efforts: preferences.efforts, effort: preferences.effort } };
      writeLocal("preferences", preferences);
    }
    tell("translation-profile", translationProfile());
    if (layer?.name === "translation-settings") renderLayer();
    return models;
  }).finally(() => { if (catalogLoad?.promise === promise) catalogLoad = null; });
  catalogLoad = { revision, promise };
  return promise;
}

function openReadingLink(url) {
  if (host && /^https?:\/\/(?:www\.)?lesswrong\.com(?=\/|$)/i.test(url)) {
    markPosition();
    tell("browse", { url, reading: true, format: mode });
  } else if (isLessWrongPost(url)) openArticle(url, { remember: true, readingMode: mode });
  else browseAddress(url);
}

function exitToSource() {
  const url = sourceAddress || active?.url || lookupAddress;
  if (!url || isPdfAddress(url) || url === example.url) { goBack(); return; }
  const anchor = tab === "reading" ? currentAnchor() : {};
  leaveForWebsite();
  tell("resume-browser", { url, anchor });
}

function leaveForWebsite() {
  markPosition();
  hideBookmarkCard();
  clearTimeout(positionTimer);
  navEpoch++;
  translationRun = null;
  commentRequest = null;
  returnToWeb = false;
  historyStack = [];
  active = null;
  retainedTranslations = null;
  layer = null;
  openFootnote = null;
  referenceHistory = [];
  readingIssue = null;
  floating.replaceChildren();
  paragraphObserver?.disconnect();
  visibleParagraphs.clear();
  tab = "home";
}

function isLessWrongPost(address) {
  return /^https?:\/\/(?:www\.)?lesswrong\.com\/(?:posts\/[^/?#]+|s\/[^/]+\/p\/[^/?#]+)(?:[/?#]|$)/i.test(address);
}

function isLessWrongHome(address) {
  try {
    const url = new URL(address);
    return ["http:", "https:"].includes(url.protocol)
      && ["www.lesswrong.com", "lesswrong.com"].includes(url.hostname) && url.pathname === "/";
  } catch { return false; }
}

function isPdfAddress(address) {
  return /^reader-pdf:[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(address);
}

function readCached(url) {
  if (url === example.url) return example;
  if (articles.has(url)) return articles.get(url);
  const cached = readLocal("article:" + url, null);
  if (cached) articles.set(url, cached);
  return cached;
}

function saveArticle(article) {
  if (article.url === example.url) return;
  articles.set(article.url, article);
  if (isPdfAddress(article.url)) {
    const recentPdfs = [...articles.keys()].filter(url => isPdfAddress(url) && url !== article.url);
    for (const url of recentPdfs.slice(0, -2)) articles.delete(url);
    return;
  }
  const recent = readLocal("cachedArticles", []).filter(url => url !== article.url);
  recent.unshift(article.url);
  try {
    for (const url of recent.slice(4)) localStorage.removeItem("article:" + url);
    writeLocal("cachedArticles", recent.slice(0, 4));
    writeLocal("article:" + article.url, article);
  } catch { /* Persistence is best effort on low-storage devices. */ }
}

function translationProfile() {
  const settings = activePreferences();
  const model = settings.model || "";
  const knownModel = model || models.find(item => item.recommended)?.id;
  const details = models.find(item => item.id === knownModel);
  const legacy = knownModel === "gpt-5.6-luna" ? settings.effort : "";
  const saved = settings.efforts?.[knownModel] ?? settings.efforts?.[model] ?? legacy;
  const effort = saved === "default" || details?.reasoningEfforts?.includes(saved)
    || (!account.revision && Object.hasOwn(reasoningEfforts, saved)) ? saved : "";
  const followSystem = preferences.language === "system";
  return { language: followSystem ? systemLanguage : preferences.language, followSystem, model,
    actualModel: knownModel || "", effort, ...connectionPayload() };
}

function profileKey(profile = translationProfile()) {
  return JSON.stringify([profile.connectionId, profile.revision, profile.language, profile.actualModel || profile.model, profile.effort]);
}

function storedTranslationKey(url, profile) {
  if (profile.connectionId) return "translation:v2:" + JSON.stringify([
    profile.connectionId, profile.language, profile.actualModel || profile.model, profile.effort, url]);
  const legacyProfile = profile.language === "zh-CN" && !profile.model;
  return "translation:" + (legacyProfile ? "" : profile.language + ":" + profile.model + ":") + url;
}

function readTranslations(article = active, profile = translationProfile()) {
  if (!article) return {};
  const key = storedTranslationKey(article.url, profile);
  if (!translationCache.has(key)) {
    translationCache.set(key, readLocal(key, {}));
  }
  return translationCache.get(key);
}

function getTranslation(block, article = active, comment = false, profile = translationProfile()) {
  return readTranslations(article, profile)[(comment ? "comment:" : "block:") + block.id]
    ?? (profile.language === "zh-CN" ? block.zh : "") ?? "";
}

// Keep completed text visible in this document while switching connections.
// Provider requests and persistent caches always use the active profile.
function displayedValue(key, profile = translationProfile()) {
  const saved = readTranslations(active, profile)[key];
  if (saved != null) return saved;
  return retainedTranslations?.article === active && retainedTranslations?.language === profile.language
    ? retainedTranslations.values[key] : undefined;
}

function displayedTranslation(block, comment = false) {
  const profile = translationProfile();
  return displayedValue((comment ? "comment:" : "block:") + block.id, profile)
    ?? (profile.language === "zh-CN" ? block.zh : "") ?? "";
}

function displayedTitle() {
  return displayedValue("title") || translationTitle();
}

function saveTranslations(doc, values, profile) {
  Object.assign(readTranslations(doc, profile), values);
  writeLocal(storedTranslationKey(doc.url, profile), readTranslations(doc, profile));
}

function jobKey(article, block, comment = false, profile = translationProfile()) {
  return storedTranslationKey(article.url, profile) + "|" + (comment ? "comment:" : "") + block.id;
}

function translationTitle(article = active, profile = translationProfile()) {
  return readTranslations(article, profile).title || (profile.language === "zh-CN" ? article?.titleZh : "") || "";
}

function announce(message) {
  if (!message) return;
  toast.textContent = message;
  toast.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { toast.hidden = true; }, 3100);
}

function applyPreferences() {
  const dark = preferences.theme === "dark" || (preferences.theme === "system" && (androidSystemDark ?? !!systemTheme?.matches));
  root.dataset.theme = dark ? "dark" : "light";
  root.dataset.size = preferences.size;
  root.dataset.leading = preferences.leading;
  tell("appearance", { dark, preference: preferences.theme });
}

systemTheme?.addEventListener?.("change", () => {
  if (preferences.theme === "system") applyPreferences();
});

// A live collection stays valid when a streaming translation replaces a row.
const readingRows = scroller.getElementsByClassName?.("reader-anchor");
function currentAnchor() {
  if (selectedSection?.article === active && selectedSection.id === "comments" &&
      Math.abs(scroller.scrollTop - selectedSection.scroll) < 1) {
    return { id: "comments", y: 0, ratio: scroller.scrollTop / Math.max(1, scroller.scrollHeight - scroller.clientHeight) };
  }
  if (scroller.scrollTop < 1) return { id: "", y: 0, ratio: 0 };
  const rows = readingRows || scroller.querySelectorAll("[data-anchor]");
  if (!rows.length) return { id: "", y: 0, ratio: 0 };
  const top = scroller.getBoundingClientRect().top;
  // Paragraph pairs and comment rows are stacked in document order, including in two-column mode.
  let low = 0, high = rows.length - 1;
  while (low < high) {
    const mid = (low + high) >>> 1;
    if (rows[mid].getBoundingClientRect().bottom <= top + 3) low = mid + 1;
    else high = mid;
  }
  const visible = rows[low];
  const bounds = visible.getBoundingClientRect();
  return {
    id: visible.dataset.anchor,
    y: bounds.top - top,
    height: bounds.height,
    ratio: scroller.scrollTop / Math.max(1, scroller.scrollHeight - scroller.clientHeight)
  };
}

function jump(anchor, flash = false) {
  const row = anchor.id && document.getElementById("ra-" + anchor.id);
  if (row) {
    const bounds = row.getBoundingClientRect();
    const offset = (anchor.y || 0) < 0 && anchor.height > 0 && bounds.height > 0
      ? anchor.y * bounds.height / anchor.height : anchor.y || 0;
    scroller.scrollTop += bounds.top - scroller.getBoundingClientRect().top - offset;
    if (anchor.id === "comments" && !offset) {
      selectedSection = { article: active, id: "comments", scroll: scroller.scrollTop };
    }
    if (flash) {
      row.classList.add("flash");
      setTimeout(() => row.classList.remove("flash"), 1200);
    }
  } else {
    scroller.scrollTop = (anchor.ratio || 0) * (scroller.scrollHeight - scroller.clientHeight);
  }
  keepAnchor = currentAnchor();
  positionTranslationHint(keepAnchor);
  updateReadingProgress();
}

function positionTranslationHint(anchor) {
  const next = active && mode !== "original"
    ? document.getElementById("ra-" + (anchor?.id || active.blocks[0]?.id || "")) : null;
  if (next === readingHintRow) return;
  if (readingHintRow) delete readingHintRow.dataset.readingNow;
  readingHintRow = next;
  if (next) next.dataset.readingNow = "";
}

function markPosition(imagePage) {
  if (!active || tab !== "reading") return;
  const lastImagePage = Number.isInteger(imagePage) ? imagePage : positions[active.url]?.imagePage;
  keepAnchor = currentAnchor();
  positions[active.url] = { ...keepAnchor, mode, title: active.title, url: active.url,
    ...(active.imageOnly && lastImagePage ? { imagePage: lastImagePage } : {}),
    section: sectionLabel(headingAt(keepAnchor)),
    language: translationProfile().language, updatedAt: Date.now() };
  writeLocal("positions", positions);
  writeLocal("lastPosition", positions[active.url]);
  updateReadingProgress();
  if (layer?.name === "directory") updateToc();
}

function queueResize() {
  if (resizeFrame !== undefined) return;
  const saved = keepAnchor;
  resizeFrame = requestAnimationFrame(() => {
    resizeFrame = undefined;
    if (tab === "reading") {
      if (!deferWhileSelecting()) draw(saved);
      markPosition();
    } else if (tab === "home") {
      renderRail();
      publishEShell();
    }
  });
}

window.addEventListener("resize", queueResize);
window.addEventListener("pagehide", markPosition);
document.addEventListener("visibilitychange", () => { if (document.hidden) markPosition(); });
scroller.addEventListener("scroll", () => {
  if (tab === "reading" && !layer) {
    if (resizeFrame === undefined) keepAnchor = currentAnchor();
    positionTranslationHint(keepAnchor);
    updateReadingProgress();
    clearTimeout(positionTimer);
    positionTimer = setTimeout(markPosition, 110);
  }
}, { passive: true });

function sideBySide() {
  return innerWidth >= 930 && innerWidth > innerHeight;
}

function headingAt(anchor = keepAnchor) {
  if (!active) return null;
  if (selectedSection?.article === active && Math.abs(scroller.scrollTop - selectedSection.scroll) < 1) {
    return selectedSection.heading;
  }
  selectedSection = null;
  if (anchor?.id === "comments" || anchor?.id?.startsWith("comment-")) return null;
  const index = anchor?.id ? active.blocks.findIndex(block => block.id === anchor.id) : -1;
  for (let cursor = index; cursor >= 0; cursor--) {
    if (active.blocks[cursor].kind === "heading") return active.blocks[cursor];
  }
  return null;
}

function sectionLabel(heading) {
  return heading ? (mode === "original" ? heading.text : displayedTranslation(heading) || heading.text) : "";
}

function readingProgress() {
  const anchor = keepAnchor;
  const comments = anchor?.id === "comments" || anchor?.id?.startsWith("comment-");
  if (comments) return { percent: 100, label: ui("comments"), current: "comments", showPercent: false };
  const start = scroller.getBoundingClientRect().top;
  const bodyBoundary = document.getElementById("reader-body-end") || document.getElementById("ra-comments");
  const bodyEnd = bodyBoundary ? bodyBoundary.getBoundingClientRect().top - start + scroller.scrollTop : Infinity;
  const lastScroll = Math.max(0, scroller.scrollHeight - scroller.clientHeight);
  const end = Math.min(bodyEnd, lastScroll);
  const percent = end > 0 ? Math.max(0, Math.min(100, Math.floor(100 * scroller.scrollTop / end))) : 0;
  const showPercent = scroller.scrollTop >= 1;
  const label = hasDiscussion() ? ui("toc") : ui("contents");
  return { percent, label, showPercent, current: headingAt()?.id || "" };
}

function hasDiscussion() {
  return !isPdfAddress(active.url) &&
    Boolean(active.comments?.length || active.commentsTotal || active.commentsPending || active.commentsError);
}

function updateReadingProgress() {
  const control = topbar.querySelector(".reading-progress-button");
  if (!control || !active) return;
  const { percent, label, showPercent, current } = readingProgress();
  const signature = [percent, label, showPercent].join("/");
  if (control.dataset.progressState === signature) return;
  control.dataset.progressState = signature;
  control.dataset.discussion = String(current === "comments");
  control.setAttribute("aria-label", `${label} · ${percent}%`);
  const full = control.querySelector(".reading-progress-label");
  full.textContent = label;
  const compact = control.querySelector(".reading-progress-short");
  compact.textContent = current === "comments" ? ui("comments") : ui("contents");
  const value = control.querySelector(".reading-progress-percent");
  value.hidden = !showPercent;
  value.textContent = `${percent}%`;
  control.querySelector(".reading-progress-track").value = percent;
}

function readingProgressMarkup() {
  if (tab !== "reading" || !active || active.imageOnly) return "";
  const label = hasDiscussion() ? ui("toc") : ui("contents");
  const accessibleName = label;
  return `<button type="button" id="toc-button" class="reading-progress-button" data-action="directory"
      aria-label="${accessibleName} · 0%" aria-expanded="${layer?.name === "directory"}" aria-controls="toc-panel">
      <span class="reading-progress-label">${label}</span><span class="reading-progress-short">${ui("contents")}</span>
      <span class="reading-progress-percent" hidden></span>${readerIcon("down")}
      <progress class="reading-progress-track" max="100" value="0" aria-hidden="true"></progress>
    </button>`;
}

function translationToolbarMarkup() {
  const primaryLabel = connected ? ui("translate") : ui("connect");
  return `<div class="translation-control${connected ? " is-connected" : ""}" role="group" aria-label="${ui("translate")}">
    ${button("translate-primary", ui("translate"), { name: primaryLabel, style: "translation-primary" })}
    <button type="button" class="translation-dropdown" data-action="translation-menu" aria-label="${ui("options")}"
      aria-expanded="${layer?.name === "translation-menu" || layer?.name === "translation-languages"}"
      aria-controls="reader-translation-menu">${readerIcon("down")}</button></div>`;
}

function syncTranslationControl() {
  const control = topbar.querySelector(".translation-control");
  if (!control) return;
  control.classList.toggle("is-connected", connected);
  control.querySelector(".translation-primary")?.setAttribute("aria-label", connected ? ui("translate") : ui("connect"));
  control.querySelector(".translation-dropdown")?.setAttribute("aria-expanded",
    String(layer?.name === "translation-menu" || layer?.name === "translation-languages"));
}

function renderBar() {
  const bottom = document.getElementById("reading-bottom");
  if (bottom) bottom.hidden = true;
  topbar.className = tab === "home" ? "appbar home-bar" : "appbar reader-bar";
  if (tab === "home") {
    const tools = icon("tools", "☰", "左侧工具", {
      expanded: innerWidth > 760 ? !homeToolsCollapsed : layer?.name === "tools"
    });
    topbar.innerHTML = `${tools}<span class="brand">LessWrong 阅读器</span>
      <form class="address" id="address"><input type="text" inputmode="url" aria-label="${ui("address")}" autocomplete="url"
         placeholder="lesswrong.com" value="${html(titleInput)}"><button type="submit">打开</button></form>`;
    return;
  }
  const local = active?.url === example.url || isPdfAddress(active?.url || lookupAddress);
  const address = sourceAddress || active?.url || lookupAddress || "";
  const normalized = normalizedAddress(address);
  const target = /^https?:\/\//.test(normalized || "") ? new URL(normalized) : null;
  const location = local ? `<div class="bar-title"><b>${html(active?.title || "本地文档")}</b></div>`
    : `<form class="reader-location" id="reader-address">
      <div class="address-field">
        <span class="address-display" aria-hidden="true"><b>${html(target?.host || address)}</b>
          <span class="address-path">${html(target ? target.pathname + target.search + target.hash : "")}</span></span>
        <input aria-label="${ui("address")}" type="url" inputmode="url" autocomplete="off" enterkeyhint="go"
          spellcheck="false" value="${html(address)}">
      </div>
      <button type="button" class="address-cancel" data-action="cancel-address-edit" aria-label="${ui("back")}">${readerIcon("close")}</button>
    </form>`;
  const exit = button(local ? "back" : "exit-reading", local ? ui("back") : ui("exit"),
    { style: "button reading-exit" });
  if (!local && bottom) {
    bottom.hidden = false;
    bottom.innerHTML = exit;
  }
  topbar.innerHTML = `<div class="reader-toolbar compact-toolbar${local ? "" : " has-bottom-exit"}">
    <button type="button" class="icon drawer-grip" data-action="tools" aria-label="${ui("tools")}"
      aria-expanded="${nativeNavigationOpen || layer?.name === "tools"}"><span>${readerIcon("panel")}</span></button>
    <div class="toolbar-location">${readingProgressMarkup()}${location}</div>
    ${tab === "reading" && active && !active.imageOnly ? translationToolbarMarkup() : ""}
    ${exit}</div>
    ${continued ? `<div class="reader-resume-notice" role="status">
    已定位到上次阅读位置${continued.section ? " · " + html(continued.section) : ""}</div>` : ""}`;
}

function displayTitle() {
  return mode === "chinese" ? displayedTitle() || active.title : active.title;
}

function homePage() {
  const last = readLocal("lastPosition", null);
  const resume = last ? `<div class="home-card"><button data-action="resume">
    <b>${html(last.title)}</b><small>${html(modeLabel(last.mode, last.language))} · ${Math.round(last.ratio * 100)}%</small>
    </button><progress value="${last.ratio}" max="1" aria-label="阅读进度"></progress></div>`
    : `<div class="home-card"><button data-action="open" data-value="${example.url}"><b>Why Agents Fail Silently</b><small>阅读示例</small></button></div>`;
  return `<section class="home-content"><h1>继续阅读</h1>${resume}
    <h2>LessWrong 热门</h2><div id="post-feed">${feedMarkup()}</div></section>`;
}

function feedTitleTranslation(entry, saved, key) {
  const draft = translatedFeed && feedRun?.key === key ? feedRun.previews?.get(entry.url) : null;
  const value = saved[entry.url]?.original === entry.title ? saved[entry.url] : draft;
  return value?.original === entry.title ? value.text : "";
}

function feedMarkup() {
  if (!feed.length) {
    if (feedState === "loading") return '<p class="muted" role="status">正在加载文章…</p>';
    if (feedState === "failed") return '<p class="muted">暂时无法加载热门文章。你仍可输入链接阅读。</p>' + button("reload-feed", "重试");
    return '<p class="muted">暂无可显示的帖子。</p>';
  }
  const key = profileKey();
  const translations = translatedFeed ? readLocal("feedTranslations:" + key, {}) : {};
  const entries = feed.map(entry => {
    const translated = feedTitleTranslation(entry, translations, key);
    const pending = translatedFeed && !translated && eTitleStates.get(eTitleKey(key, entry.url)) === "translating";
    const failed = translatedFeed && !translated && eTitleStates.get(eTitleKey(key, entry.url)) === "failed";
    const state = pending ? "loading" : failed ? "failed" : translated ? "translated" : "original";
    return `<article class="feed-entry" data-feed-state="${state}">
      <button class="feed-post-open" data-action="open" data-value="${html(entry.url)}">
      <span>${pending ? '<span class="feed-title-skeleton" aria-hidden="true"></span>' : `<b>${html(translated || entry.title)}</b>`}
      ${translated || pending ? `<small class="post-detail" lang="en">${html(entry.title)}</small>` : ""}
      ${pending ? '<small class="post-detail feed-working" role="status">正在翻译标题</small>' : ""}
      ${failed ? '<small class="feed-failure-label"><span aria-hidden="true">!</span> 翻译失败</small>' : ""}
      ${entry.detail ? `<small class="post-detail">${html(entry.detail)}</small>` : ""}</span>
      <span class="open-label" aria-hidden="true">›</span></button>
      ${failed ? button("retry-feed-title", "重试", { style: "button feed-retry", value: entry.url, name: "重试翻译标题" }) : ""}
    </article>`;
  }).join("");
  const status = feedRun?.key === profileKey() ? '<p class="muted" role="status">正在翻译帖子标题…</p>' : "";
  return status + `<div class="post-list">${entries}</div>`;
}

function updateFeedView() {
  if (tab !== "home") return;
  const target = document.querySelector("#post-feed");
  if (target) target.innerHTML = feedMarkup();
  renderRail();
  publishEShell();
}

function tocMarkup() {
  const headings = active.blocks.filter(v => v.kind === "heading");
  const { current } = readingProgress();
  const row = (id, text, child = false) => `<button type="button" class="rail-button directory-item${child ? " toc-indent" : ""}"
    data-action="toc-section" data-value="${html(id)}"${current === id ? ' aria-current="location"' : ""}>
    <span class="directory-label">${html(text)}</span></button>`;
  const sections = headings.map(heading => {
    const child = heading.level >= 3;
    return row(heading.id, sectionLabel(heading), child);
  }).join("");
  const count = Math.max(active.commentsTotal || 0, active.comments?.length || 0);
  return `<div class="directory-sections">${row("", ui("start"))}${sections}</div>${hasDiscussion()
    ? `<div class="directory-comments">${row("comments", count ? ui("comments") + (systemLanguage.startsWith("zh") ? `（${count}）` : ` (${count})`) : ui("comments"))}</div>` : ""}`;
}

function updateToc() {
  if (!keepAnchor || !active) return;
  const { current } = readingProgress();
  for (const row of floating.querySelectorAll("button[data-action=toc-section]")) {
    if (row.dataset.value === current) row.setAttribute("aria-current", "location");
    else row.removeAttribute("aria-current");
  }
}

function renderRail() {
  rail.hidden = !!host || tab !== "home" || innerWidth <= 760 || homeToolsCollapsed;
  rail.setAttribute("aria-label", "阅读工具");
  rail.innerHTML = rail.hidden ? "" : toolsMarkup();
}

function toolsMarkup() {
  const link = (action, label, options = {}) => button(action, label, { style: "rail-button", ...options });
  const tokenCount = Number.isFinite(account.monthTokens) ? new Intl.NumberFormat("zh-CN").format(account.monthTokens) : "—";
  const identity = connected ? `<div class="tool-account">${link("authorize", account.name || "翻译服务")}${link("usage", "本机 Reader 本月 · " + tokenCount + " Token")}</div>`
    : link("authorize", "连接翻译服务");
  return `<div class="tool-groups">
    ${identity}<div>
    ${link("settings", "阅读设置")}${link("translation-settings", "翻译模型")}</div>
    <div>${link("history", "阅读记录")}${link("bookmarks", "收藏")}${link("pdf-library", "PDF 文库")}</div>
    </div>`;
}

function modeLabel(type, language = translationProfile().language) {
  return { original: ui("original"), chinese: languages[language] || ui("translated"), compare: ui("compare") }[type] || ui("original");
}

function translatedReferences(block, prefix = "block:" + block.id) {
  if (!block.html || !block.html.includes("<a")) return ["", ""];
  const markup = document.createElement("template");
  markup.innerHTML = block.html;
  const notes = [], links = [];
  for (const [index,link] of Array.from(markup.content.querySelectorAll("a[href]")).entries()) {
    const address = link.getAttribute("href");
    if (!address.startsWith("#") && !/^https?:\/\//i.test(address)) continue;
    const label = html(displayedValue(prefix + ":link:" + index) || link.textContent.trim() || address);
    const element = `<a href="${html(address)}">${label}</a>`;
    if (/^#(?:fn|footnote)/i.test(address)) notes.push("<sup>" + element + "</sup>");
    else links.push(element);
  }
  return [notes.join(" "), links.length ? `<small class="translated-links">${links.join(" · ")}</small>` : ""];
}

function blockContent(block, chinese) {
  const translated = chinese ? displayedTranslation(block) : "";
  const state = translationJobs.get(jobKey(active, block));
  if (block.kind === "heading") {
    const level = block.level >= 3 ? 3 : 2;
    return `<h${level}>${html(translated || block.text)}</h${level}>`;
  }
  if (block.kind === "pdf-image") return button("open-pdf-image", "查看本页图像", { value: block.page });
  if (block.kind === "formula") {
    return `<div class="formula">${block.html || html(block.text)}${block.caption ? `<figcaption>${html(block.caption)}</figcaption>` : ""}</div>`;
  }
  if (block.kind === "figure") {
    const figure = block.html || (block.src
      ? `<figure><img src="${html(block.src)}" alt="${html(block.text)}"><figcaption>${html(block.caption)}</figcaption></figure>`
      : `<figure><div class="placeholder-figure"></div><figcaption>${html(block.caption)}</figcaption></figure>`);
    if (!translated) return figure;
    const template = document.createElement("template");
    template.innerHTML = figure;
    const caption = template.content.querySelector("figcaption");
    if (caption) caption.textContent = translated;
    else return figure + `<p class="figure-caption">${html(translated)}</p>`;
    const image = template.content.querySelector("img");
    if (image && image.alt === block.text) image.alt = translated;
    return template.innerHTML;
  }
  if (block.kind === "code" || block.kind === "table") {
    if (block.kind === "table" && chinese && block.html) return translatedTable(block);
    return block.html || `<pre>${html(block.text)}</pre>`;
  }
  if (translated) {
    const [notes, links] = translatedReferences(block);
    const tag = block.kind === "quote" ? "blockquote" : "p";
    return `<${tag}>${html(translated)} ${notes}</${tag}>${links}`;
  }
  const original = block.html || `<p>${html(block.text)}</p>`;
  if (!chinese || !translatable(block)) return original;
  if (state === "failed") return original + button("translate-one", "翻译中断 · 重试本段", { value: block.id, style: "button caution" });
  if (state !== "working") return original;
  const hint = `<small class="translation-hint" data-current-translation>${ui("translating")}</small>`;
  const preview = paragraphPreviewMarkup("block:" + block.id);
  if (["paragraph", "quote"].includes(block.kind) && !/<(?:img|math)\b/i.test(original)) {
    return `<div class="translation-pending">${preview}<div class="pending-source">${original}${hint}</div></div>`;
  }
  return original + hint + preview;
}

function blockMarkup(block) {
  const shared = block.skipTranslation || ["formula", "figure", "code", "table"].includes(block.kind);
  const cells = mode === "compare" && !shared ? [false, true] : [mode !== "original"];
  const saved = bookmarks.some(bookmark => bookmark.url === active.url && bookmark.id === block.id);
  return `<section class="pair reader-anchor${shared ? " shared-block" : ""}${saved ? " bookmark-mark" : ""}" data-kind="${html(block.kind)}"
    data-anchor="${html(block.id)}" id="ra-${html(block.id)}">
    ${cells.map(chinese => {
      const translated = chinese && displayedTranslation(block);
      return `<div class="pair-cell prose${translated ? " translated-prose" : ""}" data-footnote-side="${chinese ? "translation" : "source"}"
      lang="${translated ? translationProfile().language : isPdfAddress(active.url) ? "und" : "en"}">${blockContent(block, chinese)}</div>`;
    }).join("")}
    </section>`;
}

function footnoteLinkId(link) {
  const href = link.getAttribute("href");
  if (!href) return "";
  let fragment = href;
  if (!href.startsWith("#")) {
    try {
      const target = new URL(href, active.url);
      const article = new URL(active.url);
      if (target.origin !== article.origin || target.pathname !== article.pathname) return "";
      fragment = target.hash;
    } catch { return ""; }
  }
  try { return decodeURIComponent(fragment.slice(1)); }
  catch { return ""; }
}

function footnoteMarker(state) {
  const row = document.getElementById("ra-" + state.block);
  if (!row || !state.side) return null;
  const cell = row.querySelector(`[data-footnote-side="${state.side}"]`);
  if (!cell) return null;
  return [...cell.querySelectorAll("a[href]")].filter(link => footnoteLinkId(link) === state.id)[state.index] || null;
}

function footnoteAnchor() {
  const viewport = scroller.getBoundingClientRect();
  const complete = [...scroller.querySelectorAll(".pair[data-anchor]")].find(row => {
    const bounds = row.getBoundingClientRect();
    return bounds.top >= viewport.top - 1 && bounds.bottom <= viewport.bottom + 1;
  });
  if (!complete) return currentAnchor();
  const bounds = complete.getBoundingClientRect();
  return { id: complete.dataset.anchor, y: bounds.top - viewport.top, height: bounds.height,
    ratio: scroller.scrollTop / Math.max(1, scroller.scrollHeight - scroller.clientHeight) };
}

function syncFootnote() {
  const state = openFootnote;
  if (!state || state.article !== active) return;
  const row = document.getElementById("ra-" + state.block);
  const note = active.footnotes.find(item => item.id === state.id);
  if (!row || !note) return;
  if (!document.getElementById("reader-footnote")) {
    row.insertAdjacentHTML("afterend", `<section class="footnote" id="reader-footnote" aria-labelledby="reader-footnote-title">
      <header class="footnote-head"><b id="reader-footnote-title">脚注</b>
      ${button("close-footnote", "✕ 收起 · 返回原段", { name: "关闭脚注 · 返回原段", style: "button quiet footnote-dismiss" })}</header>
      <div class="footnote-copy"></div></section>`);
  }
  const copy = document.querySelector("#reader-footnote .footnote-copy");
  const translated = mode !== "original" && displayedValue("note:" + note.id);
  if (copy) copy.innerHTML = translated ? `<p>${html(translated)}</p>` + translatedReferences(note, "note:" + note.id).join(" ") : note.html || `<p>${html(note.text)}</p>`;
  const marker = footnoteMarker(state);
  if (!marker) return;
  marker.classList.add("footnote-marker-active");
  marker.setAttribute("aria-expanded", "true");
  marker.setAttribute("aria-controls", "reader-footnote");
}

function clearFootnote(state) {
  document.getElementById("reader-footnote")?.remove();
  const marker = footnoteMarker(state);
  marker?.classList.remove("footnote-marker-active");
  marker?.setAttribute("aria-expanded", "false");
  marker?.removeAttribute("aria-controls");
  openFootnote = null;
  return marker;
}

function openFootnoteBelow(id, block, marker) {
  const cell = marker?.closest("[data-footnote-side]");
  const side = cell?.dataset.footnoteSide;
  const matches = cell ? [...cell.querySelectorAll("a[href]")].filter(link => footnoteLinkId(link) === id) : [];
  const index = matches.indexOf(marker);
  if (openFootnote?.id === id && openFootnote.block === block
    && openFootnote.side === side && openFootnote.index === index) {
    closeFootnote();
    return;
  }
  const anchor = footnoteAnchor();
  const markerY = marker ? marker.getBoundingClientRect().top - scroller.getBoundingClientRect().top : null;
  const replacing = !!openFootnote;
  if (replacing) clearFootnote(openFootnote);
  openFootnote = { article: active, id, block, side, index, anchor, markerY, width: scroller.clientWidth, mode };
  syncFootnote();
  if (replacing) {
    jump(anchor);
    restoreFootnoteLine(openFootnote, footnoteMarker(openFootnote));
  }
}

function restoreFootnoteLine(state, marker) {
  if (!marker || state.markerY == null || state.mode !== mode || state.width !== scroller.clientWidth) return;
  const viewport = scroller.getBoundingClientRect();
  scroller.scrollTop += marker.getBoundingClientRect().top - viewport.top - state.markerY;
}

function commentTree(article) {
  if (commentTrees.has(article)) return commentTrees.get(article);
  const nodes = new Map();
  const roots = [];
  const ancestors = [];
  for (const comment of article.comments) {
    const depth = Math.min(64, Math.max(0, Number(comment.depth) || 0));
    const parent = nodes.get(comment.parentId || comment.parent) || ancestors[depth - 1];
    const node = { comment, parent, replies: [] };
    (parent?.replies || roots).push(node);
    nodes.set(comment.id, node);
    ancestors[depth] = node;
    ancestors.length = depth + 1;
  }
  const referenced = new Set();
  const template = document.createElement?.("template");
  if (template) {
    for (const block of article.blocks) {
      if (!block.html?.includes("<a")) continue;
      template.innerHTML = block.html;
      for (const link of template.content.querySelectorAll("a[href]")) {
        const href = link.getAttribute("href");
        const hash = href.startsWith("#") ? href
          : href.startsWith(article.url + "#") ? href.slice(article.url.length) : "";
        const node = hash && findComment(hash.slice(1), nodes);
        if (node) referenced.add(node.comment.id);
      }
    }
  }
  const tree = { nodes, roots, referenced };
  commentTrees.set(article, tree);
  return tree;
}

function findComment(id, nodes = commentTree(active).nodes) {
  return nodes.get(id) || nodes.get(id.replace(/^comment-/, ""));
}

function commentMarkup(comment) {
  const translated = mode !== "original" && displayedTranslation(comment, true);
  const state = translationJobs.get(jobKey(active, comment, true));
  const tree = commentTree(active);
  const replies = tree.nodes.get(comment.id)?.replies || [];
  const open = expandedComments.has(comment.id);
  const hidden = comment.collapsed === true && !open;
  const toggle = systemLanguage === "zh-CN"
    ? (comment.collapsed === true ? (open ? "收起评论" : "展开评论") : (open ? "收起" : "展开") + " " + replies.length + " 条回复")
    : ui(open ? "collapse" : "expand") + (comment.collapsed === true ? "" : " (" + replies.length + ")");
  const referenced = comment.referenced || tree.referenced.has(comment.id);
  const byAuthor = active.author && comment.author && active.author.trim() === comment.author.trim();
  const type = referenced ? "reference" : byAuthor ? "author" : "reader";
  const typeLabel = ui(type);
  const parent = tree.nodes.get(comment.id)?.parent?.comment;
  const parentExcerpt = parent && comment.depth > 3
    ? `<a class="comment-parent" href="#comment-${html(parent.id)}">${html(parent.author || "上一条回复")} · ${html((parent.text || "").slice(0, 72))}</a>`
    : "";
  const timestamp = comment.postedAt ? `<time datetime="${html(comment.postedAt)}">${html(comment.postedAt.slice(0, 10))}</time>` : "";
  return `<article class="comment reader-anchor" data-depth="${Math.min(comment.depth || 0, 3)}" id="ra-comment-${html(comment.id)}" data-anchor="comment-${html(comment.id)}">
    <div class="comment-head"><b>${html(comment.author || "匿名读者")} ${comment.score === undefined ? "" : `<span class="score">▲ ${html(comment.score)}</span>`}</b>${timestamp}
    <span class="comment-type" data-comment-type="${type}">${typeLabel}</span>
    ${state === "failed" ? button("translate-comment", "重试本条", { value: comment.id, style: "button quiet" }) : ""}</div>
    ${hidden ? "" : parentExcerpt + `<div class="prose${translated ? " translated-prose" : ""}" lang="${translated ? translationProfile().language : "en"}">${translated ? html(translated) + translatedCommentMedia(comment) + translatedReferences(comment,"comment:" + comment.id).join(" ") : comment.html || html(comment.text)}</div>`}
    ${!hidden && state === "working" && mode !== "original" ? paragraphPreviewMarkup("comment:" + comment.id) : ""}
    ${replies.length || comment.collapsed === true ? button("toggle-comment", toggle,
      { value: comment.id, expanded: open, style: "button quiet comment-replies" }) : ""}</article>`;
}

function translatedCommentMedia(comment) {
  if (!comment.html || !/<(?:img|math)[\s>]/i.test(comment.html)) return "";
  const template = document.createElement("template");
  template.innerHTML = comment.html;
  return [...template.content.querySelectorAll("img, math")].map(node => node.outerHTML).join("");
}

function renderComments() {
  const progress = active.commentsError ? button("retry-comments",ui("retry"))
    : active.commentsPending ? `<p class="muted" role="status">${ui("working")}</p>`
    : active.comments.length ? "" : `<p class="muted">${ui("empty")}</p>`;
  const markup = [];
  function append(nodes) {
    for (const { comment, replies } of nodes) {
      markup.push(commentMarkup(comment));
      if (expandedComments.has(comment.id)) append(replies);
    }
  }
  append(commentTree(active).roots);
  const count = active.commentsTotal > active.comments.length ? active.comments.length + " / " + active.commentsTotal : active.comments.length;
  return `<section class="comment-list"><h2 class="reader-anchor" data-anchor="comments" id="ra-comments">${ui("comments")} · ${count}</h2>
    <p class="comments-status">${ui("end")}</p>${markup.join("")}${progress}</section>`;
}

function articleSeries() {
  const series = active.series;
  if (!series?.previous?.url && !series?.next?.url) return "";
  const label = direction => (mode === "original" ? "" : displayedValue("series:" + direction)) || series[direction].title;
  return `<nav class="article-series" aria-label="系列文章">
    ${series.previous?.url ? button("open-series", "上一篇 · " + label("previous"), { value: series.previous.url }) : ""}
    ${series.next?.url ? button("open-series", "下一篇 · " + label("next"), { value: series.next.url }) : ""}</nav>`;
}

function renderArticle() {
  const pair = mode === "compare" && sideBySide();
  const compare = mode === "compare";
  const secondaryTitle = isPdfAddress(active.url) ? ui("translated") : displayedTitle() || ui("working");
  const metadata = [active.author, active.detail].filter(Boolean);
  const byline = metadata.length
    ? `<p class="document-meta">${metadata.map(item => `<span>${html(item)}</span>`).join("")}</p>` : "";
  const titleRow = compare && pair
    ? `<section class="pair title-pair"><div><h1 class="document-title">${html(active.title)}</h1></div>
       <div><h2 class="document-title translation-title">${html(secondaryTitle)}</h2></div></section>`
    : `<h1 class="document-title">${html(displayTitle())}</h1>
      ${compare ? `<p class="translation-title compact-title">${html(secondaryTitle)}</p>` : ""}`;
  return `<article class="reading ${pair ? "two-up" : compare ? "stacked" : ""}"
    data-mode="${mode}" lang="${mode === "chinese" ? translationProfile().language : "en"}">
    ${referenceHistory.length ? button("return-reference", "返回引用前", { style: "button reference-back" }) : ""}
    ${titleRow}${byline}
    ${active.imageOnly ? '<p class="notice" role="note">此 PDF 仅查看原始页面图像。图像没有可提取文字。</p>' : ""}
    ${active.blocks.map(blockMarkup).join("")}
    ${articleSeries()}
    <div id="reader-body-end" aria-hidden="true"></div>
    ${isPdfAddress(active.url) ? "" : renderComments()}
    </article>`;
}

function draw(anchor = null) {
  deferredArticle = null;
  selectionActions.hidden = true;
  renderBar();
  renderRail();
  renderReadingFeedback();
  if (tab === "home") {
    scroller.innerHTML = host ? "" : homePage();
    if (host) topbar.innerHTML = "";
  }
  if (tab === "loading") scroller.innerHTML = '<div class="center-state"><div class="progress" role="progressbar" aria-label="正在提取正文"></div><h1>正在提取正文</h1></div>';
  if (tab === "failed") scroller.innerHTML = `<div class="center-state"><h1>${banner === "network" ? "网络连接失败" : "暂无法解析此页面正文"}</h1>
    <p>${isPdfAddress(lookupAddress) ? "请重新选择原 PDF 文件。" : banner === "network"
      ? "恢复网络连接后可以重试。" : "暂无法解析此页面正文。可以在浏览器中打开原文。"}</p><div class="action-row">
    ${isPdfAddress(lookupAddress) ? button("import-pdf", "重新导入", { style: "button primary" })
    : (banner === "network" ? button("retry-article", "重试", { style: "button primary" }) : "")
      + button("original-page", "在浏览器中打开原文")}</div></div>`;
  if (tab === "reading") {
    scroller.innerHTML = renderArticle();
    syncFootnote();
    if (anchor) jump(anchor);
    else positionTranslationHint(null);
  } else scroller.scrollTop = 0;
  observeParagraphs();
  if (layer) renderLayer();
  else publishEShell();
}

function drawReading() {
  if (active && tab === "reading" && !deferWhileSelecting()) draw(currentAnchor());
}

function observeParagraphs() {
  paragraphObserver?.disconnect();
  visibleParagraphs.clear();
  if (tab !== "reading" || !window.IntersectionObserver) return;
  paragraphObserver ??= new window.IntersectionObserver(entries => {
    for (const { target, isIntersecting } of entries) {
      if (!target.isConnected) continue;
      if (isIntersecting) visibleParagraphs.add(target.dataset.anchor);
      else visibleParagraphs.delete(target.dataset.anchor);
    }
  }, { root: scroller });
  for (const row of scroller.querySelectorAll(".pair[data-anchor], .comment[data-anchor]")) paragraphObserver.observe(row);
}

function updateTranslationView(article, blocks, comment = false) {
  if (!blocks.length || active !== article || tab !== "reading" || deferWhileSelecting()) return;
  const anchor = currentAnchor();
  for (const block of blocks) {
    const id = "ra-" + (comment ? "comment-" : "") + block.id;
    const row = document.getElementById(id);
    if (!row) continue;
    const arrived = !row.querySelector(".translated-prose") && !!getTranslation(block, article, comment);
    paragraphObserver?.unobserve(row);
    row.outerHTML = comment ? commentMarkup(block) : blockMarkup(block);
    const replacement = document.getElementById(id);
    if (replacement) {
      paragraphObserver?.observe(replacement);
      if (arrived) replacement.classList.add("paragraph-arrived");
    }
  }
  syncFootnote();
  jump(anchor);
}

function updateTranslatedTitle(article, title) {
  if (active !== article || tab !== "reading" || deferWhileSelecting()) return;
  const anchor = currentAnchor();
  if (mode === "chinese") {
    const heading = scroller.querySelector(".document-title");
    if (heading) heading.textContent = title;
  }
  if (mode === "compare") {
    const heading = scroller.querySelector(".translation-title");
    if (heading) heading.textContent = title;
  }
  jump(anchor);
}

async function refreshFeed(force = false) {
  const epoch = ++feedEpoch;
  if (!feed.length) feedState = "loading";
  updateFeedView();
  try {
    const loaded = await rpc("feed", { force });
    if (epoch !== feedEpoch) return;
    feed = Array.isArray(loaded) ? loaded : [];
    feedState = "ready";
    writeLocal("cachedFeed", feed);
  } catch {
    if (epoch !== feedEpoch) return;
    feedState = feed.length ? "ready" : "failed";
  }
  updateFeedView();
  if (!translateWhenFeedReady || tab !== "home" || !feed.length) return;
  const direct = authorizeWhenFeedReady;
  translateWhenFeedReady = false;
  authorizeWhenFeedReady = false;
  if (feedRun) feedRun.refreshAfter = true;
  else translateFeed(direct);
}

function openFeedFromBrowser(translate, direct) {
  markPosition();
  navEpoch++;
  historyStack = [];
  returnToWeb = false;
  homeFromBrowser = true;
  active = null;
  tab = "home";
  dismissLayer();
  draw();
  if (translate) translateFeed(direct);
}

async function openArticle(input, { restore = false, remember = false, force = false, locate,
  fromWeb = false, translate = false, readingMode, direct = false, keepNavigation = false } = {}) {
  const address = normalizedAddress(input);
  if (!address) {
    announce("请输入有效的网页链接。");
    return;
  }
  hideBookmarkCard();
  retainedTranslations = null;
  const fromWebsiteTool = websiteToolOpen;
  websiteToolOpen = false;
  sourceAddress = input === example.url || isPdfAddress(input) ? "" : String(input);
  adviceShown = new Set();
  commentRequest = null;
  if (!fromWeb && !keepNavigation && isLessWrongHome(address)) {
    browseAddress(address);
    return;
  }
  const previous = active && tab === "reading" ? { article: active, mode, anchor: currentAnchor(), returnToWeb,
    references: referenceHistory, expanded: expandedComments, continued } : null;
  if (previous) {
    markPosition();
    if (remember) historyStack.push(previous);
  }
  if (!keepNavigation) {
    if (!remember) historyStack = [];
    returnToWeb = fromWeb || fromWebsiteTool || (remember && returnToWeb);
  }
  layer = null;
  floating.replaceChildren();
  banner = "";
  readingIssue = null;
  referenceHistory = [];
  expandedComments = new Set();
  continued = null;
  openFootnote = null;
  const epoch = ++navEpoch;
  lookupAddress = address;
  translateAfterLoad = translate;
  readingModeAfterLoad = readingMode;
  authorizeAfterLoad = direct;
  const hash = address === example.url || isPdfAddress(address) ? "" : new URL(address).hash;
  const canonical = hash ? address.slice(0, -hash.length) : address;
  let article = force ? null : readCached(canonical);
  if (!article) {
    const prepared = !force && preparedArticle?.url === canonical && Date.now() < preparedArticle.expires
      ? preparedArticle : null;
    if (preparedArticle?.url === canonical) preparedArticle = null;
    active = null;
    tab = "loading";
    if (!prepared || prepared.pending) draw();
    try {
      const request = { url: canonical };
      if (connected && (translate || ["chinese", "compare"].includes(readingMode))) {
        request.prepareModel = translationProfile().model;
      }
      article = prepared ? await prepared.request : await rpc(isPdfAddress(canonical) ? "read-pdf" : "article", request);
    }
    catch (error) {
      if (epoch !== navEpoch) return;
      if (host && fromWeb && isLessWrongPost(address)) {
        tell("inline-reading", { url: sourceAddress, format: readingMode || (translate ? "chinese" : "original") });
        return;
      }
      tab = "failed";
      banner = error.code;
      draw();
      return;
    }
    if (epoch !== navEpoch) return;
    saveArticle(article);
  }
  active = article;
  lookupAddress = article.url;
  const saved = restore ? positions[article.url] : null;
  const positionedMode = locate?.mode || saved?.mode;
  const initialMode = readingMode || positionedMode || preferences.readingMode;
  mode = !article.imageOnly && ["original", "chinese", "compare"].includes(initialMode) ? initialMode : "original";
  continued = saved?.id ? saved : null;
  tab = "reading";
  const resumeAnchor = locate?.anchor || saved;
  if (resumeAnchor?.id?.startsWith("comment-")) expandCommentPath(resumeAnchor.id.slice(8));
  draw();
  scroller.scrollTop = 0;
  if (resumeAnchor) jump(resumeAnchor, true);
  else if (locate?.id) jump({ id: locate.id, y: 22 }, true);
  if (hash) followFragment(hash);
  markPosition();
  if (article.imageOnly) {
    const page = Number(saved?.imagePage) || 1;
    await openPdfImage(Math.max(1, Math.min(page, article.pageCount)));
    return;
  }
  if ((readingMode && readingMode !== "original") || translate) {
    translateArticle(readingMode || "chinese", direct);
  } else if (!readingMode && preferences.auto && connected && isLessWrongPost(article.url)) {
    const automaticMode = positionedMode ? mode : "chinese";
    if (automaticMode !== "original") translateArticle(automaticMode);
  }
  if (article.commentsPending || article.commentsPending === undefined && isLessWrongPost(article.url)) {
    article.commentsPending = true;
    loadMoreComments(article);
  }
}

function goBack() {
  if (!layer && readingRange()) {
    clearReadingSelection();
    return;
  }
  if (layer) {
    if (layer.name === "translation-languages") {
      showLayer("translation-menu", { opener: layer.opener });
      return;
    }
    if (layer.name === "pdf-importing" || layer.pdfBusy && !layer.pdfPage) {
      tell("cancel-pdf-import");
      return;
    }
    if (layer.name === "pdf-error" && !layer.pdfPage) {
      tell("release-pdf-import");
      openPdfLibrary();
      return;
    }
    if (layer.name === "authorizing") {
      dismissLayer();
      return;
    }
    dismissLayer();
    return;
  }
  const editor = topbar.querySelector("#reader-address:focus-within");
  if (editor) { cancelReaderAddressEdit(editor); return; }
  if (openFootnote) { closeFootnote(); return; }
  if (returnToWeb && sourceAddress) { exitToSource(); return; }
  if (referenceHistory.length) { returnFromReference(); return; }
  if (tab === "home" && homeFromBrowser) {
    homeFromBrowser = false;
    navEpoch++;
    stopFeedTranslation();
    tell("resume-browser");
    return;
  }
  markPosition();
  hideBookmarkCard();
  navEpoch++;
  const previous = historyStack.pop();
  banner = "";
  readingIssue = null;
  if (previous) {
    active = previous.article;
    mode = previous.mode;
    returnToWeb = previous.returnToWeb;
    referenceHistory = previous.references;
    expandedComments = previous.expanded;
    continued = previous.continued;
    lookupAddress = active.url;
    tab = "reading";
    draw(previous.anchor);
    if (previous.anchor.id) jump(previous.anchor, true);
    markPosition();
    return;
  }
  const reopenWeb = returnToWeb;
  returnToWeb = false;
  active = null;
  retainedTranslations = null;
  continued = null;
  tab = "home";
  draw();
  if (reopenWeb) tell("resume-browser");
}

function changeMode(next) {
  const anchor = currentAnchor();
  const closedDirectory = layer?.name === "directory";
  const toolbarFocus = document.activeElement;
  const focusAction = toolbarFocus?.closest(".translation-control") ? toolbarFocus.dataset.action : "";
  mode = next;
  if (preferences.readingMode !== next) {
    preferences.readingMode = next;
    writeLocal("preferences", preferences);
  }
  dismissLayer();
  draw(anchor);
  if (closedDirectory) document.getElementById("toc-button")?.focus({ preventScroll: true });
  else if (focusAction === "translation-menu" || focusAction === "translate-primary") {
    topbar.querySelector(`[data-action="${focusAction}"]`)?.focus({ preventScroll: true });
  }
  markPosition();
}

function followFragment(fragment, from = null, marker = null) {
  let id;
  try { id = decodeURIComponent(fragment.slice(1)); }
  catch { return; }
  if (from && active.footnotes.some(note => note.id === id)) {
    openFootnoteBelow(id, from, marker);
    return;
  }
  const exact = active.blocks.find(row => row.id === id);
  const heading = exact || active.blocks.find(row => row.kind === "heading"
    && row.text.toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_|_$/g,"") === id.toLowerCase());
  const comment = !heading && findComment(id);
  if (!heading && !comment) return;
  if (from) referenceHistory.push(currentAnchor());
  if (comment) expandCommentPath(comment.comment.id);
  if (from || comment) drawReading();
  jump({ id: heading ? heading.id : "comment-" + comment.comment.id, y: 0 }, true);
  selectedSection = heading?.kind === "heading" ? { article: active, heading, scroll: scroller.scrollTop } : null;
  markPosition();
}

function expandCommentPath(id) {
  for (let node = findComment(id)?.parent; node; node = node.parent) {
    expandedComments.add(node.comment.id);
  }
}

function returnFromReference() {
  const anchor = referenceHistory.pop();
  if (!anchor) return;
  selectedSection = null;
  if (anchor.id?.startsWith("comment-")) expandCommentPath(anchor.id.slice(8));
  draw(anchor);
  jump(anchor, true);
  markPosition();
}

function closeFootnote() {
  const state = openFootnote;
  if (!state || state.closing) return;
  const finish = () => {
    if (openFootnote !== state || active !== state.article) return;
    const marker = clearFootnote(state);
    jump(state.anchor);
    restoreFootnoteLine(state, marker);
    marker?.focus({ preventScroll: true });
    markPosition();
  };
  const card = document.getElementById("reader-footnote");
  if (!card?.animate || window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches) {
    finish();
    return;
  }
  state.closing = true;
  card.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 110, fill: "forwards" }).finished.then(finish, finish);
}

function translatable(block) {
  return !!block.text && !block.skipTranslation && !["formula", "code", "table"].includes(block.kind);
}

async function loadMoreComments(article) {
  if (commentRequest === article || !host || !isLessWrongPost(article.url)) return;
  commentRequest = article;
  const epoch = navEpoch;
  const current = () => navEpoch === epoch && article === active;
  article.commentsError = false;
  try {
    while (article.commentsPending && current()) {
      const result = await rpc("comments", { url: article.url, commentSource: article.commentSource,
        comments: article.comments, commentsTotal: article.commentsTotal });
      if (!current()) return;
      if (!Array.isArray(result?.comments)) throw new Error("missing comments");
      const prior = new Map(article.comments.map(comment => [comment.id, comment]));
      const incoming = new Map(result.comments.map(comment => [comment.id, comment]));
      for (const comment of incoming.values()) {
        if (!prior.has(comment.id) && comment.collapsed === false) expandedComments.add(comment.id);
      }
      for (const comment of prior.values()) if (!incoming.has(comment.id)) incoming.set(comment.id, comment);
      article.comments = [...incoming.values()];
      article.commentsPending = !!result.commentsPending;
      article.commentsTotal = result.commentsTotal ?? article.commentsTotal;
      article.commentsError = !!result.commentsError || article.commentsPending && prior.size === incoming.size;
      if (article.commentsError) article.commentsPending = true;
      commentTrees.delete(article);
      saveArticle(article);
      drawReading();
      if (mode !== "original" && connected && !readingIssue) {
        if (translationRun?.article === article) translationRun.refresh = true;
        else translateArticle(mode);
      }
      if (article.commentsError) break;
    }
  } catch {
    if (current()) { article.commentsError = true; drawReading(); }
  } finally {
    if (commentRequest === article) commentRequest = null;
  }
}

function tableTextNodes(template) {
  const walker = document.createTreeWalker(template.content, 4);
  const nodes = [];
  for (let node = walker.nextNode(); node; node = walker.nextNode()) {
    if (/\p{L}/u.test(node.textContent) && !node.parentElement?.closest("code,pre,math,[role=math]")) nodes.push(node);
  }
  return nodes;
}

function translatedTable(block) {
  const template = document.createElement("template");
  template.innerHTML = block.html;
  tableTextNodes(template).forEach((node, index) => {
    const value = displayedValue("block:" + block.id + ":cell:" + index);
    if (value) node.textContent = value;
  });
  return template.innerHTML;
}

function articleTranslationItems(article, profile) {
  const items = [];
  const saved = readTranslations(article, profile);
  const add = (text, savedKey, kind, row, index = 0) => {
    if (text?.trim() && !saved[savedKey]) items.push({ text, savedKey, kind, row, index });
  };
  const links = (row, kind, prefix, index) => {
    if (!row.html?.includes("<a")) return;
    const template = document.createElement("template");
    template.innerHTML = row.html;
    Array.from(template.content.querySelectorAll("a[href]")).forEach((link, i) => {
      const text = link.textContent.trim();
      if (/\p{L}/u.test(text) && !/^https?:|^\w+@\w+\./.test(text)) add(text, prefix + ":link:" + i, kind, row, index);
    });
  };
  if (!isPdfAddress(article.url) && !translationTitle(article, profile)) add(article.title, "title", "title");
  article.blocks.forEach((row, index) => {
    const key = "block:" + row.id;
    if (translatable(row) && !getTranslation(row, article, false, profile)) add(row.text, key, "block", row, index);
    if (row.kind === "table" && row.html) {
      const template = document.createElement("template");
      template.innerHTML = row.html;
      tableTextNodes(template).forEach((node,i) => add(node.textContent.trim(), key + ":cell:" + i, "block", row, index));
    } else if (!row.skipTranslation && row.kind !== "code") links(row, "block", key, index);
  });
  for (const row of article.footnotes || []) {
    add(row.text, "note:" + row.id, "note", row);
    links(row, "note", "note:" + row.id);
  }
  for (const direction of ["previous","next"]) {
    const entry = article.series?.[direction];
    if (entry) add(entry.title, "series:" + direction, "series", entry);
  }
  article.comments.forEach((row, index) => {
    if (!getTranslation(row, article, true, profile)) add(row.text, "comment:" + row.id, "comment", row, index);
    links(row, "comment", "comment:" + row.id, index);
  });
  return items;
}

function setConnection(value) {
  if (!value) {
    preparedArticle = null;
    pendingTranslations.clear();
  }
  if (connected === value) return;
  connected = value;
  if (!value && !account.revision) account = {};
  renderRail();
  syncTranslationControl();
  publishEShell();
}

async function withConnection(next, direct = false, stillNeeded = () => true) {
  if (connected) return next();
  if (awaitingAuthorization || ["authorizing", "auth-error"].includes(layer?.name)) return;
  if (!direct && !multiProvider) {
    showLayer("login", { next });
    return;
  }
  const epoch = navEpoch;
  const currentLayer = layer;
  const available = await rpc("connection").catch(() => false);
  if (epoch !== navEpoch || currentLayer !== layer || !stillNeeded()) return;
  if (available || connected) {
    setConnection(true);
    return next();
  }
  return authorize(false, { next });
}

function translationBatches(items, firstBatchSize = 6, firstCharacterLimit = 4400) {
  const groups = [];
  let batch = [];
  let characters = 0;
  for (const item of items) {
    const limit = groups.length ? 6 : firstBatchSize;
    const characterLimit = groups.length ? 4400 : firstCharacterLimit;
    if (batch.length && (batch.length >= limit || characters + item.text.length > characterLimit)) {
      groups.push(batch);
      batch = [];
      characters = 0;
    }
    batch.push(item);
    characters += item.text.length;
  }
  if (batch.length) groups.push(batch);
  return groups;
}

function rankedArticleTexts(items, article, limit) {
  const anchor = currentAnchor();
  const pivot = Math.max(0, article.blocks.findIndex(block => block.id === anchor.id));
  const length = Math.max(1, article.blocks.length);
  const priority = item => {
    if (item.kind === "title") return -4 * length;
    if (item.kind === "comment") {
      if (visibleParagraphs.has("comment-" + item.row.id)) return -3 * length;
      return 3 * length + item.index;
    }
    if (item.kind === "note") return openFootnote?.id === item.row.id ? -3 * length : 2 * length;
    if (item.kind === "series") return 2 * length;
    const distance = (item.index - pivot + length) % length - (visibleParagraphs.has(item.row.id) ? length : 0);
    return item.savedKey.includes(":link:") ? distance + length : distance;
  };
  const nearest = [];
  const byText = new Map();
  // Only the first few candidates can enter this request, even for a very long discussion.
  for (const item of items) {
    const rank = priority(item);
    const existing = byText.get(item.text);
    if (existing) {
      existing.items.push(item);
      existing.rank = Math.min(existing.rank, rank);
    } else byText.set(item.text, { items: [item], rank });
  }
  let totalChars = 0;
  for (const candidate of byText.values()) {
    totalChars += candidate.items[0].text.length;
    const rank = candidate.rank;
    if (nearest.length === limit && rank >= nearest[limit - 1].rank) continue;
    let position = nearest.length;
    while (position && nearest[position - 1].rank > rank) position--;
    nearest.splice(position, 0, candidate);
    if (nearest.length > limit) nearest.pop();
  }
  return { nearest, totalChars, distinct: byText.size };
}

// A response generates its entries sequentially. Put consecutive paragraphs at the
// front of different responses, then distribute the remaining work by source length.
function openingArticleBatches(items, article) {
  if (!items.length) return [];
  const { nearest } = rankedArticleTexts(items, article, 24);
  const isProse = item => item.kind === "block" && item.savedKey === "block:" + item.row.id
    && ["paragraph", "quote"].includes(item.row.kind);
  const prose = nearest.filter(entry => entry.items.some(isProse));
  // A short post fits behind a single streaming lead. Keep the fastest path for
  // that paragraph and let the second response emit the next paragraphs first.
  if (prose.length && nearest.length <= 6) {
    const lead = prose[0];
    const nextParagraphs = prose.slice(1, 3);
    const follow = [...nextParagraphs, ...nearest.filter(entry => entry !== lead && !nextParagraphs.includes(entry))];
    if (follow.reduce((size, entry) => size + entry.items[0].text.length, 0) <= 1800) {
      return follow.length ? [lead.items, follow.flatMap(entry => entry.items)] : [lead.items];
    }
  }
  let streams = 2;
  if (prose.length >= 3) streams = nearest.length >= 14 && prose.length >= 9 ? 4 : 3;
  const groups = Array.from({ length: streams }, () => ({ items: [], chars: 0, count: 0 }));
  const first = new Set(prose.slice(0, streams));
  const ordered = [...first, ...nearest.filter(entry => !first.has(entry))];
  for (const entry of ordered) {
    const size = entry.items[0].text.length;
    let target;
    for (const group of groups) {
      if (group.count >= 6 || (group.count && group.chars + size > 1800)) continue;
      if (!target || group.chars < target.chars) target = group;
    }
    if (!target) break;
    for (const item of entry.items) target.items.push(item);
    target.chars += size;
    target.count++;
  }
  return groups.filter(group => group.count).map(group => group.items);
}

function nextArticleBatch(items, article) {
  if (!items.length) return [];
  const maxItems = 6;
  const maxChars = 4400;
  const { nearest, totalChars, distinct } = rankedArticleTexts(items, article, maxItems);
  const group = [];
  let chars = 0;
  let remaining = distinct;
  // When two requests remain, leave some prose for the next free worker instead
  // of sending six long paragraphs together and only short labels in the last call.
  const balanceTail = remaining > maxItems && remaining <= 2 * maxItems;
  for (const candidate of nearest) {
    const size = candidate.items[0].text.length;
    if (group.length && chars + size > maxChars) break;
    for (const item of candidate.items) group.push(item);
    chars += size;
    remaining--;
    if (balanceTail && remaining <= maxItems && totalChars - chars <= maxChars && chars >= totalChars * 0.6) break;
  }
  return group;
}

async function translateTexts(items, context, profile, stillNeeded = () => true, onPreview) {
  if (profile.revision && profileKey(profile) !== profileKey()) throw { code: "canceled" };
  const request = { ...profile, model: profile.actualModel || profile.model, context: context.slice(0, 250) };
  const indices = new Map();
  for (const [index, { text }] of items.entries()) {
    if (!indices.has(text)) indices.set(text, []);
    indices.get(text).push(index);
  }
  const texts = [...indices.keys()];
  const publish = (index, text) => {
    if (onPreview && stillNeeded()) for (const target of indices.get(texts[index])) onPreview(target, text);
  };
  const translateSingle = (text, index) => {
    if (profile.revision && profileKey(profile) !== profileKey()) throw { code: "canceled" };
    let draft = "";
    return rpc("translate", { ...request, text }, onPreview && (chunk => {
      if (typeof chunk === "string") publish(index, draft += chunk);
    }));
  };
  if (texts.length === 1) return Array(items.length).fill(await translateSingle(texts[0], 0));
  const expand = values => {
    const result = new Array(items.length);
    texts.forEach((text, index) => { for (const target of indices.get(text)) result[target] = values[index]; });
    return result;
  };
  try {
    const translated = await rpc("translate-batch", { ...request, texts }, onPreview && (item => {
      if (stillNeeded() && Number.isInteger(item?.index) && item.index >= 0 && item.index < texts.length
          && typeof item.text === "string" && item.text.trim()) publish(item.index, item.text);
    }));
    if (!Array.isArray(translated) || translated.length !== texts.length
        || translated.some(text => typeof text !== "string" || !text.trim())) throw { code: "invalid_response" };
    return expand(translated);
  } catch (error) {
    if (error.code !== "invalid_response") throw error;
    const translated = [];
    for (const [index, text] of texts.entries()) {
      if (!stillNeeded()) throw { code: "canceled" };
      publish(index, "");
      translated.push(await translateSingle(text, index));
    }
    return expand(translated);
  }
}

function paragraphPreviewMarkup(key) {
  const run = translationRun;
  const text = run?.article === active && run.key === storedTranslationKey(active.url, translationProfile())
    ? run.previews.get(key) : "";
  return `<p class="translation-preview" lang="${translationProfile().language}"${text ? "" : " hidden"}>${html(text || "")}</p>`;
}

function showParagraphPreview(block, comment, text) {
  if (deferWhileSelecting()) return;
  const row = document.getElementById("ra-" + (comment ? "comment-" : "") + block.id);
  const output = row?.querySelector(".translation-preview");
  if (output) {
    const anchor = row.getBoundingClientRect().bottom <= scroller.getBoundingClientRect().top + 3
      ? currentAnchor() : null;
    output.hidden = !text;
    output.textContent = text;
    if (anchor?.id) jump(anchor);
  }
}

function stopFeedTranslation() {
  translateWhenFeedReady = false;
  authorizeWhenFeedReady = false;
  feedRun = null;
}

function translateFeed(direct = false) {
  if (!feed.length) {
    if (feedState === "loading") {
      translateWhenFeedReady = true;
      authorizeWhenFeedReady ||= direct;
      announce("标题加载后会开始翻译。");
    } else announce("请先加载 LessWrong 帖子。");
    return;
  }
  const profile = translationProfile();
  if (connected && profile.revision && !profile.actualModel && !profile.model) {
    const visit = navEpoch;
    refreshModels().then(() => {
      if (visit !== navEpoch || profile.revision !== account.revision) return;
      if (translationProfile().actualModel) translateFeed(direct);
      else showAuthIssue("model_unavailable", openTranslationSettings);
    }).catch(error => translationError(error, openTranslationSettings));
    return;
  }
  const key = profileKey(profile);
  const storageKey = "feedTranslations:" + key;
  const missingTitles = saved => feed.filter(entry => saved[entry.url]?.original !== entry.title)
    .map(entry => ({ ...entry, text: entry.title }));
  translatedFeed = true;
  translateWhenFeedReady = true;
  updateFeedView();
  if (!missingTitles(readLocal(storageKey, {})).length || feedRun?.key === key) return;
  const epoch = navEpoch;
  const stillOnFeed = () => tab === "home" && navEpoch === epoch && translatedFeed && profileKey() === key;
  withConnection(async () => {
    if (profile.revision !== account.revision && tab === "home" && navEpoch === epoch) {
      translateFeed(direct);
      return;
    }
    if (!stillOnFeed()) return;
    const saved = readLocal(storageKey, {});
    const missing = missingTitles(saved);
    if (!missing.length) return;
    const run = { key, previews: new Map() };
    const stillViewing = () => feedRun === run && stillOnFeed();
    feedRun = run;
    updateFeedView();
    let completed = true;
    let pending = [];
    try {
      for (const group of translationBatches(missing)) {
        if (!stillViewing()) break;
        pending = group;
        eSetTitleState(group, key, "translating");
        updateFeedView();
        const translations = await translateTexts(group, "Titles of LessWrong posts", profile, stillViewing, (index, text) => {
          const entry = group[index];
          run.previews.set(entry.url, { original: entry.title, text });
          updateFeedView();
        });
        if (!stillViewing()) break;
        group.forEach((entry, index) => {
          delete saved[entry.url];
          saved[entry.url] = { original: entry.title, text: translations[index] };
        });
        writeLocal(storageKey, Object.fromEntries(Object.entries(saved).slice(-120)));
        run.previews.clear();
        eSetTitleState(group, key, "");
        pending = [];
        updateFeedView();
      }
    } catch (error) {
      completed = false;
      eSetTitleState(pending, key, error.code === "canceled" ? "" : "failed");
      if (stillViewing()) translationError(error, () => { if (stillOnFeed()) translateFeed(); });
    } finally {
      const refreshAfter = completed && stillViewing() && run.refreshAfter;
      if (feedRun === run) feedRun = null;
      updateFeedView();
      if (refreshAfter) translateFeed();
    }
  }, direct, stillOnFeed);
}

function translationMayBeIncomplete(source, output, language) {
  const original = source.trim(), translated = output.trim();
  if (!translated) return true;
  if (language !== "en" && original.length > 60 && /\b[a-z]{4,} [a-z]{4,}\b/i.test(original)
      && original.toLowerCase() === translated.toLowerCase()) return true;
  const numbers = original.replace(/(?<=\d)[,\s](?=\d)/g, "").match(/\b\d{2,}\b/g) || [];
  const result = translated.replace(/(?<=\d)[,，\s](?=\d)/g, "");
  return numbers.some(value => !result.includes(value));
}

function adviseTranslation(kind, current, next) {
  if (!current() || layer || adviceShown.has("article")) return;
  const article = active;
  const epoch = navEpoch;
  const profile = profileKey();
  adviceShown.add("article");
  pendingTranslationAdvice = { kind, next, current: () => active === article && navEpoch === epoch
    && tab === "reading" && mode !== "original" && profileKey() === profile };
  renderReadingSignals();
}

async function findAlternateModel(advice) {
  if (advice.loading) return;
  advice.loading = true;
  renderLayer();
  try {
    const available = await rpc("models");
    if (layer !== advice || !advice.current()) return;
    const chosen = translationProfile().model || available.find(item => item.recommended)?.id;
    const alternatives = available.filter(item => item.id !== chosen);
    advice.candidate = alternatives.find(item => item.fast || item.balanced)
      || alternatives.find(item => /sol/i.test(item.id)) || alternatives[0];
    advice.kind = advice.candidate ? "candidate" : "no-candidate";
  } catch {
    if (layer !== advice) return;
    advice.kind = "no-candidate";
  }
  advice.loading = false;
  renderLayer();
}

function translateArticle(next, direct = false) {
  const article = active;
  if (!article || article.imageOnly) return;
  const profile = translationProfile();
  if (article.url === example.url && profile.language === "zh-CN") { changeMode(next); return; }
  if (connected && profile.revision && !profile.actualModel && !profile.model) {
    const visit = navEpoch;
    refreshModels().then(() => {
      if (visit !== navEpoch || article !== active || profile.revision !== account.revision) return;
      if (translationProfile().actualModel) translateArticle(next, direct);
      else showAuthIssue("model_unavailable", openTranslationSettings);
    }).catch(error => translationError(error, openTranslationSettings));
    return;
  }
  const pdf = isPdfAddress(article.url);
  const initialComments = article.comments;
  const initialBlocks = article.blocks;
  const initialItems = articleTranslationItems(article, profile);
  if (!initialItems.length) {
    changeMode(next);
    return;
  }
  const key = storedTranslationKey(article.url, profile);
  const visit = { epoch: navEpoch };
  const stillOnArticle = () => active === article && tab === "reading" && navEpoch === visit.epoch
    && profileKey() === profileKey(profile);
  withConnection(async () => {
    if (profile.revision !== account.revision && active === article && navEpoch === visit.epoch) {
      translateArticle(next, direct);
      return;
    }
    if (!stillOnArticle()) return;
    banner = "";
    if (mode !== next || preferences.readingMode !== next || layer) changeMode(next);
    const pending = pendingTranslations.get(key);
    if (pending?.article === article) {
      if (pending.visit.epoch !== navEpoch || translationRun !== pending) {
        pending.visit.epoch = navEpoch;
        pending.refresh = true;
        pending.retry = pending.stopped;
        translationRun = pending;
        drawReading();
      }
      return;
    }
    const run = { key, article, visit, refresh: false, retry: false, stopped: false, previews: new Map(), inFlight: new Set() };
    pendingTranslations.set(key, run);
    translationRun = run;
    let remaining = initialComments === article.comments && initialBlocks === article.blocks
      ? initialItems : articleTranslationItems(article, profile);
    const stillViewing = () => translationRun === run && stillOnArticle() && mode !== "original";
    const isPrimary = item => (item.kind === "block" || item.kind === "comment")
      && item.savedKey === item.kind + ":" + item.row.id;
    const availableItems = () => {
      if (run.refresh) {
        remaining = articleTranslationItems(article, profile);
        run.refresh = false;
      }
      const saved = readTranslations(article, profile);
      return remaining.filter(item => !saved[item.savedKey] && !run.inFlight.has(item.savedKey)
        && (!isPrimary(item) || translationJobs.get(jobKey(article, item.row, item.kind === "comment", profile)) !== "working"));
    };
    const translateNext = async group => {
      const sent = new Set(group.map(item => item.savedKey));
      sent.forEach(key => run.inFlight.add(key));
      remaining = remaining.filter(item => !sent.has(item.savedKey));
      const blocks = [...new Set(group.filter(item => item.kind === "block").map(item => item.row))];
      const comments = [...new Set(group.filter(item => item.kind === "comment").map(item => item.row))];
      const primary = group.filter(isPrimary);
      const keys = primary.map(item => jobKey(article, item.row, item.kind === "comment", profile));
      keys.forEach(key => translationJobs.set(key, "working"));
      updateTranslationView(article, primary.filter(item => item.kind === "block").map(item => item.row));
      updateTranslationView(article, primary.filter(item => item.kind === "comment").map(item => item.row), true);
      const adviceTimer = setTimeout(() => {
        if (!run.stopped) adviseTranslation("slow", stillViewing, mode);
      }, 18000);
      try {
        const translations = await translateTexts(group, pdf ? "" : article.title, profile,
          () => !run.stopped && stillViewing(), (index, text) => {
            const item = group[index];
            if (text) clearTimeout(adviceTimer);
            if (isPrimary(item)) {
              run.previews.set(item.savedKey, text);
              showParagraphPreview(item.row, item.kind === "comment", text);
            } else if (item.kind === "title") {
              updateTranslatedTitle(article, text || article.title);
            }
          });
        if (profileKey(profile) !== profileKey()) throw { code: "canceled" };
        saveTranslations(article, Object.fromEntries(group.map((item, index) => [item.savedKey, translations[index]])), profile);
        keys.forEach(key => translationJobs.delete(key));
        if (stillViewing() && group.some(item => item.savedKey === "title")) {
          updateTranslatedTitle(article, translationTitle(article, profile));
        }
        const suspect = group.filter((item, index) => translationMayBeIncomplete(item.text, translations[index], profile.language));
        if (!run.stopped && suspect.length) adviseTranslation("quality", stillViewing, () => {
          for (const item of suspect) delete readTranslations(article, profile)[item.savedKey];
          writeLocal(storedTranslationKey(article.url, profile), readTranslations(article, profile));
          if (translationRun === run) run.refresh = true;
          else translateArticle(next);
        });
      } catch (error) {
        if (stillViewing() && group.some(item => item.kind === "title")) updateTranslatedTitle(article, article.title);
        keys.forEach(key => {
          if (error.code === "canceled") translationJobs.delete(key);
          else translationJobs.set(key, "failed");
        });
        if (!run.stopped && stillViewing()) translationError(error, () => {
          if (!stillOnArticle()) return;
          if (translationRun === run) run.retry = true;
          else translateArticle(next);
        });
        run.stopped = true;
        return false;
      } finally {
        clearTimeout(adviceTimer);
        sent.forEach(key => run.inFlight.delete(key));
        for (const item of group) run.previews.delete(item.savedKey);
        if (stillViewing()) {
          updateTranslationView(article, blocks);
          updateTranslationView(article, comments, true);
          if (group.some(item => item.kind === "series") && !deferWhileSelecting()) {
            const series = scroller.querySelector(".article-series");
            if (series) series.outerHTML = articleSeries();
          }
        }
      }
      return true;
    };
    const finishBatches = async group => {
      while (group.length && !run.stopped && stillViewing()) {
        if (!await translateNext(group) || run.stopped || !stillViewing()) return;
        group = nextArticleBatch(availableItems(), article);
      }
    };
    try {
      const opening = openingArticleBatches(availableItems(), article);
      await Promise.all(opening.map(finishBatches));
    } finally {
      if (pendingTranslations.get(key) === run) pendingTranslations.delete(key);
      if (translationRun === run) {
        translationRun = null;
        if (run.retry && stillOnArticle() && mode !== "original") translateArticle(mode);
      }
    }
  }, direct, stillOnArticle);
}

async function translateItem(article, block, comment = false) {
  if (connected && account.revision && !translationProfile().actualModel && !translationProfile().model) {
    try { await refreshModels(); }
    catch (error) { translationError(error, openTranslationSettings); return; }
    if (active !== article || !translationProfile().actualModel) return;
  }
  const profile = translationProfile();
  const key = jobKey(article, block, comment, profile);
  const epoch = navEpoch;
  const current = () => active === article && tab === "reading" && navEpoch === epoch
    && profileKey() === profileKey(profile);
  if (translationJobs.get(key) === "working") return;
  translationJobs.set(key, "working");
  updateTranslationView(article, [block], comment);
  try {
    const value = article.url === example.url && profile.language === "zh-CN"
      ? (block.zh || "示例已完成翻译。")
      : (await translateTexts([block], isPdfAddress(article.url) ? "" : article.title, profile, current,
        (_, text) => { if (mode !== "original") showParagraphPreview(block, comment, text); }))[0];
    if (profileKey(profile) !== profileKey()) throw { code: "canceled" };
    saveTranslations(article, { [(comment ? "comment:" : "block:") + block.id]: value }, profile);
    translationJobs.delete(key);
  } catch (error) {
    translationJobs.set(key, "failed");
    if (current()) translationError(error, () => { if (current()) translateItem(article, block, comment); });
  } finally {
    if (current()) updateTranslationView(article, [block], comment);
  }
}

function translationError(error, next) {
  if (["expired", "ineligible", "invalid_key", "not_connected"].includes(error.code)) {
    if (awaitingAuthorization || layer?.name === "authorizing" || layer?.name === "auth-error") return;
    setConnection(false);
    showAuthIssue(error.code, () => authorize(false, { next }));
  } else if (["network", "quota", "permission_denied", "rate_limit", "endpoint_unavailable"].includes(error.code)) {
    showAuthIssue(error.code, next);
  } else if (["model_unavailable", "unsupported_effort"].includes(error.code)) {
    models = [];
    showAuthIssue(error.code, openTranslationSettings);
  } else if (error.code !== "canceled") showAuthIssue("translation_failed", next);
}

function authIssueDetails(code) {
  return {
    canceled: ["已取消授权", "可以重新授权，或继续阅读。", "重新授权"],
    network: ["网络连接失败", "恢复网络连接后可继续翻译。已完成的译文仍可阅读。", "继续翻译"],
    ineligible: ["当前账号不支持翻译", "此账号没有可用于 Reader 的 ChatGPT 计划权限。"],
    quota: ["翻译用量已用尽", "已完成的译文仍可阅读。用量恢复后可以继续。", "继续翻译"],
    expired: ["需要重新连接 ChatGPT", "连接完成后会继续刚才的翻译。", "重新连接"],
    invalid_key: ["API 密钥已失效", "更换此连接的密钥，或选择其他翻译服务。", "修复连接"],
    not_connected: ["翻译服务尚未连接", "选择账号授权或 API Key。", "选择连接"],
    rate_limit: ["服务正在限流", "已完成的译文仍可阅读。请稍后继续。", "继续翻译"],
    permission_denied: ["当前模型无法调用", "请核对项目权限、模型和服务地区。", "重试"],
    endpoint_unavailable: ["服务地址暂不可用", "可检查网络或当前连接的服务地址。", "重试"],
    unsupported_effort: ["推理档位已变更", "请重新加载该连接的模型目录并选择可用档位。", "查看模型"],
    callback_timeout: ["连接已超时", "Reader 尚未收到授权结果。", "重新连接"],
    receiver_unavailable: ["无法接收授权", "可以从 Reader 重新发起连接。", "重新连接"],
    invalid_response: ["连接未完成", "此次授权结果无法验证，请重新连接。", "重新连接"],
    auth_tab_unavailable: ["无法打开授权页", "请使用支持安卓自定义标签页的默认浏览器。", "重试"],
    unsupported: ["当前设备无法发起授权", "可以继续阅读文章原文。"],
    model_unavailable: ["当前模型不可用", "可以切换模型后继续翻译。", "选择模型"],
    translation_failed: ["翻译失败", "已完成的译文仍可阅读。", "重试"]
  }[code] || ["授权未完成", "可重新连接，或继续阅读。", "重新连接"];
}

function authorizationProgressCopy(verifying) {
  return verifying ? ["正在连接 ChatGPT", "Reader 已收到授权结果。"]
    : ["等待 ChatGPT 授权", "Reader 尚未收到授权结果。"];
}

function renderReadingFeedback() {
  const element = document.querySelector("#reading-feedback");
  const advice = tab === "reading" && !readingIssue && pendingTranslationAdvice?.current()
    ? pendingTranslationAdvice : null;
  const issue = tab === "reading" ? readingIssue : null;
  element.hidden = !issue && !advice;
  if (advice) {
    const message = advice.kind === "slow" ? "翻译暂时较慢" : "部分译文可能不完整";
    element.innerHTML = `<div role="status"><strong>${message}</strong></div>
      <div class="reading-feedback-actions">${button("review-translation-advice", "查看建议", { style: "button quiet" })}
      ${button("dismiss-reading-feedback", "关闭提示", { style: "button quiet" })}</div>`;
    return;
  }
  if (!issue) {
    element.replaceChildren();
    return;
  }
  const [title, message, retryLabel] = authIssueDetails(readingIssue.code);
  element.innerHTML = `<div role="status"><strong>${html(title)}</strong><span>${html(message)}</span></div>
    <div class="reading-feedback-actions">
    ${retryLabel && readingIssue.retry
      ? button("retry-auth-issue", retryLabel, { style: "button primary" }) : ""}
    ${["ineligible", "quota"].includes(readingIssue.code) ? button("read-original", "查看原文") : ""}
    ${button("dismiss-reading-feedback", "关闭提示", { style: "button quiet" })}</div>`;
}

function renderReadingSignals() {
  const anchor = tab === "reading" ? currentAnchor() : null;
  renderReadingFeedback();
  if (anchor) jump(anchor);
}

function setReadingIssue(issue) {
  if (!readingIssue && !issue) return;
  readingIssue = issue;
  renderReadingSignals();
}

function showAuthIssue(code, retry, returnPanel = null) {
  if (!authIssueDetails(code)[2]) retry = null;
  if (tab === "reading") {
    if (layer?.name === "authorizing") dismissLayer();
    setReadingIssue({ code, retry });
  } else {
    showLayer("auth-error", { code, retry, returnPanel });
  }
}

function showLayer(name, extra = {}) {
  if (!selectionActions.hidden) clearReadingSelection();
  layer = { name, ...extra };
  syncTranslationControl();
  document.getElementById("toc-button")?.setAttribute("aria-expanded", String(name === "directory"));
  topbar.querySelector(".drawer-grip")?.setAttribute("aria-expanded", String(name === "tools" || nativeNavigationOpen));
  renderLayer();
  const pdfPassword = name === "pdf-error" && isPdfPasswordError(layer.code);
  if (!pdfPassword || typeof host?.presentEShell !== "function") {
    const current = name === "directory" ? floating.querySelector('[aria-current="location"]')
      : name === "translation-menu" || name === "translation-languages"
        ? floating.querySelector('[aria-pressed="true"]') : null;
    (current || floating.querySelector(pdfPassword ? "#pdf-password-form input" : "button"))
      ?.focus({ preventScroll: true });
    if (current?.closest(".directory-sections")) {
      const sections = current.closest(".directory-sections");
      sections.scrollTop = Math.max(0, current.offsetTop - sections.offsetTop - sections.clientHeight / 2);
    }
  }
}

function dismissLayer() {
  if (layer?.name === "directory") {
    closeTocPanel();
    return;
  }
  if (layer?.name === "pdf-error" && !layer.pdfPage) tell("release-pdf-import");
  if (layer?.restored) clearTimeout(authorizationPoll);
  const translationOpener = (layer?.name === "translation-menu" || layer?.name === "translation-languages")
    ? layer.opener || ".translation-dropdown" : "";
  const drawerWasOpen = layer?.name === "tools";
  layer = null;
  floating.replaceChildren();
  syncTranslationControl();
  if (translationOpener) topbar.querySelector(translationOpener)?.focus({ preventScroll: true });
  if (drawerWasOpen) {
    const drawerButton = topbar.querySelector(".drawer-grip");
    drawerButton?.setAttribute("aria-expanded", "false");
    drawerButton?.focus({ preventScroll: true });
  }
  publishEShell();
  if (websiteToolOpen) {
    websiteToolOpen = false;
    tell("website-tool-closed");
  }
}

function closeTocPanel() {
  if (layer?.name !== "directory") return;
  layer = null;
  const overlay = floating.querySelector(".directory-scrim");
  const panel = overlay?.querySelector(".directory-drawer");
  if (panel?.animate && !window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches) {
    overlay.inert = true;
    const animation = panel.animate(
      [{ transform: getComputedStyle(panel).transform },
        { transform: panel.dataset.side === "top" ? "translateY(-100%)" : "translateX(-100%)" }],
      { duration: 170, easing: "ease-in", fill: "forwards" }
    );
    const removeOverlay = () => overlay.remove();
    animation.finished.then(removeOverlay, removeOverlay);
  } else {
    floating.replaceChildren();
  }
  publishEShell();
  const button = document.getElementById("toc-button");
  button?.setAttribute("aria-expanded", "false");
  button?.focus({ preventScroll: true });
}

function closeTocPanelAndJumpTo(sectionId) {
  if (layer?.name !== "directory") return;
  closeTocPanel();
  jumpTo(sectionId);
}

function modal(title, message, actions) {
  return `<div class="scrim" data-overlay>
    <section class="dialog" role="dialog" aria-modal="true" aria-label="${html(title)}">
      <h2>${html(title)}</h2><p>${html(message)}</p><div class="action-row">${actions}</div></section></div>`;
}

function toolDrawer(title, body) {
  return `<div class="scrim" data-overlay><section class="drawer" data-side="left" role="dialog" aria-modal="true" aria-label="${html(title)}">
    <div class="drawer-header"><h2>${html(title)}</h2>${icon("close-layer", "×", ui("close"))}</div>${body}</section></div>`;
}

function translationEffortRows(profile, model) {
  const supported = Array.isArray(model?.reasoningEfforts)
    ? model.reasoningEfforts.filter(effort => effort !== "default") : [];
  if (!supported.length) {
    const subtitle = !connected ? "连接翻译服务后查看"
      : layer?.loading ? "正在读取可用档位"
      : layer?.error && !model ? "暂时无法读取档位" : "当前模型未提供可调档位";
    return [{ title: reasoningEfforts.default, subtitle, status: "selected" }];
  }
  const options = ["default", ...supported];
  const selected = options.includes(profile.effort) ? profile.effort
    : supported.includes(model.defaultReasoningEffort) ? model.defaultReasoningEffort : "default";
  return options.map(value => ({
    title: model.effortLabels?.[value] || reasoningEfforts[value] || (value === "enabled" ? "开启思考" : value),
    action: "choose-effort", value, status: value === selected ? "selected" : ""
  }));
}

function translationSettingsMarkup() {
  const current = translationProfile();
  const option = (action, label, value, pressed) => button(action, label, { value, pressed, style: "rail-button choice" });
  const recommended = models.find(model => model.recommended);
  const currentModel = current.model ? models.find(model => model.id === current.model) : recommended;
  const effortOptions = translationEffortRows(current, currentModel).map(row => row.action
    ? option(row.action, row.title, row.value, row.status === "selected")
    : `<p>${html(row.title)}<br><small class="muted">${html(row.subtitle)}</small></p>`).join("");
  let options = option("choose-model", recommended ? "自动 · " + recommended.label : "自动选择推荐模型", "", !current.model);
  options += models.map(model => option("choose-model", model.label + (model.verified === false ? "（待验证）" : ""),
    model.id, model.id === current.model)).join("");
  if (!connected) {
    options += button("connect-models", "连接翻译服务", { style: "button quiet" });
  } else if (layer.loading) {
    options += '<p class="muted" role="status">正在查询账号可用模型…</p>';
  } else if (layer.error) {
    options += '<p class="muted">暂时无法获取可用模型。</p>' + button("translation-settings", "重新加载");
  }
  return `<div class="tool-groups panels"><div><h3>推理强度</h3>${effortOptions}</div><div>${options}</div></div>`;
}

async function openTranslationSettings() {
  showLayer("translation-settings", { loading: connected });
  const current = layer;
  if (!current.loading) return;
  try {
    const available = await refreshModels();
    if (layer === current && connected) {
      models = Array.isArray(available) ? available : [];
      tell("translation-profile", translationProfile());
    }
  }
  catch { current.error = true; }
  finally {
    current.loading = false;
    if (layer === current) renderLayer();
    renderRail();
  }
}

function readingHistoryMarkup() {
  const history = Object.values(positions).filter(record => record?.url)
    .sort((left, right) => (right.updatedAt || 0) - (left.updatedAt || 0))
    .slice(0, 60);
  if (!history.length) return '<p class="muted">打开文章或 PDF 后，会在这里记录阅读位置。</p>';
  return `<ul class="tool-records">${history.map(record => `<li><button type="button" class="rail-button record"
    data-action="open-history" data-value="${html(record.url)}"><b>${html(record.title)}</b>
    <small>${isPdfAddress(record.url) ? "PDF · " : ""}${html(record.section ? "读到 " + record.section
      : modeLabel(record.mode, record.language) + " · " + Math.round((record.ratio || 0) * 100) + "%")}</small>
    </button></li>`).join("")}</ul>`;
}

function bookmarkKey(record) {
  return record.url + "\n" + record.id;
}

function canBookmarkArticle() {
  return tab === "reading" && !!active && !isPdfAddress(active.url);
}

function articleBookmarkKey(url) {
  if (!isLessWrongPost(url)) return url;
  const path = new URL(url).pathname;
  return path.match(/^\/(?:posts|s\/[^/]+\/p)\/([^/]+)/i)?.[1] || url;
}

function findArticleBookmark(url) {
  const key = articleBookmarkKey(url);
  return articleBookmarks.find(record => articleBookmarkKey(record.url) === key);
}

function currentArticleBookmark() {
  return canBookmarkArticle() ? findArticleBookmark(active.url) : undefined;
}

function persistArticleBookmarks(records) {
  if (!writeLocal("readerArticleBookmarks", records)) return false;
  articleBookmarks = records;
  return true;
}

function storeArticleBookmark(record) {
  const existing = findArticleBookmark(record.url);
  if (existing) return { result: "duplicate", record: existing };
  const operationId = globalThis.crypto?.randomUUID?.() || Date.now() + "-" + ++bookmarkOperation;
  const saved = { ...record, operationId };
  return persistArticleBookmarks([saved, ...articleBookmarks])
    ? { result: "saved", record: saved }
    : { result: "failed", record };
}

function bookmarkReducedMotion() {
  return !!window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches
    || host?.bookmarkReducedMotion?.() === true;
}

function hideBookmarkMark() {
  clearTimeout(bookmarkMarkTimer);
  articleBookmarkMark.hidden = true;
  articleBookmarkMark.replaceChildren();
  articleBookmarkMark.dataset.saved = "false";
}

function showBookmarkMark(point) {
  hideBookmarkMark();
  const bounds = scroller.getBoundingClientRect?.() || { top: 0, bottom: innerHeight, left: 0, right: innerWidth };
  const centerX = Math.max(bounds.left + 30, Math.min(bounds.right - 30, point.x));
  const preferredY = point.y - 52 >= bounds.top + 22 ? point.y - 52 : point.y + 52;
  const centerY = Math.max(bounds.top + 30, Math.min(bounds.bottom - 30, preferredY));
  if (articleBookmarkMark.style) {
    articleBookmarkMark.style.left = centerX + "px";
    articleBookmarkMark.style.top = centerY + "px";
  }
  articleBookmarkMark.dataset.reduced = String(bookmarkReducedMotion());
  articleBookmarkMark.innerHTML = `<span class="bookmark-mark-disc">${readerIcon("bookmark", 26)}</span>`;
  articleBookmarkMark.hidden = false;
}

function settleBookmarkMark(delay, saved) {
  if (articleBookmarkMark.hidden) return;
  if (saved) {
    articleBookmarkMark.dataset.saved = "true";
    articleBookmarkMark.style?.setProperty("--bookmark-motion-delay", delay + "ms");
  }
  bookmarkMarkTimer = setTimeout(hideBookmarkMark, delay + (saved ? 540 : 160));
}

function clearBookmarkNotice() {
  clearTimeout(bookmarkCardTimer);
  bookmarkFeedback = null;
  bookmarkHover = bookmarkContact = false;
  bookmarkCard.hidden = true;
  bookmarkCard.dataset.closing = "false";
  bookmarkCard.replaceChildren();
}

function hideBookmarkCard() {
  bookmarkWritePending = null;
  clearBookmarkNotice();
  hideBookmarkMark();
  articleBookmarkStatus.textContent = "";
}

function placeBookmarkCard() {
  const bounds = scroller.getBoundingClientRect?.();
  if (bounds && bounds.bottom > bounds.top) {
    bookmarkCard.style?.setProperty("--bookmark-space-below", Math.max(0, innerHeight - bounds.bottom) + "px");
  }
}

function closeBookmarkNotice() {
  if (!bookmarkFeedback || bookmarkCard.dataset.closing === "true") return;
  bookmarkCard.dataset.closing = "true";
  clearTimeout(bookmarkCardTimer);
  bookmarkCardTimer = setTimeout(clearBookmarkNotice, bookmarkReducedMotion() ? 0 : 160);
}

function pauseBookmarkNotice() {
  if (!bookmarkFeedback?.deadline || bookmarkCard.dataset.closing === "true") return;
  bookmarkFeedback.remaining = Math.max(0, bookmarkFeedback.deadline - Date.now());
  bookmarkFeedback.deadline = 0;
  clearTimeout(bookmarkCardTimer);
}

function resumeBookmarkNotice() {
  if (!bookmarkFeedback || bookmarkFeedback.deadline || bookmarkCard.dataset.closing === "true"
      || bookmarkHover || bookmarkContact || bookmarkCard.contains?.(document.activeElement)) return;
  bookmarkFeedback.deadline = Date.now() + bookmarkFeedback.remaining;
  bookmarkCardTimer = setTimeout(closeBookmarkNotice, bookmarkFeedback.remaining);
}

function showBookmarkCard(message, { undo, retry, delay = 0 } = {}) {
  clearBookmarkNotice();
  const reduced = bookmarkReducedMotion();
  const timeout = Math.max(5000, host?.bookmarkFeedbackTimeout?.() || 0);
  bookmarkFeedback = { undo, retry, deadline: 0, remaining: timeout + (reduced ? 0 : delay + 180) };
  bookmarkCard.dataset.reduced = String(reduced);
  bookmarkCard.style?.setProperty("--bookmark-notice-delay", delay + "ms");
  placeBookmarkCard();
  bookmarkCard.innerHTML = `<div class="bookmark-preview">
    <span class="bookmark-preview-mark">${readerIcon("bookmark", 22)}</span>
    <span class="bookmark-preview-copy">${html(message)}</span>
    ${undo ? button("undo-article-bookmark", ui("undo"), { value: undo.operationId, style: "bookmark-undo" }) : ""}
    ${retry ? button("retry-article-bookmark", ui("retry"), { style: "bookmark-undo" }) : ""}
  </div>`;
  bookmarkCard.hidden = false;
  articleBookmarkStatus.textContent = message;
  resumeBookmarkNotice();
}

bookmarkCard.addEventListener("focusin", pauseBookmarkNotice);
bookmarkCard.addEventListener("focusout", () => Promise.resolve().then(resumeBookmarkNotice));
bookmarkCard.addEventListener("pointerenter", event => {
  if (event.pointerType === "touch") return;
  bookmarkHover = true;
  pauseBookmarkNotice();
});
bookmarkCard.addEventListener("pointerleave", () => {
  bookmarkHover = false;
  resumeBookmarkNotice();
});
bookmarkCard.addEventListener("pointerdown", () => {
  bookmarkContact = true;
  pauseBookmarkNotice();
});
for (const name of ["pointerup", "pointercancel"]) {
  document.addEventListener(name, () => {
    if (!bookmarkContact) return;
    bookmarkContact = false;
    resumeBookmarkNotice();
  });
}
window.addEventListener("resize", () => {
  hideBookmarkMark();
  if (bookmarkFeedback) placeBookmarkCard();
});

function saveCurrentArticleBookmark(point) {
  if (!canBookmarkArticle() || bookmarkWritePending === active) return;
  const article = active;
  const started = Date.now();
  const existing = currentArticleBookmark();
  if (existing) {
    showExistingArticleBookmark(existing, point);
    return;
  }
  const draft = { url: article.url, title: displayTitle(), mode, anchor: currentAnchor() };
  const epoch = navEpoch;
  const write = () => {
    if (bookmarkWritePending !== article) return;
    bookmarkWritePending = null;
    if (active !== article || tab !== "reading" || navEpoch !== epoch) return;
    finishArticleBookmark(draft, article, point, started);
  };
  bookmarkWritePending = article;
  if (point) showBookmarkMark(point);
  // Let the outline reach the screen before localStorage work on the UI thread.
  if (point && typeof requestAnimationFrame === "function") {
    requestAnimationFrame(() => requestAnimationFrame(write));
  } else {
    write();
  }
}

function showExistingArticleBookmark(existing, point) {
  const message = point && firstBookmarkTip("bookmarkDoubleTapSeen")
    ? ui("alreadySaved") + " · " + ui("bookmarkHint") : ui("alreadySaved");
  if (point) {
    showBookmarkMark(point);
    settleBookmarkMark(40, false);
  }
  const undo = bookmarkFeedback?.undo;
  const remaining = bookmarkFeedback?.deadline
    ? Math.max(0, bookmarkFeedback.deadline - Date.now()) : bookmarkFeedback?.remaining;
  if (undo && undo.operationId === existing.operationId && remaining > 0 && bookmarkCard.dataset.closing !== "true") {
    bookmarkCard.querySelector(".bookmark-preview-copy")?.replaceChildren(message);
    articleBookmarkStatus.textContent = message;
  } else {
    showBookmarkCard(message);
  }
}

function finishArticleBookmark(draft, article, point, started) {
  const { result, record } = storeArticleBookmark(draft);
  if (result === "duplicate") {
    showExistingArticleBookmark(record, point);
    return;
  }
  if (result === "failed") {
    hideBookmarkMark();
    showBookmarkCard(ui("saveFailed"), { retry: article });
    return;
  }
  if (layer?.name === "bookmarks") {
    dismissLayer();
    scroller.focus?.({ preventScroll: true });
  }
  const elapsed = Date.now() - started;
  const motionDelay = Math.max(0, 80 - elapsed);
  if (point) {
    settleBookmarkMark(motionDelay, true);
    tell("bookmark-haptic");
  }
  const message = point && firstBookmarkTip("bookmarkDoubleTapSeen") ? ui("doubleSaved") : ui("saved");
  showBookmarkCard(message, { undo: record, delay: point ? motionDelay + 140 : 0 });
}

function removeArticleBookmark(record) {
  if (!record) return false;
  if (!persistArticleBookmarks(articleBookmarks.filter(item => item !== record))) {
    announce("暂时无法更新收藏");
    return false;
  }
  if (layer?.name === "bookmarks") {
    renderLayer();
    floating.querySelector("button")?.focus({ preventScroll: true });
  }
  return true;
}

function undoArticleBookmark(operation) {
  const record = bookmarkFeedback?.undo;
  if (!record || currentArticleBookmark() !== record
      || record.operationId !== operation || bookmarkCard.dataset.closing === "true") return;
  if (!removeArticleBookmark(record)) return;
  if (bookmarkCard.contains?.(document.activeElement)) scroller.focus?.({ preventScroll: true });
  hideBookmarkMark();
  showBookmarkCard(systemLanguage === "zh-CN" ? "已撤销收藏" : ui("unsaved"));
}

function bookmarkMarkup() {
  const save = canBookmarkArticle() && !currentArticleBookmark()
    ? button("bookmark-article", ui("savePost"), { style: "button" }) : "";
  const articles = articleBookmarks.map(record => {
    const value = encodeURIComponent(record.url);
    return `<li class="article-bookmark-row">
      ${button("open-article-bookmark", record.title, { value, style: "rail-button record" })}
      ${button("remove-article-bookmark", ui("unsave"), { value, style: "button quiet", name: ui("unsave") + " · " + record.title })}
    </li>`;
  }).join("");
  const passages = bookmarks.map(record => `<li><button type="button" class="rail-button record"
    data-action="open-bookmark" data-value="${html(encodeURIComponent(bookmarkKey(record)))}"><b>${html(record.title)}</b>
    <small>${html(record.text)}</small></button></li>`).join("");
  const hint = layer?.gestureHint ? `<div class="bookmark-hint" role="status">${readerIcon("bookmark", 18)}<span>${ui("bookmarkHint")}</span></div>` : "";
  const empty = `<p class="muted">${ui("emptyBookmarks")}</p>`;
  return `${hint}<div class="bookmark-groups"><section aria-labelledby="article-bookmarks-title">
    <div class="bookmark-section-header"><h3 id="article-bookmarks-title">${ui("articles")}</h3>${save}</div>
    ${articles ? `<ul class="tool-records">${articles}</ul>` : empty}
    </section><section aria-labelledby="passage-bookmarks-title"><h3 id="passage-bookmarks-title">${ui("passages")}</h3>
    ${passages ? `<ul class="tool-records">${passages}</ul>` : empty}
    </section></div>`;
}

function toggleBookmark(blockId) {
  if (!active || !blockId) return;
  const block = active.blocks.find(item => item.id === blockId);
  if (!block) return;
  const record = { url: active.url, id: block.id, mode, title: active.title, text: String(layer?.selection || block.text || "").slice(0, 160) };
  const saved = bookmarks.some(bookmark => bookmarkKey(bookmark) === bookmarkKey(record));
  bookmarks = saved ? bookmarks.filter(bookmark => bookmarkKey(bookmark) !== bookmarkKey(record))
    : [record, ...bookmarks].slice(0, 100);
  writeLocal("readerBookmarks", bookmarks);
  dismissLayer();
  drawReading();
  announce(ui(saved ? "unsaved" : "saved"));
}

function usageMarkup() {
  return eUsageSections(layer).map(section => `<section class="usage-source" data-source="${html(section.role)}">
    <h3>${html(section.title)}</h3><ul class="tool-records">${section.rows.map(row => {
      if (row.action) return `<li>${button(row.action, row.title, { style: "rail-button" })}</li>`;
      return `<li class="usage-day"><b>${html(row.title)}</b>
        ${row.subtitle ? `<small>${html(row.subtitle)}</small>` : ""}
        ${row.detail ? `<small>${html(row.detail)}</small>` : ""}
        ${row.retryAction ? button(row.retryAction, "重试") : ""}</li>`;
    }).join("")}</ul></section>`).join("");
}

async function openUsage() {
  showLayer("usage", { loading: true });
  const current = layer;
  const revision = account.revision;
  try {
    const stats = await rpc("usage");
    if (revision === account.revision) current.stats = stats;
  }
  catch { current.error = true; }
  finally {
    current.loading = false;
    if (layer === current) renderLayer();
  }
}

async function importPdf(operation = "import-pdf", options = {}) {
  if (layer?.name === "pdf-importing" || layer?.pdfBusy) return;
  const fromLibrary = layer?.name === "pdf-library" || layer?.fromLibrary;
  const passwordRetry = operation === "retry-pdf" && typeof options.password === "string"
    && layer?.name === "pdf-error" && isPdfPasswordError(layer.code);
  if (passwordRetry) {
    layer.pdfBusy = true;
    layer.progress = -1;
    renderLayer();
  } else showLayer("pdf-importing", { progress: -1 });
  const current = layer;
  try {
    const document = await rpc(operation, options);
    if (layer !== current) return;
    saveArticle(document);
    await openArticle(document.url, { remember: tab === "reading" });
    announce(document.imageOnly ? "已导入扫描件，可逐页查看原始图像。" : "已导入 PDF。点击翻译后，提取的文字才会发送给当前翻译服务。");
  } catch (error) {
    if (layer !== current) return;
    if (error.code === "canceled") {
      openPdfLibrary(true);
    } else if (passwordRetry && isPdfPasswordError(error.code)) {
      current.pdfBusy = false;
      current.progress = undefined;
      current.code = error.code;
      current.detail = error.detail;
      renderLayer();
    } else showPdfError(error, { fromLibrary });
  }
}

function renderLayer() {
  const type = layer.name;
  publishEShell();
  const close = icon("close-layer", "×", "关闭");
  const original = button("read-original", "继续读原文", { style: "button quiet" });
  const signIn = button("authorize", multiProvider ? "选择翻译服务" : "用 ChatGPT 登录", { style: "button primary" });
  const settingsChoice = (key, label, items) => `<div class="setting-item"><b>${label}</b><div class="settings-segments">
      ${items.map(([value, title]) => button("preference", title, { style: "", value: key + ":" + value, pressed: preferences[key] === value })).join("")}</div></div>`;
  if (type === "login") {
    floating.innerHTML = modal("连接翻译服务", multiProvider ? "选择连接后继续翻译本页。" : "登录后继续翻译本页。",
      signIn + button("close-layer", "取消"));
  } else if (type === "authorizing") {
    const [title, message] = authorizationProgressCopy(layer.verifying);
    floating.innerHTML = modal(title, message, original);
  } else if (type === "auth-error") {
    const [title, message, retryLabel] = authIssueDetails(layer.code);
    const retry = retryLabel && layer.retry ? button("retry-auth-issue", retryLabel, { style: "button primary" }) : "";
    const closeError = layer.returnPanel?.name === "usage" ? button("usage", "返回用量", { style: "button quiet" })
      : button("read-original", "查看原文", { style: "button quiet" });
    floating.innerHTML = modal(title, message, retry + closeError);
  } else if (type === "quota") {
    floating.innerHTML = modal("翻译额度已用尽", "已完成的译文仍可查看。可在当前服务中查看额度。",
      button("usage", "查看 Reader 用量", { style: "button primary" }) + original);
  } else if (type === "translation-advice") {
    const keepReading = button("close-layer", "继续阅读", { style: "button quiet" });
    const next = (label, value) => button("translation-advice", label, { value, style: "button primary" });
    const content = {
      slow: ["翻译暂时较慢", "这一批译文等待超过 18 秒。你也可查看账号可用的其他模型。",
        layer.loading ? "" : next("查看可用模型", "models")],
      quality: ["译文可能有错漏", "本批译文可能有未译文字，或原文中的数字没有保留。",
        next("重译问题段", "retry")],
      candidate: ["试用 " + (layer.candidate?.label || layer.candidate?.id || "其他模型"),
        "确认后，新的翻译将使用这个模型。当前已有译文可继续阅读。",
        next("确认切换", "switch")],
      "no-candidate": ["暂时没有其他可用模型", "你可以继续阅读当前译文。", ""]
    }[layer.kind];
    floating.innerHTML = modal(content[0], content[1], content[2] + keepReading);
  } else if (type === "tools") {
    floating.innerHTML = toolDrawer("工具", toolsMarkup());
  } else if (type === "translation-menu" || type === "translation-languages") {
    renderTranslationMenu(type === "translation-languages");
  } else if (type === "translation-settings") {
    floating.innerHTML = toolDrawer("翻译模型", translationSettingsMarkup());
  } else if (type === "history") {
    floating.innerHTML = toolDrawer("阅读记录", readingHistoryMarkup());
  } else if (type === "bookmarks") {
    floating.innerHTML = toolDrawer(ui("bookmarks"), bookmarkMarkup());
  } else if (type === "reading-help") {
    floating.innerHTML = toolDrawer("什么是阅读模式",
      '<p>Reader 从网页提取标题和正文，保留图片、可识别的公式、目录和脚注，让你专注于文章。</p><p>可调整字号和行距，切换原文、译文和对照。退出时记录当前位置，下次可接着读。要查看站点原有功能，可在工具中打开原网页。</p>');
  } else if (type === "pdf-importing") {
    const progress = Number.isFinite(layer.progress) && layer.progress >= 0 ? `value="${layer.progress}"` : "";
    floating.innerHTML = modal("导入 PDF", "选择文件后，Reader 会在本机提取可选取的文字。",
      `<progress max="100" ${progress} aria-label="导入进度"></progress>` + button("cancel-pdf-import", "取消导入"));
  } else if (type === "pdf-error") {
    const title = isPdfPasswordError(layer.code) ? "PDF 需要密码" : layer.code === "pdf_no_text" ? "扫描件 PDF" : "无法读取 PDF";
    const closePdf = button("close-layer", "关闭", { style: "button quiet" });
    if (isPdfPasswordError(layer.code)) renderPdfPasswordError(title);
    else {
      const retry = layer.code === "pdf_no_text" ? button("pdf-image-only", "仍要导入 · 仅查看原始页面图像", { style: "button primary" })
        : layer.pdfPage ? button("open-pdf-image", "重试", { value: layer.pdfPage }) : button("import-pdf", "选择其他文件");
      floating.innerHTML = modal(title, layer.detail, retry + closePdf);
    }
  } else if (type === "pdf-library") {
    const files = (layer.files || []).map(file => button("open-history", file.title,
      { value: file.url, style: "rail-button" })).join("");
    floating.innerHTML = toolDrawer("PDF 文库", (layer.cancelled ? '<p role="status">已取消导入。</p>' : "")
      + button("import-pdf", "选择 PDF", { style: "button primary" })
      + (files || `<p class="muted">${layer.loading ? "正在加载" : "暂无 PDF"}</p>`));
  } else if (type === "pdf-page-loading") {
    floating.innerHTML = modal(`第 ${layer.page} 页`, "正在读取本机页面。", button("close-layer", "关闭"));
  } else if (type === "pdf-page-image") {
    const page = layer.page;
    floating.innerHTML = `<div class="scrim" data-overlay><section class="dialog pdf-page-view" role="dialog" aria-modal="true" aria-label="PDF 页面">
      <div class="drawer-header"><h2>第 ${page} 页 / ${active.pageCount}</h2>${close}</div>
      <p class="muted">仅查看原始页面图像</p>
      <img src="${html(layer.image)}" alt="PDF 第 ${page} 页">
      <div class="action-row">${button("open-pdf-image", "上一页", { value: page - 1, disabled: page <= 1 })}
      ${button("open-pdf-image", "下一页", { value: page + 1, disabled: page >= active.pageCount })}</div></section></div>`;
  } else if (type === "settings") {
    const size = settingsChoice("size", "字号", [["small", "小"], ["medium", "中"], ["large", "大"]]);
    const leading = settingsChoice("leading", "行距", [["tight", "紧凑"], ["comfortable", "舒适"], ["loose", "宽松"]]);
    const theme = settingsChoice("theme", "外观", [["system", "跟随系统"], ["light", "始终浅色"], ["dark", "始终深色"]]);
    floating.innerHTML = `<div class="scrim" data-overlay><section class="dialog" role="dialog" aria-modal="true" aria-label="阅读设置">
      <div class="drawer-header"><h2>阅读设置</h2>${close}</div><div class="settings-box">${size}${leading}${theme}
      <label class="switch-row">打开 LessWrong 帖子时自动翻译 <input type="checkbox" data-setting="auto" ${preferences.auto ? "checked" : ""}></label>
      </div></section></div>`;
  } else if (type === "directory") {
    const side = innerWidth <= 600 ? "top" : "left";
    floating.innerHTML = `<div class="scrim directory-scrim" data-overlay><nav id="toc-panel" class="drawer directory-drawer"
      data-side="${side}" aria-label="${ui("contents")}">
      <div class="drawer-header"><h2>${ui("contents")}</h2><button type="button" class="icon" data-action="close-toc"
        aria-label="${ui("close")}">${readerIcon("close")}</button></div>
      ${tocMarkup()}</nav></div>`;
    const origin = topbar.querySelector(".reader-toolbar");
    const overlay = floating.querySelector(".directory-scrim");
    if (origin && overlay) overlay.style.top = `${origin.getBoundingClientRect().bottom}px`;
  } else if (type === "context") {
    const title = ui(layer.selection ? "selection" : "paragraph");
    const saved = bookmarks.some(bookmark => bookmark.url === active?.url && bookmark.id === layer.id);
    const entries = [["copy-selection", "copy"], ["share-selection", "share"],
      ...(active?.imageOnly ? [] : [["translate-one", "translate"], ["explain", "explain"]]),
      ["bookmark-block", saved ? "unsave" : "save"], ["close-layer", "close"]];
    floating.innerHTML = `<div class="scrim" data-overlay>
      <div class="menu selection-menu" role="dialog" aria-modal="true" aria-label="${html(title)}">
      <strong>${html(title)}</strong>
      ${entries.map(([action, key]) => button(action, ui(key), { style: "rail-button", value: layer.id })).join("")}</div></div>`;
  } else if (type === "explanation") {
    floating.innerHTML = modal(ui(layer.title || "explain"), layer.answer, button("close-layer", ui("back")));
    floating.querySelector(".dialog")?.classList.add("selection-answer");
  } else if (type === "usage") {
    const disabled = !!layer.checkingConnection;
    const actions = connected
      ? button("verify-connection", "检查连接", { disabled })
        + (multiProvider ? button("authorize", "管理翻译服务", { disabled })
          : button("authorize", "更换账号", { value: "new-account", disabled })
            + button("disconnect", "断开 ChatGPT 连接", { style: "button quiet", disabled }))
      : signIn;
    floating.innerHTML = toolDrawer("Reader Token 用量", usageMarkup()
      + `<div class="action-row">${actions}</div>`
      + (layer.connectionNotice ? `<p class="muted" role="status">${html(layer.connectionNotice)}</p>` : ""));
  }
}

async function verifyChatGptConnection() {
  const settings = layer;
  if (settings?.name !== "usage" || !connected || settings.checkingConnection) return;
  settings.checkingConnection = true;
  settings.connectionNotice = "正在检查连接…";
  renderLayer();
  try {
    const available = await rpc("verify-connection");
    settings.connectionNotice = available === true ? (multiProvider ? "翻译连接可用。" : "ChatGPT 连接正常。")
      : "暂时无法确认连接，请重试。";
  } catch (error) {
    if (layer !== settings) return;
    if (error.code === "expired" || error.code === "ineligible") {
      models = [];
      setConnection(false);
    }
    settings.connectionNotice = {
      expired: "ChatGPT 会话已失效，请登录后继续翻译。",
      ineligible: "此账号没有可用于 Reader 的 ChatGPT 计划权限。",
      network: "暂时无法连接翻译服务，请检查网络后重试。"
    }[error.code] || "暂时无法确认连接，请重试。";
  } finally {
    settings.checkingConnection = false;
    if (layer === settings) renderLayer();
  }
}

async function authorize(newAccount, { next = layer?.next,
  returnPanel = layer?.name === "usage" ? layer : layer?.returnPanel } = {}) {
  if (multiProvider) {
    if (awaitingAuthorization) return;
    const visit = navEpoch;
    const origin = layer;
    awaitingAuthorization = true;
    markPosition();
    try {
      const state = await rpc("translation-services", { resume: !!next && next !== openTranslationSettings });
      updateAccount(state);
      if (visit !== navEpoch || origin !== layer) return;
      if (returnPanel?.name === "usage") openUsage();
      else dismissLayer();
      if (state?.connected && (state.resume || next === openTranslationSettings)) next?.();
    } catch (error) {
      if (visit === navEpoch && error.code !== "canceled") translationError(error, next);
    } finally { awaitingAuthorization = false; }
    return;
  }
  if (awaitingAuthorization || layer?.name === "authorizing") return;
  setReadingIssue(null);
  markPosition();
  const reading = tab === "reading" && active ? { ...positions[active.url] } : null;
  const startedAt = navEpoch;
  writeLocal("pendingAuthorizationReading", reading);
  awaitingAuthorization = true;
  showLayer("authorizing", { next, returnPanel });
  const requestLayer = layer;
  try {
    await rpc("authorize", { newAccount }, phase => {
      if (layer === requestLayer && navEpoch === startedAt) showAuthorizationProgress(phase === "verifying");
    });
    models = [];
    setConnection(true);
    if (layer === requestLayer && navEpoch === startedAt) {
      if (returnPanel?.name === "usage") openUsage();
      else dismissLayer();
      if (reading && active?.url === reading.url && tab === "reading") {
        jump(reading);
        markPosition();
      }
      next?.();
    }
  } catch (error) {
    if (layer !== requestLayer || navEpoch !== startedAt) return;
    if (error.code === "canceled") {
      if (returnPanel?.name === "usage") openUsage();
      else dismissLayer();
      if (reading && active?.url === reading.url) jump(reading);
    } else {
      showAuthIssue(error.code, () => {
        if (navEpoch === startedAt) authorize(newAccount, { next, returnPanel });
      }, returnPanel);
    }
  } finally {
    awaitingAuthorization = false;
    writeLocal("pendingAuthorizationReading", null);
  }
}

async function refreshAuthorization() {
  clearTimeout(authorizationPoll);
  const requestLayer = layer?.name === "authorizing" ? layer : null;
  try {
    const status = await rpc("authorization-status");
    if (requestLayer && layer !== requestLayer) return;
    if (["starting", "pending", "verifying"].includes(status)) {
      showAuthorizationProgress(status === "verifying");
      if (layer?.restored) authorizationPoll = setTimeout(refreshAuthorization, 800);
      return;
    }
    if (awaitingAuthorization) return;
    const available = await rpc("connection");
    if (awaitingAuthorization || (requestLayer && layer !== requestLayer)) return;
    setConnection(available);
    const reading = readLocal("pendingAuthorizationReading", null);
    if (!layer?.restored) {
      if (reading) writeLocal("pendingAuthorizationReading", null);
      return;
    }
    writeLocal("pendingAuthorizationReading", null);
    if (status === "ok") {
      dismissLayer();
      if (reading && active?.url === reading.url && tab === "reading") {
        jump(reading);
        markPosition();
      }
    } else if (status === "idle" || status === "canceled") dismissLayer();
    else showAuthIssue(status, () => authorize(false));
  } catch { /* Original articles remain readable without ChatGPT. */ }
}

function showAuthorizationProgress(verifying) {
  if (layer?.name === "authorizing") {
    if (verifying && !layer.verifying) {
      layer.verifying = true;
      renderLayer();
    }
  } else if (!awaitingAuthorization && !layer) {
    const reading = readLocal("pendingAuthorizationReading", null);
    if (reading && active?.url === reading.url) showLayer("authorizing", { restored: true, verifying });
  }
}

async function completeSharedAuthorization(accepted) {
  if (!accepted) {
    announce("Reader 尚未收到授权结果。");
    return;
  }
  await refreshAuthorization();
}

function changePreference(key, value) {
  const anchor = currentAnchor();
  if (key === "language") preferences.languageChosen = true;
  if (account.connectionId && (key === "model" || key === "efforts")) {
    preferences.connections = { ...preferences.connections,
      [account.connectionId]: { ...activePreferences(), [key]: value } };
  } else preferences[key] = value;
  if (key === "language" || key === "model" || key === "efforts") {
    tell("translation-profile", translationProfile());
    translationRun = null;
    stopFeedTranslation();
    banner = "";
    readingIssue = null;
  }
  applyPreferences();
  writeLocal("preferences", preferences);
  draw(anchor);
  markPosition();
}

function jumpTo(id) {
  jump({ id, y: 0 });
  const heading = active?.blocks.find(block => block.id === id && block.kind === "heading");
  if (id !== "comments") {
    selectedSection = heading ? { article: active, heading, scroll: scroller.scrollTop } : null;
  }
  markPosition();
}

function renderTranslationMenu(languagePicker) {
  const language = translationProfile().language;
  const selected = preferences.language;
  const title = ui(languagePicker ? "target" : "options");
  const row = (action, label, value = "", pressed) => `<button type="button" class="translation-menu-row"
    data-action="${action}" data-value="${html(value)}"${pressed === undefined ? "" : ` aria-pressed="${pressed}"`}>
    <span>${html(label)}</span>${pressed ? readerIcon("check") : action === "translation-languages" ? readerIcon("right") : ""}
  </button>`;
  const choices = languagePicker
    ? row("translation-language", ui("system") + " · " + languages[systemLanguage], "system", selected === "system")
      + Object.entries(languages).map(([code, label]) => row("translation-language", label, code, code === selected)).join("")
    : row("translation-format", ui("original"), "original", mode === "original")
      + row("translation-format", ui("compare"), "compare", mode === "compare")
      + row("translation-languages", ui("target") + " · " + languages[language]);

  const back = languagePicker ? button("translation-menu-back", ui("back"), { style: "translation-menu-back" }) : "";
  floating.innerHTML = `<div class="translation-overlay" data-overlay><section id="reader-translation-menu"
    class="translation-popover" role="dialog" aria-label="${title}">
    <div class="translation-menu-header"><b>${title}</b>${back}</div>${choices}</section></div>`;
  const toolbar = topbar.querySelector(".reader-toolbar");
  const control = topbar.querySelector(".translation-control");
  const popup = floating.querySelector(".translation-popover");
  if (toolbar && control && popup) {
    const top = toolbar.getBoundingClientRect().bottom + 4;
    popup.style.top = `${top}px`;
    popup.style.maxHeight = `${Math.max(0, innerHeight - top - 12)}px`;
    popup.style.right = `${Math.min(Math.max(12, innerWidth - control.getBoundingClientRect().right), Math.max(12, innerWidth - popup.offsetWidth - 12))}px`;
  }
}

function chooseTranslationFormat(format, direct = false) {
  if (!active || active.imageOnly) return;
  if (format === "original") {
    if (mode !== format) changeMode(format);
  } else {
    translateArticle(format, direct);
  }
}

function handle(action, value) {
  switch (action) {
    case "open": openArticle(value); break;
    case "home": {
      dismissLayer();
      markPosition();
      navEpoch++;
      readingIssue = null;
      active = null;
      homeFromBrowser = false;
      historyStack = [];
      returnToWeb = false;
      tab = "home";
      draw();
      break;
    }
    case "resume": {
      const last = readLocal("lastPosition", null);
      openArticle(last?.url || example.url, { restore: true });
      break;
    }
    case "lesswrong": browseAddress("https://www.lesswrong.com/"); break;
    case "reload-feed": refreshFeed(true); break;
    case "feed-translate": dismissLayer(); translateFeed(true); break;
    case "retry-feed-title": retryFeedTitle(value); break;
    case "feed-original": dismissLayer(); translatedFeed = false; stopFeedTranslation(); updateFeedView(); break;
    case "retry-article": openArticle(lookupAddress, {
      force: true, keepNavigation: true, translate: translateAfterLoad, readingMode: readingModeAfterLoad, direct: authorizeAfterLoad
    }); break;
    case "back": goBack(); break;
    case "cancel-address-edit": cancelReaderAddressEdit(topbar.querySelector("#reader-address")); break;
    case "settings": showLayer("settings"); break;
    case "exit-reading": exitToSource(); break;
    case "tools": {
      if (typeof host?.openNavigation === "function") {
        if (nativeNavigationOpen) break;
        if (layer) dismissLayer();
        markPosition();
        nativeNavigationOpen = true;
        const menu = topbar.querySelector('[data-action="tools"]');
        menu?.setAttribute("aria-expanded", "true");
        host.openNavigation(active?.url || sourceAddress || "", tab === "reading", mode,
          canBookmarkArticle(), !!currentArticleBookmark());
      } else if (tab === "home" && innerWidth > 760) {
        homeToolsCollapsed = !homeToolsCollapsed;
        draw();
      } else {
        showLayer("tools");
        rpc("account-state").then(updateAccount).catch(() => {});
      }
      break;
    }
    case "reading-help": showLayer("reading-help"); break;
    case "history": showLayer("history"); break;
    case "open-history": openArticle(value, { restore: true }); break;
    case "bookmarks": {
      const gestureHint = firstBookmarkTip("bookmarkListHintSeen");
      showLayer("bookmarks", { gestureHint });
      if (gestureHint) {
        const panel = layer;
        setTimeout(() => {
          if (layer !== panel) return;
          panel.gestureHint = false;
          floating.querySelector(".bookmark-hint")?.remove();
        }, Math.max(4200, host?.bookmarkFeedbackTimeout?.() || 0));
      }
      break;
    }
    case "selection-scope": openSelectionActions(value); break;
    case "bookmark-block": toggleBookmark(value); break;
    case "bookmark-article": saveCurrentArticleBookmark(); break;
    case "retry-article-bookmark":
      if (bookmarkFeedback?.retry === active && bookmarkCard.dataset.closing !== "true") saveCurrentArticleBookmark();
      break;
    case "undo-article-bookmark": undoArticleBookmark(value); break;
    case "remove-article-bookmark":
    case "open-article-bookmark": {
      const saved = articleBookmarks.find(record => encodeURIComponent(record.url) === value);
      if (!saved) break;
      if (action === "remove-article-bookmark") {
        if (removeArticleBookmark(saved)) {
          if (bookmarkFeedback?.undo === saved) hideBookmarkCard();
          announce("已移除文章收藏");
        }
      } else openArticle(saved.url, { locate: saved, remember: true });
      break;
    }
    case "open-bookmark": {
      const saved = bookmarks.find(record => encodeURIComponent(bookmarkKey(record)) === value);
      if (saved) openArticle(saved.url, { locate: saved });
      break;
    }
    case "open-series": openReadingLink(value); break;
    case "import-pdf": importPdf(); break;
    case "cancel-pdf-import": tell("cancel-pdf-import"); break;
    case "pdf-library": openPdfLibrary(); break;
    case "open-pdf-image": openPdfImage(Number(value)); break;
    case "pdf-image-only": importPdf("retry-pdf", { imageOnly: true }); break;
    case "pdf-retry-password": {
      if (layer?.pdfPage) openPdfImage(layer.pdfPage, value);
      else importPdf("retry-pdf", { password: value });
      break;
    }
    case "translation-settings": openTranslationSettings(); break;
    case "connect-models": authorize(false, { next: openTranslationSettings }); break;
    case "choose-model": {
      if (!value || models.some(model => model.id === value)) changePreference("model", value || "");
      break;
    }
    case "choose-effort": {
      const profile = translationProfile();
      const model = profile.model ? models.find(item => item.id === profile.model) : models.find(item => item.recommended);
      if (connected && translationEffortRows(profile, model).some(row => row.action && row.value === value)) {
        changePreference("efforts", { ...activePreferences().efforts, [profile.actualModel || profile.model]: value });
      }
      break;
    }
    case "directory": {
      if (tab !== "reading" || !active || active.imageOnly) break;
      if (layer?.name === "directory") closeTocPanel();
      else {
        keepAnchor = currentAnchor();
        showLayer("directory");
      }
      break;
    }
    case "close-toc": closeTocPanel(); break;
    case "toc-section": closeTocPanelAndJumpTo(value); break;
    case "return-reference": returnFromReference(); break;
    case "toggle-comment": {
      if (expandedComments.has(value)) expandedComments.delete(value);
      else expandedComments.add(value);
      drawReading();
      document.getElementById("ra-comment-" + value)?.querySelector(".comment-replies")
        ?.focus({ preventScroll: true });
      break;
    }
    case "original-page": {
      dismissLayer();
      if (active?.url === example.url) browseAddress("https://www.lesswrong.com/");
      else exitToSource();
      break;
    }
    case "translate-primary":
      if (mode === "chinese" && connected) showLayer("translation-menu", { opener: ".translation-primary" });
      else chooseTranslationFormat("chinese", true);
      break;
    case "translation-menu":
      if (layer?.name === "translation-menu" || layer?.name === "translation-languages") dismissLayer();
      else showLayer("translation-menu", { opener: ".translation-dropdown" });
      break;
    case "translation-menu-back": showLayer("translation-menu", { opener: layer?.opener }); break;
    case "translation-languages": showLayer("translation-languages", { opener: layer?.opener }); break;
    case "translation-language": {
      if (value !== "system" && !Object.hasOwn(languages, value)) break;
      const next = mode === "compare" ? "compare" : "chinese";
      dismissLayer();
      if (value !== preferences.language) {
        changePreference("language", value);
        chooseTranslationFormat(next);
      } else if (mode === "original" || !connected) {
        chooseTranslationFormat(next);
      }
      break;
    }
    case "translation-format":
      if (!["original", "compare"].includes(value)) break;
      dismissLayer();
      if (value !== mode || !connected) chooseTranslationFormat(value);
      break;
    case "translation-advice": {
      const advice = layer;
      if (advice?.name !== "translation-advice" || !active) break;
      if (value === "models") {
        findAlternateModel(advice);
      } else if (value === "retry") {
        dismissLayer();
        advice.next?.();
      } else if (value === "switch" && advice.candidate?.id && advice.current()) {
        const id = advice.candidate.id;
        const next = mode;
        dismissLayer();
        changePreference("model", id);
        translateArticle(next);
      }
      break;
    }
    case "translate-one": {
      const article = active;
      const block = article.blocks.find(item => item.id === value);
      const selection = layer?.selection;
      dismissLayer();
      if (selection && block) {
        requestPassage(article, selection, false);
        break;
      }
      if (!block || !translatable(block)) break;
      const translate = () => {
        if (mode === "original") changeMode("chinese");
        translateItem(article, block);
      };
      if (article.url === example.url && translationProfile().language === "zh-CN") translate();
      else withConnection(translate);
      break;
    }
    case "translate-comment": {
      const article = active;
      const comment = article.comments.find(item => item.id === value);
      if (!comment) break;
      if (article.url === example.url && translationProfile().language === "zh-CN") translateItem(article, comment, true);
      else withConnection(() => translateItem(article, comment, true));
      break;
    }
    case "explain": {
      const article = active;
      const block = article.blocks.find(item => item.id === value);
      if (!block || article.imageOnly) break;
      const text = layer?.selection || block.text;
      dismissLayer();
      if (article.url === example.url && translationProfile().language === "zh-CN") {
        showLayer("explanation", { answer: "这段示例说明，系统即使继续给出看似合理的输出，也可能已经偏离原来的目标。" });
        break;
      }
      requestPassage(article, text, true);
      break;
    }
    case "copy-selection":
    case "share-selection": {
      const text = layer?.selection || active.blocks.find(item => item.id === value)?.text;
      dismissLayer();
      if (text) tell(action === "copy-selection" ? "copy" : "share", { text });
      if (text && action === "copy-selection") announce(ui("copied"));
      break;
    }
    case "verify-connection": verifyChatGptConnection(); break;
    case "authorize": authorize(value === "new-account"); break;
    case "retry-auth-issue": {
      const retry = readingIssue?.retry || layer?.retry;
      if (layer?.name === "auth-error") dismissLayer();
      setReadingIssue(null);
      retry?.();
      break;
    }
    case "disconnect": rpc("disconnect").then(result => {
      setConnection(false);
      models = [];
      openUsage();
      if (result === "revocation_unconfirmed") announce("已在本机退出。可在 ChatGPT 设置中撤销访问。");
    }); break;
    case "usage": openUsage(); break;
    case "chatgpt-usage": tell("chatgpt-usage"); break;
    case "review-translation-advice": {
      const advice = pendingTranslationAdvice;
      pendingTranslationAdvice = null;
      renderReadingSignals();
      if (advice?.current()) showLayer("translation-advice", advice);
      break;
    }
    case "dismiss-reading-feedback":
      pendingTranslationAdvice = null;
      if (readingIssue) setReadingIssue(null);
      else renderReadingSignals();
      break;
    case "read-original":
      setReadingIssue(null);
      if (active) changeMode("original"); else dismissLayer();
      break;
    case "close-footnote": closeFootnote(); break;
    case "close-layer":
      if (layer?.pdfBusy && !layer.pdfPage) tell("cancel-pdf-import");
      else if (layer?.name === "pdf-error" && !layer.pdfPage) {
        tell("release-pdf-import");
        openPdfLibrary();
      }
      else dismissLayer();
      break;
    case "preference": {
      const [key, option] = value.split(":");
      changePreference(key, option);
      floating.querySelector(`[data-value="${value}"]`)?.focus({ preventScroll: true });
      break;
    }
  }
}

document.addEventListener("click", event => {
  const target = event.target.closest("[data-action]");
  if (target) {
    handle(target.dataset.action, target.dataset.value);
    return;
  }
  if (event.target.matches("[data-overlay]")) {
    if (layer?.name === "directory") closeTocPanel();
    else if (!["authorizing", "pdf-importing"].includes(layer?.name) && !layer?.pdfBusy) dismissLayer();
    return;
  }
  if (layer?.name === "directory" && !event.target.closest("#toc-panel")) {
    closeTocPanel();
    return;
  }
  const link = event.target.closest("a[href]");
  if (!link || !active) return;
  event.preventDefault();
  const destination = link.getAttribute("href");
  if (destination.startsWith("#")) {
    followFragment(destination, link.closest("[data-anchor]")?.dataset.anchor, link);
  } else if (normalizedAddress(destination)) {
    const url = new URL(destination, active.url);
    const current = active.url === example.url ? null : new URL(active.url);
    if (url.hash && current && url.origin === current.origin && url.pathname === current.pathname && url.search === current.search) {
      followFragment(url.hash, link.closest("[data-anchor]")?.dataset.anchor, link);
    } else openReadingLink(url.href);
  }
});

document.addEventListener("submit", event => {
  if (event.target.id === "pdf-password-form") {
    event.preventDefault();
    const password = event.target.querySelector("input");
    const value = password.value;
    if (value) handle("pdf-retry-password", value);
    return;
  }
  if (!["address", "reader-address"].includes(event.target.id)) return;
  event.preventDefault();
  const input = event.target.querySelector("input");
  titleInput = input.value;
  input.blur();
  if (event.target.id === "reader-address") {
    const url = normalizedAddress(titleInput);
    if (url) openReadingLink(url);
    else announce("请输入有效的网页地址。");
  } else browseAddress(titleInput);
});
function cancelReaderAddressEdit(form) {
  const input = form?.querySelector("input");
  if (input) {
    input.value = input.defaultValue;
    input.blur();
  }
  form?.querySelector(".address-cancel")?.blur();
}
document.addEventListener("focusout", event => {
  const form = event.target.closest("#reader-address");
  if (!form || form.contains(event.relatedTarget)) return;
  const input = form.querySelector("input");
  input.value = input.defaultValue;
});
document.addEventListener("input", event => {
  if (event.target.closest("#address")) titleInput = event.target.value;
});
document.addEventListener("change", event => {
  if (event.target.dataset.setting) changePreference(event.target.dataset.setting, event.target.checked);
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape" && (layer || tab !== "home")) goBack();
});

let drawerTouch;
scroller.addEventListener("touchstart", event => {
  const point = event.touches[0];
  drawerTouch = !layer && tab === "reading" && event.touches.length === 1 && point.clientX >= 24 && point.clientX <= 80
    && !event.target.closest("a,button,input,pre,table,.formula,math,.wide-media")
    && !String(window.getSelection?.() || "").trim() ? { x: point.clientX, y: point.clientY } : null;
}, { passive: true });
scroller.addEventListener("touchend", event => {
  const start = drawerTouch;
  drawerTouch = null;
  if (!start || layer || event.touches.length || String(window.getSelection?.() || "").trim()) return;
  const point = event.changedTouches[0];
  const dx = point.clientX - start.x;
  if (dx >= 66 && dx >= 1.8 * Math.abs(point.clientY - start.y)) handle("tools");
}, { passive: true });
scroller.addEventListener("touchcancel", () => { drawerTouch = null; }, { passive: true });

const bookmarkTapDistance = 18;
const bookmarkTapInterval = 300;
const bookmarkInteractive = "a,button,input,select,textarea,label,summary,[data-action],[contenteditable],"
  + "img,figure,video,audio,iframe,pre,code,table,[role=button],[role=link],.formula,.footnote,.comment-list,.article-series";
let bookmarkPointer;
let previousBookmarkTap;

function resetBookmarkGesture() {
  bookmarkPointer = previousBookmarkTap = null;
}

function isBookmarkTapTarget(event) {
  return !layer && !nativeNavigationOpen && canBookmarkArticle() && !event.target.closest(bookmarkInteractive)
    && !String(window.getSelection?.() || "").trim();
}

function nearBookmarkTap(tap, event) {
  return Math.hypot(event.clientX - tap.x, event.clientY - tap.y) <= bookmarkTapDistance;
}

function isSecondBookmarkTap(event, now) {
  return previousBookmarkTap?.article === active && previousBookmarkTap.type === event.pointerType
    && now - previousBookmarkTap.time <= bookmarkTapInterval && nearBookmarkTap(previousBookmarkTap, event);
}

scroller.addEventListener("pointerdown", event => {
  if (!event.isPrimary || event.button !== 0 || !isBookmarkTapTarget(event)) {
    resetBookmarkGesture();
    return;
  }
  const now = Date.now();
  bookmarkPointer = { id: event.pointerId, x: event.clientX, y: event.clientY, time: now, article: active };
  if (event.pointerType === "mouse" && isSecondBookmarkTap(event, now)) event.preventDefault();
});
scroller.addEventListener("pointermove", event => {
  if (bookmarkPointer?.id === event.pointerId && !nearBookmarkTap(bookmarkPointer, event)) resetBookmarkGesture();
}, { passive: true });
scroller.addEventListener("pointerup", event => {
  const start = bookmarkPointer;
  bookmarkPointer = null;
  const now = Date.now();
  if (!start || start.id !== event.pointerId || start.article !== active
    || now - start.time > bookmarkTapInterval || !nearBookmarkTap(start, event) || !isBookmarkTapTarget(event)) {
    resetBookmarkGesture();
    return;
  }
  if (isSecondBookmarkTap(event, now)) {
    resetBookmarkGesture();
    saveCurrentArticleBookmark({ x: event.clientX, y: event.clientY });
  } else {
    previousBookmarkTap = { article: active, time: now, x: event.clientX, y: event.clientY, type: event.pointerType };
  }
}, { passive: true });
for (const name of ["pointercancel", "scroll"]) scroller.addEventListener(name, resetBookmarkGesture, { passive: true });

// A touch long-press belongs to WebView. Replacing its selection with a focused
// dialog here would remove the handles before the reader can drag either end.
function readingRange() {
  if (tab !== "reading" || !active || active.imageOnly || layer || nativeNavigationOpen) return null;
  const selection = window.getSelection?.();
  if (!selection?.rangeCount || selection.isCollapsed) return null;
  const range = selection.getRangeAt(0);
  return scroller.contains(range.commonAncestorContainer) ? range : null;
}

function selectionBlock(range) {
  const start = range?.startContainer;
  return (start?.nodeType === 1 ? start : start?.parentElement)?.closest(".pair[data-anchor]");
}

// A range belongs to live DOM nodes. Continue translating into the normal
// caches but coalesce streaming rows and incoming comments into one redraw.
function deferWhileSelecting() {
  if (!readingRange()) return false;
  deferredArticle = active;
  return true;
}

function flushSelectionUpdates() {
  selectionActions.hidden = true;
  if (deferredArticle && deferredArticle === active && tab === "reading") draw(currentAnchor());
  deferredArticle = null;
}

function clearReadingSelection() {
  if (readingRange()) window.getSelection().removeAllRanges();
  flushSelectionUpdates();
}

function updateSelectionActions() {
  selectionFrame = null;
  const range = readingRange();
  if (!range) {
    flushSelectionUpdates();
    return;
  }
  resetBookmarkGesture();
  const block = selectionBlock(range);
  if (!block) {
    selectionActions.hidden = true;
    return;
  }
  if (selectionActions.hidden) {
    selectionActions.setAttribute("aria-label", ui("selection"));
    selectionActions.innerHTML = ["selection", "paragraph"].map(scope =>
      button("selection-scope", ui(scope), { value: scope, style: "" })).join("");
    selectionActions.hidden = false;
  }
  const bounds = scroller.getBoundingClientRect();
  const selected = range.getBoundingClientRect();
  const above = (selected.top + selected.bottom) > (bounds.top + bounds.bottom);
  selectionActions.style.top = above ? bounds.top + 8 + "px" : "auto";
  selectionActions.style.bottom = above ? "auto" : innerHeight - bounds.bottom + 8 + "px";
}

function queueSelectionActions() {
  if (selectionFrame == null) selectionFrame = requestAnimationFrame(updateSelectionActions);
}

document.addEventListener("selectionchange", queueSelectionActions);
scroller.addEventListener("scroll", () => {
  if (!selectionActions.hidden) queueSelectionActions();
}, { passive: true });
// Keep selection intact until the click (including stylus / touch compatibility mouse events).
selectionActions.addEventListener("pointerdown", event => event.preventDefault());
selectionActions.addEventListener("mousedown", event => event.preventDefault());

function openSelectionActions(scope) {
  const range = readingRange();
  const block = selectionBlock(range);
  if (!block) return;
  const selection = scope === "selection" ? String(window.getSelection()).trim() : "";
  if (scope === "selection" && !selection) return;
  const id = block.dataset.anchor;
  clearReadingSelection();
  showLayer("context", { id, selection });
}

scroller.addEventListener("contextmenu", event => {
  if (event.pointerType !== "mouse" || event.sourceCapabilities?.firesTouchEvents || readingRange()) return;
  const block = event.target.closest(".pair[data-anchor]");
  if (!block || event.target.closest("a,button,input")) return;
  event.preventDefault();
  showLayer("context", { id: block.dataset.anchor });
});

// An excerpt must never overwrite the full paragraph's cached translation.
function requestPassage(article, text, explain) {
  const epoch = navEpoch;
  const current = () => active === article && tab === "reading" && navEpoch === epoch;
  withConnection(async () => {
    if (!current()) return;
    showLayer("explanation", { title: explain ? "explain" : "translated", answer: ui("working") });
    const dialog = layer;
    const profile = translationProfile();
    const valid = () => current() && profileKey() === profileKey(profile);
    let preview = "";
    const present = answer => {
      if (layer !== dialog || !valid()) return;
      dialog.answer = answer;
      const output = floating.querySelector(".dialog p");
      if (output) output.textContent = answer;
    };
    try {
      const answer = await rpc("translate", { ...profile, text,
        context: isPdfAddress(article.url) ? "" : article.title, explain },
        chunk => present(preview += chunk));
      present(answer);
    } catch (error) {
      if (layer !== dialog || !valid()) return;
      dismissLayer();
      translationError(error, () => { if (valid()) requestPassage(article, text, explain); });
    }
  }, false, current);
}

applyPreferences();
tell("translation-profile", translationProfile());
draw();
host?.initialized();
refreshAuthorization();
if (!host) refreshFeed();
