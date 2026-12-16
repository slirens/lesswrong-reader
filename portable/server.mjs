import { createHash, timingSafeEqual } from "node:crypto";
import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import { pathToFileURL } from "node:url";
import { fetchArticle, ReaderError, translateParagraph } from "./reader.mjs";

const assets = new Map([
  ["/", ["index.html", "text/html; charset=utf-8"]],
  ["/reader.css", ["reader.css", "text/css; charset=utf-8"]],
  ["/languages.mjs", ["languages.mjs", "text/javascript; charset=utf-8"]],
  ["/labels.mjs", ["labels.mjs", "text/javascript; charset=utf-8"]],
  ["/reader.js", ["reader.js", "text/javascript; charset=utf-8"]]
]);

function send(response, status, content, type = "application/json; charset=utf-8") {
  const body = typeof content === "string" || Buffer.isBuffer(content) ? content : JSON.stringify(content);
  response.writeHead(status, {
    "content-type": type,
    "cache-control": "no-store",
    "x-content-type-options": "nosniff",
    "referrer-policy": "no-referrer",
    "content-security-policy": "default-src 'none'; style-src 'self'; script-src 'self'; connect-src 'self'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'",
    "x-frame-options": "DENY"
  });
  response.end(body);
}

async function readJson(request) {
  if (!/^application\/json\b/i.test(request.headers["content-type"] || "")) {
    throw new ReaderError(415, "请使用阅读器表单提交。");
  }
  const chunks = [];
  let bytes = 0;
  for await (const chunk of request.iterator({ destroyOnReturn: false })) {
    bytes += chunk.length;
    if (bytes > 42_000) throw new ReaderError(413, "请求内容过长。");
    chunks.push(chunk);
  }
  try {
    const result = JSON.parse(Buffer.concat(chunks, bytes).toString("utf8"));
    if (result && typeof result === "object" && !Array.isArray(result)) return result;
  } catch {
    // Treat malformed JSON like other invalid form values.
  }
  throw new ReaderError(400, "请求格式无效。");
}

const hash = (value) => createHash("sha256").update(value).digest();

function authorize(request, expectedHash) {
  const token = request.headers.authorization;
  if (!token?.startsWith("Basic ")) return false;
  return timingSafeEqual(hash(Buffer.from(token.slice(6), "base64")), expectedHash);
}

export function createReaderServer({
  port = 8733, publicOrigin, accessPassword, localToken, key, model = "gpt-6-luna",
  translationSettings = () => ({ key, model }), fetcher = fetch
} = {}) {
  let origins = ["http://127.0.0.1:" + port, "http://localhost:" + port];
  if (publicOrigin) {
    const parsed = new URL(publicOrigin);
    if (parsed.origin !== publicOrigin || parsed.protocol !== "https:" || !accessPassword || accessPassword.length < 16) {
      throw new Error("READER_PUBLIC_ORIGIN requires a bare HTTPS origin and a password of at least 16 characters.");
    }
    origins = [parsed.origin];
  }
  const allowed = new Map(origins.map((origin) => [new URL(origin).host, origin]));
  const passwordHash = accessPassword ? hash("reader:" + accessPassword) : null;
  const localTokenHash = localToken ? hash(localToken) : null;
  let translations = 0;
  const server = createServer(async (request, response) => {
    let timeout;
    try {
      const boundPort = port === 0 && !publicOrigin ? server.address()?.port : null;
      const localHost = boundPort ? "127.0.0.1:" + boundPort : null;
      const origin = request.headers.host === localHost ? "http://" + localHost : allowed.get(request.headers.host);
      if (!origin) throw new ReaderError(403, "此地址未获准访问阅读器。");
      if (localTokenHash &&
          !timingSafeEqual(hash(request.headers["x-reader-session"] || ""), localTokenHash)) {
        throw new ReaderError(403, "此请求未获当前阅读器授权。");
      }
      if (passwordHash && !authorize(request, passwordHash)) {
        response.setHeader("www-authenticate", 'Basic realm="LessWrong Reader", charset="UTF-8"');
        throw new ReaderError(401, "请使用自托管阅读器的访问密码登录。");
      }
      const asset = assets.get(request.url.split("?", 1)[0]);
      if (request.method === "GET" && asset) {
        const [name, mime] = asset;
        return send(response, 200, await readFile(new URL("./" + name, import.meta.url)), mime);
      }
      if (request.method === "GET" && request.url === "/api/status") {
        const settings = translationSettings();
        return send(response, 200, { translationEnabled: Boolean(settings.key), model: settings.model });
      }
      if (request.method !== "POST" || !["/api/article", "/api/translate"].includes(request.url)) {
        throw new ReaderError(404, "页面不存在。");
      }
      if (request.headers.origin !== origin || request.headers["sec-fetch-site"] === "cross-site") {
        throw new ReaderError(403, "请从当前阅读器页面发起请求。");
      }
      const controller = new AbortController();
      timeout = setTimeout(() => controller.abort(), 45_000);
      response.on("close", () => controller.abort());
      const data = await readJson(request);
      if (request.url === "/api/article") {
        const article = await fetchArticle(data.url, { signal: controller.signal, fetcher });
        return send(response, 200, article);
      }
      if (translations >= 4) throw new ReaderError(429, "翻译队列繁忙，请稍后重试。");
      translations++;
      try {
        const translation = await translateParagraph(data.text, data.language, {
          signal: controller.signal, fetcher, ...translationSettings()
        });
        return send(response, 200, { translation });
      } finally {
        translations--;
      }
    } catch (error) {
      if (!response.destroyed && !response.headersSent) {
        const timeoutError = error.name === "TimeoutError" || error.name === "AbortError";
        const status = error instanceof ReaderError ? error.status : timeoutError ? 504 : 502;
        const message = error instanceof ReaderError ? error.message :
          timeoutError ? "等待服务响应超时。" : "请求未完成，请检查网络后重试。";
        send(response, status, { error: message });
      }
    } finally {
      clearTimeout(timeout);
    }
  });
  server.requestTimeout = 20_000;
  server.headersTimeout = 10_000;
  return server;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const port = Number(process.env.READER_PORT || 8733);
  if (!Number.isInteger(port) || port < 1024 || port > 65_535) throw new Error("Invalid READER_PORT.");
  const publicOrigin = process.env.READER_PUBLIC_ORIGIN;
  const server = createReaderServer({
    port, publicOrigin,
    accessPassword: process.env.READER_ACCESS_PASSWORD,
    key: process.env.OPENAI_API_KEY?.trim(),
    model: process.env.READER_OPENAI_MODEL || "gpt-6-luna"
  });
  server.listen(port, "127.0.0.1", () => {
    console.log("LessWrong Reader Web listening on http://127.0.0.1:" + port);
  });
}
