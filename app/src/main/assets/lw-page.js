// Evaluated in the top-level LessWrong page by BrowserPane. Only text leaves this closure.
(() => {
  const ignored = [
    "script", "style", "noscript", "textarea", "input", "select", "option", "code", "pre",
    "svg", "math", "canvas", "iframe", "template", "[hidden]", "[aria-hidden='true']",
    "[contenteditable]:not([contenteditable='false'])", "[role='textbox']",
    ".katex", ".MathJax", "[data-reader-private]", "[class*='AccountMenu']", "[class*='UserMenu']", "a[href^='/users/']"
  ].join(",");
  const originals = new Map();
  const cached = new Map();
  const drafts = new Map();
  const pending = new Map();
  // Match the visible post titles before unrelated header and sidebar labels in the same viewport.
  const postTitle = ".PostsTitle-root a[href], .LWPostsItem-title a[href], "
    + ".PostsItem-title a[href], .PostsItem2-title a[href], a[class*='FeedPostCard-title'][href]";
  let sequence = 0;
  let epoch = -1;
  let format = "chinese";
  let dirty = true;
  let firstBatch = true;
  let scope = "";
  let watching = false;

  const markDirty = () => { dirty = true; };
  const observer = new MutationObserver(markDirty);
  function watch() {
    if (watching) return;
    watching = true;
    observer.observe(document.documentElement, {
      childList: true, subtree: true, characterData: true, attributes: true,
      attributeFilter: ["aria-hidden", "hidden", "class", "style", "open"]
    });
    window.addEventListener("scroll", markDirty, { capture: true, passive: true });
    window.addEventListener("resize", markDirty);
  }

  function pieces(raw) {
    const result = [];
    // Preserve original whitespace between pieces, and keep network batches bounded even for a
    // single very long text node. A normal paragraph occupies just one piece.
    let start = 0;
    while (start < raw.length) {
      let end = Math.min(start + 2400, raw.length);
      if (end < raw.length) {
        const span = raw.slice(start + 1550, end);
        const matches = [...span.matchAll(/[.!?]\s+|\s+/g)];
        if (matches.length) end = start + 1550 + matches[matches.length - 1].index;
        if (/[\uD800-\uDBFF]/.test(raw.charAt(end - 1))) end--;
      }
      const text = raw.slice(start, end);
      const core = text.trim();
      const offset = core ? text.indexOf(core) : 0;
      result.push({
        core, prefix: text.slice(0, offset), suffix: text.slice(offset + core.length),
        needsTranslation: /[a-zA-Z\u00c0-\u024f]/.test(core) && !/^https?:\/\/\S+$/.test(core)
      });
      start = end;
    }
    return result;
  }

  function writeIfComplete(node, record) {
    if (node.data !== record.source && node.data !== record.written) return;
    let result = record.source;
    if (format !== "original" && record.pieces.every(p => !p.needsTranslation || cached.has(p.core) || drafts.has(p.core))) {
      result = record.pieces.map(p => {
        if (!p.needsTranslation) return p.prefix + p.core + p.suffix;
        const translated = cached.get(p.core) ?? drafts.get(p.core);
        const text = format === "compare" && p.core !== translated ? p.core + " ／ " + translated : translated;
        return p.prefix + text + p.suffix;
      }).join("");
    }
    record.written = result === record.source ? null : result;
    if (node.data !== result) node.data = result;
  }

  function present(next) {
    if (format === next) return;
    const anchor = document.elementFromPoint(innerWidth / 2, Math.min(80, innerHeight / 3));
    const initialTop = anchor?.getBoundingClientRect().top;
    format = next;
    for (const [node, record] of originals) {
      if (!node.isConnected) originals.delete(node);
      else writeIfComplete(node, record);
    }
    if (anchor?.isConnected) {
      const delta = anchor.getBoundingClientRect().top - initialTop;
      if (Math.abs(delta) > 1) window.scrollBy(0, delta);
    }
    dirty = true;
  }

  function take(currentEpoch, ticket, nextFormat = format, currentScope = "") {
    if (scope !== currentScope) {
      restore();
      scope = currentScope;
    }
    watch();
    present(nextFormat);
    if (currentEpoch !== epoch) {
      epoch = currentEpoch;
      if (drafts.size) {
        drafts.clear();
        for (const [node, record] of originals) if (node.isConnected) writeIfComplete(node, record);
      }
      pending.clear();
      dirty = true;
      firstBatch = true;
    }
    if (!dirty || !document.body || format === "original") return [];
    dirty = false;
    for (const node of originals.keys()) {
      if (!node.isConnected) originals.delete(node);
    }
    const root = document.body;
    const blocked = new WeakMap();
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
      acceptNode(node) {
        const el = node.parentElement;
        if (!el || !/[a-zA-Z\u00c0-\u024f]/.test(node.data)) return NodeFilter.FILTER_REJECT;
        if (!blocked.has(el)) blocked.set(el, !!el.closest(ignored));
        return blocked.get(el) ? NodeFilter.FILTER_REJECT : NodeFilter.FILTER_ACCEPT;
      }
    });
    const candidates = new Map();
    const ready = [];
    const ranks = new WeakMap();
    const queued = new Set();
    for (const batch of pending.values()) {
      for (const source of batch.sources.values()) queued.add(source);
    }
    let node;
    while ((node = walker.nextNode())) {
      let record = originals.get(node);
      if (record && node.data === record.written) continue;
      const element = node.parentElement;
      if (!ranks.has(element)) {
        const rect = element.getBoundingClientRect();
        let rank = null;
        if (rect.width && rect.height && getComputedStyle(element).visibility === "visible") {
          rank = rect.bottom < 0 ? innerHeight - rect.bottom : Math.max(0, rect.top - innerHeight);
        } else if (getComputedStyle(element).display === "contents") {
          const range = document.createRange();
          range.selectNodeContents(node);
          const box = range.getBoundingClientRect();
          if (box.width && box.height) rank = Math.max(0, box.top - innerHeight, -box.bottom);
        }
        if (rank === 0 && element.closest(postTitle)) rank = -1;
        ranks.set(element, rank);
      }
      const rank = ranks.get(element);
      if (rank === null) continue; // Hidden replies become candidates when expanded by the reader.
      if (!record || record.source !== node.data) {
        record = { source: node.data, written: null, pieces: pieces(node.data) };
        originals.set(node, record);
      }
      // Batch text writes after geometry reads, especially when restoring a full list of cached titles.
      if (record.pieces.some(piece => cached.has(piece.core) || drafts.has(piece.core))) ready.push(node);
      for (const p of record.pieces) {
        if (!p.needsTranslation || cached.has(p.core) || queued.has(p.core)) continue;
        const old = candidates.get(p.core);
        if (old === undefined || old > rank) candidates.set(p.core, rank);
      }
    }
    for (const target of ready) writeIfComplete(target, originals.get(target));
    const request = [];
    const sources = new Map();
    const limit = firstBatch ? 2 : 6;
    const charLimit = firstBatch ? 2400 : 4500;
    let chars = 0;
    for (const [text] of [...candidates].sort((a, b) => a[1] - b[1])) {
      if (request.length >= limit) break;
      if (chars + text.length > charLimit) continue;
      const id = "w" + (++sequence);
      sources.set(id, text);
      request.push({ id, text });
      chars += text.length;
    }
    if (request.length) {
      const targets = new Map([...sources.values()].map(s => [s, new Set()]));
      for (const [node, record] of originals) {
        for (const piece of record.pieces) targets.get(piece.core)?.add(node);
      }
      pending.set(ticket, { sources, targets });
      firstBatch = false;
    }
    if (request.length < candidates.size) dirty = true;
    return request;
  }

  function preview(currentEpoch, ticket, id, value) {
    const batch = pending.get(ticket);
    if (epoch !== currentEpoch || !batch?.sources.has(id) || typeof value !== "string" || !value.trim()) return false;
    const source = batch.sources.get(id);
    drafts.set(source, value);
    for (const node of batch.targets.get(source)) {
      const record = originals.get(node);
      if (node.isConnected && record) writeIfComplete(node, record);
    }
    return true;
  }

  function apply(currentEpoch, ticket, translations) {
    const batch = pending.get(ticket);
    if (epoch !== currentEpoch || !batch) return false;
    pending.delete(ticket);
    const complete = [...batch.sources.keys()].every(id => typeof translations[id] === "string" && translations[id].trim());
    for (const [id, source] of batch.sources) {
      drafts.delete(source);
      if (complete) cached.set(source, translations[id].trim());
    }
    for (const [node, record] of originals) {
      if (!node.isConnected) originals.delete(node);
      else writeIfComplete(node, record);
    }
    dirty = true;
    return complete;
  }

  function restore(keepTitles = false) {
    watching = false;
    observer.disconnect();
    window.removeEventListener("scroll", markDirty, true);
    window.removeEventListener("resize", markDirty);
    // Retain only verified, visible post-link titles in this live document. Drop DOM references and drafts.
    const titles = new Map();
    for (const [node, record] of originals) {
      if (keepTitles && titles.size < 192 && node.isConnected && node.parentElement?.closest(postTitle)
          && !node.parentElement.closest(ignored) && record.pieces.length === 1
          && (node.data === record.written || node.data === record.source)) {
        const source = record.pieces[0].core;
        const value = cached.get(source);
        if (value && source.length <= 512 && value.length <= 512) titles.set(source, value);
      }
      if (node.isConnected && node.data === record.written && node.data !== record.source) {
        node.data = record.source;
      }
    }
    originals.clear();
    cached.clear();
    for (const [source, value] of titles) cached.set(source, value);
    drafts.clear();
    pending.clear();
    epoch = -1;
    dirty = true;
    firstBatch = true;
  }

  return { take, preview, apply, present, restore };
})()
