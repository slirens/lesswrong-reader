// Browser-only preview of the bundled Android UI, using a local fixture bridge.
const { readFile } = require("node:fs/promises");
const { createServer } = require("node:http");
const path = require("node:path");

const folder = path.join(__dirname, "../app/src/main/assets");
const contentTypes = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".ttf": "font/ttf"
};
const server = createServer(async (request, response) => {
  const pathname = new URL(request.url, "http://localhost").pathname;
  try {
    if (pathname === "/favicon.ico") {
      response.writeHead(204).end();
      return;
    }
    if (pathname === "/fixture.js") {
      response.writeHead(200, { "Content-Type": contentTypes[".js"] });
      response.end(await readFile(path.join(__dirname, "fixture.js")));
      return;
    }
    const file = pathname === "/" ? "index.html" : pathname.slice(1);
    if (!/^(index\.html|demo\.js|reader\.js|reader\.css|reading\/e_style\/(?:(?:tokens|reader|reading-patch)\.css|shell\.js)|fonts\/[\w.-]+\.ttf)$/.test(file)) {
      response.writeHead(404).end();
      return;
    }
    const data = await readFile(path.join(folder, file));
    const body = file === "index.html"
      ? data.toString("utf-8").replace('<script defer src="reader.js">', '<script defer src="fixture.js"></script><script defer src="reader.js">')
      : data;
    response.writeHead(200, { "Content-Type": contentTypes[path.extname(file)] });
    response.end(body);
  } catch {
    if (!response.headersSent) response.writeHead(500);
    response.end();
  }
});
server.listen(7333, "127.0.0.1", () => console.log("Reader layout preview at http://127.0.0.1:7333/"));
