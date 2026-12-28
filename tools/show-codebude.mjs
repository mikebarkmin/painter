// Shows Painter running in Codebude: loads the project, clicks through to gameplay, screenshots.
// Run from the codebude directory: node /path/to/this/script.mjs
// Needs playwright-core (available in codebude's node_modules).
import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { chromium } from "playwright-core";
import { serve } from "/home/mike/Sources/openpatch/codebude/playground/server.mjs";

const PAINTER = "/home/mike/Sources/painter";
const SHOTS = "/tmp/painter-codebude-shots";
fs.rmSync(SHOTS, { recursive: true, force: true });
fs.mkdirSync(SHOTS, { recursive: true });

// ---- Collect painter sources and assets ----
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

const assets = {};
for (const f of assetPaths) assets["assets/" + f] = assetBase + f.split("/").map(encodeURIComponent).join("/");

// ---- Start the Codebude server ----
const server = await serve(0, { "access-control-allow-origin": "*" });
const base = `http://127.0.0.1:${server.address().port}`;
console.log(`Codebude on ${base}`);

// ---- Launch the browser ----
const browser = await chromium.launch({
  headless: true,
  args: "--use-angle=vulkan --enable-features=Vulkan --ignore-gpu-blocklist --enable-gpu --autoplay-policy=no-user-gesture-required".split(" "),
});
const context = await browser.newContext({ viewport: { width: 1400, height: 900 }, locale: "en-US" });
const p = await context.newPage();
p.setDefaultTimeout(30000);
p.on("pageerror", e => console.log("PAGEERROR: " + e.message));

// Open the app shell (loads the compiler), then replace the body with our IDE
await p.goto(`${base}/app/`);
await p.waitForSelector("html[data-ready]", { timeout: 60000 });
console.log("Compiler ready");

await p.evaluate(async () => {
  await import("./standalone/codebude-ide.js");
  document.body.innerHTML = "";
  document.body.style.margin = "0";
  const ide = document.createElement("codebude-ide");
  ide.setAttribute("libraries", "scratch");
  ide.setAttribute("lang", "en");
  ide.setAttribute("layout", "page");
  ide.setAttribute("name", "Painter");
  ide.style.height = "100vh";
  document.body.append(ide);
});

// Load the painter project
console.log("Opening painter project...");
await p.evaluate(async ([files, assets]) => {
  const ide = document.querySelector("codebude-ide");
  ide.open({ files, assets, opened: ["painter/game/Main.java"] });
}, [files, assets]);

await p.waitForFunction(() => document.querySelector("codebude-ide")?.state?.ready, { timeout: 60000 });
console.log("IDE ready");

// Run the game
console.log("Running...");
await p.evaluate(() => document.querySelector("codebude-ide").run());

// Wait for the stage canvas
console.log("Waiting for the game stage...");
const canvas = p.locator("#stage canvas");
await canvas.waitFor({ timeout: 120000 });
console.log("Stage is up!");
await p.waitForTimeout(3000);

const shot = async name => {
  await p.screenshot({ path: path.join(SHOTS, name) });
  console.log("  shot: " + name);
};

// Click at game coordinates (0-960, 0-540) mapped to canvas position
async function clickGame(gx, gy) {
  const b = await canvas.boundingBox();
  await canvas.click({ position: { x: (gx / 960) * b.width, y: (gy / 540) * b.height } });
}

// ---- Title screen ----
await shot("01-title.png");

// Focus the canvas, then click "New run" at game (480, 334) — TitleStage: Button(0, -64, 280, 62)
await canvas.click();
await p.waitForTimeout(500);
console.log("Clicking New run...");
await clickGame(480, 334);
await p.waitForTimeout(2000);
await shot("02-character-select.png");

// ---- Character selection: "Start painting" at game (826, 507) — CharacterStage: Button(346, -237, 220, 44)
console.log("Clicking Start painting...");
await clickGame(826, 507);
await p.waitForTimeout(3000);
await shot("03-arena.png");

// ---- Arena: paint ----
console.log("Painting...");
let b = await canvas.boundingBox();
await p.mouse.move(b.x + (200 / 960) * b.width, b.y + (200 / 540) * b.height);
await p.mouse.down();
for (let i = 0; i <= 25; i++) {
  const gx = 200 + i * 20, gy = 270 + Math.sin(i * 0.4) * 100;
  await p.mouse.move(b.x + (gx / 960) * b.width, b.y + (gy / 540) * b.height);
  await p.waitForTimeout(40);
}
await p.mouse.up();
await p.waitForTimeout(500);
await shot("04-painting.png");

// Paint more with keyboard movement
await p.keyboard.down("d");
b = await canvas.boundingBox();
await p.mouse.move(b.x + (400 / 960) * b.width, b.y + (350 / 540) * b.height);
await p.mouse.down();
for (let i = 0; i <= 20; i++) {
  const gx = 400 + i * 15, gy = 350 - Math.cos(i * 0.3) * 80;
  await p.mouse.move(b.x + (gx / 960) * b.width, b.y + (gy / 540) * b.height);
  await p.waitForTimeout(30);
}
await p.mouse.up();
await p.keyboard.up("d");
await p.waitForTimeout(500);
await shot("05-painting-walking.png");

// Paint a third stroke with a different colour (press E to switch)
await p.keyboard.press("e");
await p.waitForTimeout(300);
b = await canvas.boundingBox();
await p.mouse.move(b.x + (300 / 960) * b.width, b.y + (150 / 540) * b.height);
await p.mouse.down();
for (let i = 0; i <= 20; i++) {
  const gx = 300 + i * 18, gy = 150 + Math.sin(i * 0.5) * 60;
  await p.mouse.move(b.x + (gx / 960) * b.width, b.y + (gy / 540) * b.height);
  await p.waitForTimeout(30);
}
await p.mouse.up();
await p.waitForTimeout(500);
await shot("06-second-colour.png");

// Report state
const state = await p.evaluate(() => {
  const s = document.querySelector("codebude-ide").state;
  return { ready: s.ready, busy: s.busy, running: s.running, errors: s.errors, status: s.status, console: s.console.slice(0, 800) };
});
console.log("\nState:", JSON.stringify(state, null, 2));
console.log(`\nScreenshots in ${SHOTS}/`);

await browser.close();
assetServer.close();
server.close();
