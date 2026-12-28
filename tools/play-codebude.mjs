// Launches Painter in Codebude for interactive play.
// Serves the IDE + painter assets, opens a browser tab with the game ready to run.
// Run from the codebude directory: node ../painter/tools/play-codebude.mjs
import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { serve } from "/home/mike/Sources/openpatch/codebude/playground/server.mjs";

const PAINTER = "/home/mike/Sources/painter";

// ---- Collect painter sources ----
const walk = (dir, base = "") => fs.readdirSync(dir, { withFileTypes: true }).flatMap(e =>
  e.isDirectory() ? walk(path.join(dir, e.name), base + e.name + "/") : [base + e.name]);

const files = {};
for (const f of walk(path.join(PAINTER, "src"))) {
  if (f.endsWith(".java") || f.endsWith(".properties")) {
    files[f] = fs.readFileSync(path.join(PAINTER, "src", f), "utf8");
  }
}
console.log(`Loaded ${Object.keys(files).length} source files`);

const assetPaths = walk(path.join(PAINTER, "assets")).filter(f =>
  /\.(png|ogg|ttf|frag|txt)$/.test(f));
console.log(`Found ${assetPaths.length} asset files`);

// ---- Serve painter assets over HTTP (with CORS) ----
const MIME = { ".png": "image/png", ".ogg": "audio/ogg", ".ttf": "font/ttf", ".frag": "text/plain", ".txt": "text/plain" };
const assetServer = http.createServer((req, res) => {
  const rel = decodeURIComponent(new URL(req.url, "http://x").pathname).replace(/^\/+/, "");
  const file = path.join(PAINTER, "assets", rel);
  if (!file.startsWith(path.join(PAINTER, "assets") + path.sep) || !fs.existsSync(file)) {
    res.writeHead(404); res.end("not found"); return;
  }
  res.writeHead(200, {
    "content-type": MIME[path.extname(file)] ?? "application/octet-stream",
    "access-control-allow-origin": "*",
    "cache-control": "no-cache",
  });
  fs.createReadStream(file).pipe(res);
});
await new Promise(r => assetServer.listen(0, "127.0.0.1", r));
const assetBase = `http://127.0.0.1:${assetServer.address().port}/`;
console.log(`Assets on ${assetBase}`);

const assets = {};
for (const f of assetPaths) assets["assets/" + f] = assetBase + f.split("/").map(encodeURIComponent).join("/");

// ---- Start the Codebude server, plus a custom page that loads Painter ----
const server = await serve(0, { "access-control-allow-origin": "*" });
const ideBase = `http://127.0.0.1:${server.address().port}`;

// A page that loads the IDE and opens the painter project, then autoruns
const painterPage = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Painter — Codebude</title>
<style>
  body { margin: 0; height: 100vh; display: flex; flex-direction: column; }
  #bar { background: #1a7a4a; color: white; padding: 8px 16px; font: 14px system-ui; display: flex; align-items: center; gap: 12px; }
  #bar strong { font-size: 16px; }
  #bar span { opacity: 0.8; }
  codebude-ide { flex: 1; }
</style>
<script type="module" src="${ideBase}/ide/codebude-ide.js"></script>
</head>
<body>
<div id="bar">
  <strong>🎨 Painter</strong>
  <span>in Codebude</span>
  <span style="flex:1"></span>
  <span>Click ▶ Run to start · WASD to walk · mouse to paint · E/Q switch colour · Esc pause</span>
</div>
<codebude-ide id="ide" libraries="scratch" lang="en" layout="page" name="Painter"></codebude-ide>
<script type="module">
  const ide = document.getElementById("ide");
  const files = ${JSON.stringify(files)};
  const assets = ${JSON.stringify(assets)};
  // Wait for the element to upgrade, then open the project
  customElements.whenDefined("codebude-ide").then(() => {
    ide.open({ files, assets, opened: ["painter/game/Main.java"] });
  });
</script>
</body>
</html>`;

// Wrap the codebude server to also serve our page
const pageServer = http.createServer((req, res) => {
  const url = new URL(req.url, "http://x").pathname;
  if (url === "/" || url === "/painter") {
    res.writeHead(200, { "content-type": "text/html; charset=utf-8" });
    res.end(painterPage);
    return;
  }
  // Proxy everything else to the codebude server
  const proxy = http.request({
    host: "127.0.0.1",
    port: server.address().port,
    path: req.url,
    method: req.method,
    headers: { ...req.headers, host: `127.0.0.1:${server.address().port}` },
  }, proxyRes => {
    res.writeHead(proxyRes.statusCode, proxyRes.headers);
    proxyRes.pipe(res);
  });
  proxy.on("error", () => { res.writeHead(502); res.end("proxy error"); });
  req.pipe(proxy);
});

await new Promise(r => pageServer.listen(4180, "127.0.0.1", r));
const url = `http://127.0.0.1:4180/`;
console.log(`\n🎨 Painter in Codebude: ${url}`);
console.log(`   Assets: ${assetBase}`);
console.log(`\nPress Ctrl+C to stop.\n`);

// Open the browser
import { exec } from "node:child_process";
exec(`xdg-open ${url}`, () => {
  // Fallback: just print the URL
  console.log(`Open ${url} in your browser`);
});

// Keep running
process.on("SIGINT", () => {
  console.log("\nStopping...");
  pageServer.close();
  assetServer.close();
  server.close();
  process.exit(0);
});
