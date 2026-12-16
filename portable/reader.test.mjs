import assert from "node:assert/strict";
import { once } from "node:events";
import { request as httpRequest } from "node:http";
import { test } from "node:test";
import { createReaderServer } from "./server.mjs";
import { extractArticle, fetchArticle, postUrl, translateParagraph } from "./reader.mjs";
import { nativeNames, preference, resolveTarget, systemLanguage, targets } from "./languages.mjs";
import { labels } from "./labels.mjs";

const articleUrl = "https://www.lesswrong.com/posts/2rWKkWuPrgTMpLRbp/lesswrong-faq";

test("system locale, manual target and reset are independent of UI language", () => {
  for (const [locale, expected] of Object.entries({
    "zh-HK": "zh-TW", "zh-Hant-SG": "zh-TW", "zh-Hans-HK": "zh-CN", zh: "zh-CN",
    "zh-MO": "zh-TW", "pt_BR": "pt", "in-ID": "id", "de-CH": "de", "nl-NL": "en", "": "en"
  })) assert.equal(systemLanguage(locale), expected);
  for (const code of [undefined, "", "system", "it", "constructor"]) {
    assert.equal(preference(code), "system");
    assert.equal(resolveTarget(code, "de"), "de");
  }
  assert.equal(resolveTarget("ja", "de"), "ja");
  assert.equal(resolveTarget("ja", "fr"), "ja");
  assert.equal(resolveTarget("system", "fr"), "fr");
});

test("all eleven UI locales can be used as explicit API targets", async () => {
  assert.equal(Object.keys(targets).length, 11);
  for (const [code, name] of Object.entries(targets)) {
    assert.ok(nativeNames[code]);
    assert.deepEqual(Object.keys(labels[code]), Object.keys(labels.en));
    assert.ok(Object.values(labels[code]).every(value => value.trim()));
    assert.equal(systemLanguage(code), code);
    const result = await translateParagraph("Sample text.", code, {
      key: "fixture", model: "fixture",
      fetcher: async (_, options) => {
        assert.ok(JSON.parse(options.body).instructions.startsWith("Translate the supplied excerpt to " + name + "."));
        return Response.json({ status: "completed", output: [{ type: "message", role: "assistant",
          content: [{ type: "output_text", text: name }] }] });
      }
    });
    assert.equal(result, name);
  }
  for (const code of ["system", "constructor", ["en"], "zh-Hans"]) {
    await assert.rejects(() => translateParagraph("Text.", code), { status: 400 });
  }
});
const sample = [
  '<title>Reading on a tablet</title><main><h1>A small lamp</h1><div hidden>',
  '<div class="PostBody-postContent"><p>The path &amp; its steps are clearly visible.</p>',
  '<h2>Lighting</h2><blockquote><p>Start with a small light.</p></blockquote><script>BAD()</script></div>',
  '</div><aside class="CommentsList-root"><p>Ignore private comments</p></aside></main>'
].join("");

test("accept only plain LessWrong post URLs and drop query parameters", () => {
  assert.equal(postUrl(articleUrl + "?utm_source=demo#section").href, articleUrl);
  for (const url of [
    "https://www.lesswrong.com.evil.example/posts/2rWKkWuPrgTMpLRbp/test",
    "https://www.lesswrong.com:444/posts/2rWKkWuPrgTMpLRbp/test",
    "http://www.lesswrong.com/posts/2rWKkWuPrgTMpLRbp/test",
    "https://other@www.lesswrong.com/posts/2rWKkWuPrgTMpLRbp/test",
    "https://www.lesswrong.com/posts/2rWKkWuPrgTMpLRbp/%2fp",
    "https://www.lesswrong.com/api/health",
  ]) assert.throws(() => postUrl(url), { status: 400 });
});

test("retain reading structure and strip page scripts and comments", () => {
  const result = extractArticle(sample, new URL(articleUrl));
  assert.equal(result.title, "A small lamp");
  assert.deepEqual(result.blocks.map(({ kind, text }) => [kind, text]), [
    ["paragraph", "The path & its steps are clearly visible."],
    ["heading", "Lighting"],
    ["quote", "Start with a small light."],
  ]);
});

