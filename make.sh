#!/usr/bin/env bash
# Starts the Quarkus API and the React UI together.
# Usage: ./make.sh            (Ctrl+C stops both)
#        ./make.sh test       (runs backend tests)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
MVN="$ROOT/api/mvnw"

# --- prerequisite checks -------------------------------------------------
if ! command -v java >/dev/null 2>&1; then
  echo "Java not found. Install JDK 21 or newer." >&2
  exit 1
fi
JAVA_MAJOR="$(java -version 2>&1 | awk -F'"' '/version/ {split($2, v, "."); print v[1]; exit}')"
if [ "${JAVA_MAJOR:-0}" -lt 21 ]; then
  echo "Java $JAVA_MAJOR found, but JDK 21 or newer is required." >&2
  exit 1
fi
if ! command -v npm >/dev/null 2>&1; then
  echo "npm not found. Install Node.js 20 or newer." >&2
  exit 1
fi
chmod +x "$MVN" 2>/dev/null || true

# --- test mode -------------------------------------------------------------
if [ "${1:-}" = "test" ]; then
  cd "$ROOT/api" && "$MVN" -q test
  exit $?
fi

# --- run both --------------------------------------------------------------
cleanup() {
  echo "Stopping..."
  kill 0 2>/dev/null || true
}
trap cleanup INT TERM EXIT

echo "Starting API (Quarkus dev mode)..."
(cd "$ROOT/api" && "$MVN" -q quarkus:dev -Dquarkus.console.enabled=false) &

echo "Starting UI (Vite). Open the \"Local:\" URL that Vite prints below (usually http://localhost:5173)."
(
  cd "$ROOT/ui"
  [ -d node_modules ] || npm install
  npm run dev
) &

wait
