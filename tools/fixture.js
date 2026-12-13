// Simulate native-service results without making account or network requests in the browser.
(() => {
  const url = "https://www.lesswrong.com/posts/penpotFixture/why-agents-fail-silently";
  const query = new URL(location.href).searchParams;
  if (query.get("mock-long-status") === "1") {
    const bar = document.getElementById("topbar");
    new MutationObserver(() => {
      const strip = bar.querySelector(".status-strip");
      if (strip) strip.textContent = "LESSWRONG READER · 正在同步 · 已从本机缓存恢复草稿 · 3篇新帖子正在后台同步 · 请勿关闭应用或切换至后台";
    }).observe(bar, { childList: true });
  }
  const patchPreview = query.get("mock-e-patch") === "1";
  const mixedFeed = [
    { url, title: ReaderDemo.title, detail: "原文 · 设计验证数据" },
    { url: url + "-translated", title: "A Note on Long-Form Reading", detail: "已翻译 · 设计验证数据" },
    { url: url + "-pending", title: "Three Ways to Revisit a Proof", detail: "设计验证数据" },
    { url: url + "-failed", title: "How to Read a Difficult Argument", detail: "设计验证数据" }
  ];
  let authorized = patchPreview;
  let authorizationStatus = "idle";
  let outstanding;
  let authRequest;
  const timeoutAuthorization = query.get("mock-auth") === "callback_timeout";
  const complete = (...args) => setTimeout(() => window.ReaderNative.complete(...args), 15);
  window.ReaderBridge = {
    initialized() {},
    request(id, action, input) {
      const values = JSON.parse(input);
      if (action === "feed") {
        if (patchPreview) {
          setTimeout(() => {
            window.ReaderNative.complete(id, mixedFeed, "", "");
            queueMicrotask(() => {
              const key = profileKey();
              const translated = mixedFeed[1];
              writeLocal("feedTranslations:" + key, {
                [translated.url]: { original: translated.title, text: "关于长篇阅读的一则笔记" }
              });
              translatedFeed = true;
              eSetTitleState([mixedFeed[2]], key, "translating");
              eSetTitleState([mixedFeed[3]], key, "failed");
              updateFeedView();
            });
          }, 15);
        } else complete(id, [{ url, title: ReaderDemo.title, detail: ReaderDemo.detail }], "", "");
      } else if (action === "article") {
        const copy = structuredClone(ReaderDemo);
        copy.url = values.url;
        delete copy.titleZh;
        for (const part of [...copy.blocks, ...copy.comments]) delete part.zh;
        complete(id, copy, "", "");
      } else if (action === "translate") {
        const item = [...ReaderDemo.blocks, ...ReaderDemo.comments].find(part => part.text === values.text);
        complete(id, values.explain ? "这是示例解释。" : item?.zh || ReaderDemo.titleZh, "", "");
      } else if (action === "connection") {
        complete(id, authorized, "", "");
      } else if (action === "usage") {
        const measured = { inputTokens: 400, outputTokens: 250, totalTokens: 650, requests: 3,
          usageReportedRequests: 2, translateRequests: 2, explainRequests: 1 };
        complete(id, { measured: { ...measured, days: [{ ...measured, date: "2026-12-02" }] },
          legacy: [{ date: "2026-12-02", requests: 2, inputTokens: 100, outputTokens: null, totalTokens: null }] }, "", "");
      } else if (action === "authorization-status") {
        complete(id, authorizationStatus, "", "");
      } else if (action === "authorize") {
        authorizationStatus = "pending";
        authRequest = id;
        outstanding = setTimeout(() => {
          if (timeoutAuthorization) {
            authorizationStatus = "callback_timeout";
            complete(id, null, authorizationStatus, "未收到浏览器返回的授权结果。");
            return;
          }
          authorized = true;
          authorizationStatus = "ok";
          complete(id, true, "", "");
        }, 500);
      } else if (action === "cancelAuthorization") {
        clearTimeout(outstanding);
        authorizationStatus = "canceled";
        complete(authRequest, null, "canceled", "已取消授权");
      } else if (action === "disconnect") {
        authorized = false;
        authorizationStatus = "idle";
        complete(id, "ok", "", "");
      }
    }
  };
})();