test("validate a redirect before retrieving its destination", async () => {
  let requests = 0;
  await assert.rejects(() => fetchArticle(articleUrl, {
    fetcher: async () => {
      requests++;
      return new Response("", { status: 302, headers: { Location: "https://example.org/" } });
    }
  }), { status: 422 });
  assert.equal(requests, 1);
});

test("send text to the fixed OpenAI API and consume complete assistant output", async () => {
  const value = await translateParagraph("A small lamp.", "zh-CN", {
    key: "fixture-key",
    model: "gpt-6-luna",
    fetcher: async (url, options) => {
      assert.equal(url, "https://api.openai.com/v1/responses");
      assert.equal(options.redirect, "error");
      assert.equal(options.headers.authorization, "Bearer fixture-key");
      const body = JSON.parse(options.body);
      assert.equal(body.input, "A small lamp.");
      assert.equal(body.store, false);
      assert.equal(body.reasoning.effort, "none");
      return Response.json({
        status: "completed",
        output: [{ type: "message", role: "assistant", content: [{ type: "output_text", text: "一盏小灯。" }] }]
      });
    }
  });
  assert.equal(value, "一盏小灯。");
});

test("the HTTP entry accepts an article request from its own origin only", async () => {
  const server = createReaderServer({
    publicOrigin: "https://reader.example.com",
    accessPassword: "a long fixture phrase only",
    fetcher: async (url) => {
      assert.equal(url.href, articleUrl);
      return new Response(sample, { headers: { "content-type": "text/html; charset=utf-8" } });
    }
  });
  server.listen(0, "127.0.0.1");
  await once(server, "listening");
  function post(origin, includePassword) {
    const headers = {
      origin, host: "reader.example.com", "content-type": "application/json"
    };
    if (includePassword) headers.authorization = "Basic " + Buffer.from("reader:a long fixture phrase only").toString("base64");
    return new Promise((resolve, reject) => {
      const connection = httpRequest({
        hostname: "127.0.0.1", port: server.address().port, path: "/api/article", method: "POST", headers
      }, async (response) => {
        try {
          const chunks = [];
          for await (const chunk of response) chunks.push(chunk);
          resolve(new Response(Buffer.concat(chunks), { status: response.statusCode }));
        } catch (error) {
          reject(error);
        }
      });
      connection.on("error", reject);
      connection.end(JSON.stringify({ url: articleUrl }));
    });
  }
  try {
    assert.equal((await post("https://reader.example.com", false)).status, 401);
    assert.equal((await post("https://elsewhere.example", true)).status, 403);
    const response = await post("https://reader.example.com", true);
    assert.equal(response.status, 200);
    assert.equal((await response.json()).title, "A small lamp");
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
});

test("the desktop entry serves shared post links and isolates settings by session", async () => {
  const localToken = "test-session-token";
  let settings = { key: "", model: "example-model" };
  const server = createReaderServer({ port: 0, localToken, translationSettings: () => settings });
  server.listen(0, "127.0.0.1");
  await once(server, "listening");
  const origin = "http://127.0.0.1:" + server.address().port;
  const headers = { "X-Reader-Session": localToken };
  try {
    const anonymous = await fetch(origin + "/api/status");
    assert.equal(anonymous.status, 403);
    await anonymous.body.cancel();
    const shared = await fetch(origin + "/?post=" + encodeURIComponent(articleUrl), { headers });
    assert.equal(shared.status, 200);
    assert.match(await shared.text(), /<title>LessWrong/);
    for (const asset of ["reader.js", "languages.mjs", "labels.mjs"]) {
      const script = await fetch(origin + "/" + asset, { headers });
      assert.equal(script.status, 200);
      assert.match(script.headers.get("content-type"), /^text\/javascript/);
      await script.body.cancel();
    }
    assert.deepEqual(await (await fetch(origin + "/api/status", { headers })).json(), {
      translationEnabled: false, model: "example-model"
    });
    settings = { key: "fixture-key", model: "another-model" };
    assert.deepEqual(await (await fetch(origin + "/api/status", { headers })).json(), {
      translationEnabled: true, model: "another-model"
    });
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
});
