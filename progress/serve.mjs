import { createServer } from "node:http";
import { readFile, stat } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";

const currentDirectory = path.dirname(fileURLToPath(import.meta.url));
const rootDirectory = path.resolve(currentDirectory, "..");
const port = Number(process.env.PORT || 4173);

const contentTypes = {
  ".css": "text/css; charset=utf-8",
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".md": "text/markdown; charset=utf-8",
  ".svg": "image/svg+xml"
};

const server = createServer(async (request, response) => {
  try {
    const requestUrl = new URL(request.url || "/", `http://${request.headers.host || "127.0.0.1"}`);

    if (requestUrl.pathname === "/") {
      response.writeHead(302, { Location: "/progress/" });
      response.end();
      return;
    }

    const relativePath = decodeURIComponent(requestUrl.pathname).replace(/^\/+/, "");
    let filePath = path.resolve(rootDirectory, relativePath);

    if (!filePath.startsWith(rootDirectory + path.sep) && filePath !== rootDirectory) {
      response.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
      response.end("Forbidden");
      return;
    }

    const fileStats = await stat(filePath);

    if (fileStats.isDirectory()) {
      filePath = path.join(filePath, "index.html");
    }

    const content = await readFile(filePath);
    const extension = path.extname(filePath).toLowerCase();

    response.writeHead(200, {
      "Cache-Control": "no-store",
      "Content-Type": contentTypes[extension] || "application/octet-stream"
    });
    response.end(content);
  } catch (error) {
    const statusCode = error && error.code === "ENOENT" ? 404 : 500;
    response.writeHead(statusCode, { "Content-Type": "text/plain; charset=utf-8" });
    response.end(statusCode === 404 ? "Not Found" : "Internal Server Error");
  }
});

server.listen(port, "127.0.0.1", () => {
  console.log(`Progress dashboard: http://127.0.0.1:${port}/progress/`);
});
