import { spawn } from "node:child_process";
import { mkdtemp, rm, writeFile } from "node:fs/promises";
import os from "node:os";
import path from "node:path";

const edgePath =
  process.env.EDGE_PATH ||
  "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe";
const [width = 390, height = 844] = process.argv.slice(2).map(Number);
const port = 9300 + Math.floor(Math.random() * 500);
const profileDirectory = await mkdtemp(path.join(os.tmpdir(), "tje-dashboard-"));
const screenshotPath = path.resolve(`progress-dashboard-${width}.png`);

const edge = spawn(
  edgePath,
  [
    "--headless=new",
    "--disable-gpu",
    "--no-first-run",
    "--no-default-browser-check",
    `--remote-debugging-port=${port}`,
    `--user-data-dir=${profileDirectory}`,
    "about:blank"
  ],
  { stdio: ["ignore", "ignore", "pipe"] }
);

let socket;

try {
  const target = await waitForTarget(port);
  socket = new WebSocket(target.webSocketDebuggerUrl);
  await waitForSocket(socket);

  const pending = new Map();
  let messageId = 0;

  socket.addEventListener("message", (event) => {
    const message = JSON.parse(event.data);

    if (!message.id || !pending.has(message.id)) {
      return;
    }

    const { resolve, reject } = pending.get(message.id);
    pending.delete(message.id);

    if (message.error) {
      reject(new Error(message.error.message));
    } else {
      resolve(message.result);
    }
  });

  const send = (method, params = {}) =>
    new Promise((resolve, reject) => {
      const id = ++messageId;
      pending.set(id, { resolve, reject });
      socket.send(JSON.stringify({ id, method, params }));
    });

  await send("Page.enable");
  await send("Runtime.enable");
  await send("Emulation.setEmulatedMedia", {
    features: [{ name: "prefers-reduced-motion", value: "reduce" }]
  });
  await send("Emulation.setDeviceMetricsOverride", {
    width,
    height,
    deviceScaleFactor: 1,
    mobile: width < 600,
    screenWidth: width,
    screenHeight: height
  });
  await send("Page.navigate", { url: "http://127.0.0.1:4173/progress/" });

  const ready = await waitForDashboard(send);

  if (!ready) {
    throw new Error("Dashboard did not finish rendering");
  }

  const metricsResult = await send("Runtime.evaluate", {
    expression: `JSON.stringify((() => {
      const viewportWidth = document.documentElement.clientWidth;
      const overflowElements = Array.from(document.body.querySelectorAll("*"))
        .filter((element) => element.getBoundingClientRect().right > viewportWidth + 1)
        .map((element) => {
          const className = typeof element.className === "string"
            ? element.className.trim().replace(/\\s+/g, ".")
            : "";
          return className ? element.tagName.toLowerCase() + "." + className : element.tagName.toLowerCase();
        });
      return {
        innerWidth: window.innerWidth,
        innerHeight: window.innerHeight,
        clientWidth: viewportWidth,
        scrollWidth: document.documentElement.scrollWidth,
        ready: document.documentElement.dataset.progressReady,
        overflowElements: [...new Set(overflowElements)].slice(0, 20)
      };
    })())`,
    returnByValue: true
  });

  const metrics = JSON.parse(metricsResult.result.value);
  const screenshot = await send("Page.captureScreenshot", {
    format: "png",
    fromSurface: true,
    captureBeyondViewport: false
  });

  await writeFile(screenshotPath, Buffer.from(screenshot.data, "base64"));
  console.log(JSON.stringify({ ...metrics, screenshotPath }, null, 2));

  if (metrics.scrollWidth > metrics.clientWidth + 1) {
    process.exitCode = 1;
  }
} finally {
  if (socket && socket.readyState === WebSocket.OPEN) {
    socket.close();
  }

  edge.kill();
  await waitForExit(edge, 3000);

  for (let attempt = 0; attempt < 5; attempt += 1) {
    try {
      await rm(profileDirectory, { recursive: true, force: true });
      break;
    } catch (error) {
      if (attempt === 4) {
        console.warn(`Temporary profile cleanup skipped: ${error.code || error.message}`);
      } else {
        await delay(200);
      }
    }
  }
}

async function waitForTarget(debuggingPort) {
  const deadline = Date.now() + 10000;

  while (Date.now() < deadline) {
    try {
      const response = await fetch(`http://127.0.0.1:${debuggingPort}/json/list`);
      const targets = await response.json();
      const page = targets.find((target) => target.type === "page");

      if (page) {
        return page;
      }
    } catch {
      // Edge is still starting.
    }

    await delay(100);
  }

  throw new Error("Timed out waiting for Edge DevTools");
}

function waitForSocket(webSocket) {
  return new Promise((resolve, reject) => {
    webSocket.addEventListener("open", resolve, { once: true });
    webSocket.addEventListener("error", reject, { once: true });
  });
}

function waitForExit(childProcess, timeoutMilliseconds) {
  if (childProcess.exitCode !== null || childProcess.signalCode !== null) {
    return Promise.resolve();
  }

  return new Promise((resolve) => {
    const timeout = setTimeout(resolve, timeoutMilliseconds);
    childProcess.once("exit", () => {
      clearTimeout(timeout);
      resolve();
    });
  });
}

async function waitForDashboard(send) {
  const deadline = Date.now() + 10000;

  while (Date.now() < deadline) {
    const result = await send("Runtime.evaluate", {
      expression: "document.documentElement.dataset.progressReady || ''",
      returnByValue: true
    });

    if (result.result.value === "true") {
      return true;
    }

    if (result.result.value === "error") {
      return false;
    }

    await delay(100);
  }

  return false;
}

function delay(milliseconds) {
  return new Promise((resolve) => setTimeout(resolve, milliseconds));
}
