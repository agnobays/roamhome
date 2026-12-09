/**
 * Spins up an isolated RoamHome backend (local profile + real data/) and Vite frontend,
 * executes the full Playwright browser UI E2E suite, and cleans up both servers.
 *
 * Usage:
 *   node scripts/run-playwright-e2e.mjs
 */

import { spawn, spawnSync } from "node:child_process";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.resolve(__dirname, "..");
const backendDir = path.join(rootDir, "backend");
const frontendDir = path.join(rootDir, "frontend");

const BACKEND_PORT = process.env.E2E_BACKEND_PORT || "18080";
const FRONTEND_PORT = process.env.E2E_FRONTEND_PORT || "15173";
const isWin = process.platform === "win32";

function killTree(proc) {
  if (!proc || proc.killed || !proc.pid) return;
  if (isWin) {
    spawnSync("taskkill", ["/PID", String(proc.pid), "/T", "/F"], { stdio: "ignore" });
  } else {
    try {
      process.kill(-proc.pid, "SIGKILL");
    } catch {
      try {
        proc.kill("SIGKILL");
      } catch {}
    }
  }
}

async function waitForUrl(url, label, timeoutMs = 90_000) {
  const started = Date.now();
  while (Date.now() - started < timeoutMs) {
    try {
      const res = await fetch(url);
      if (res.ok) {
        console.log(`[e2e] ${label} ready at ${url}`);
        return;
      }
    } catch {}
    await new Promise((r) => setTimeout(r, 1500));
  }
  throw new Error(`${label} did not become ready at ${url} within ${timeoutMs}ms`);
}

async function main() {
  console.log(`[e2e] Starting backend on port ${BACKEND_PORT} (local profile + real data/)...`);
  const backend = spawn(
    isWin ? "mvn.cmd" : "mvn",
    [
      "spring-boot:run",
      "-Dspring-boot.run.profiles=local",
      `-Dspring-boot.run.arguments=--server.port=${BACKEND_PORT}`,
    ],
    {
      cwd: backendDir,
      shell: isWin,
      detached: !isWin,
      stdio: "ignore",
      env: {
        ...process.env,
        ROAMHOME_CORS_ORIGINS: `http://localhost:${FRONTEND_PORT},http://localhost:5173`,
      },
    }
  );

  console.log(`[e2e] Starting Vite frontend on port ${FRONTEND_PORT}...`);
  const frontend = spawn(
    isWin ? "npx.cmd" : "npx",
    ["vite", "--port", FRONTEND_PORT, "--strictPort"],
    {
      cwd: frontendDir,
      shell: isWin,
      detached: !isWin,
      stdio: "ignore",
      env: {
        ...process.env,
        VITE_PROXY_TARGET: `http://localhost:${BACKEND_PORT}`,
      },
    }
  );

  let exitCode = 1;
  try {
    await waitForUrl(`http://localhost:${BACKEND_PORT}/actuator/health`, "Spring Boot Backend");
    await waitForUrl(`http://localhost:${FRONTEND_PORT}`, "Vite Frontend");

    console.log("[e2e] Running Playwright browser UI suite...");
    const result = spawnSync(
      isWin ? "npx.cmd" : "npx",
      ["playwright", "test", ...process.argv.slice(2)],
      {
        cwd: frontendDir,
        shell: isWin,
        stdio: "inherit",
        env: {
          ...process.env,
          PLAYWRIGHT_BASE_URL: `http://localhost:${FRONTEND_PORT}`,
        },
      }
    );
    exitCode = result.status ?? 1;
  } finally {
    console.log("[e2e] Shutting down E2E servers...");
    killTree(frontend);
    killTree(backend);
  }

  process.exit(exitCode);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
