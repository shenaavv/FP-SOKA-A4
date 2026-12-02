#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "$0")" && pwd)"
PORT="${PORT:-8000}"

if ! command -v python3 >/dev/null 2>&1; then
    echo "Error: Python 3 is required to serve the dashboard." >&2
    exit 1
fi

if [[ ! "$PORT" =~ ^[0-9]+$ ]] || (( PORT < 1 || PORT > 65535 )); then
    echo "Error: PORT must be a number between 1 and 65535." >&2
    exit 1
fi

echo "Dashboard available at http://127.0.0.1:${PORT}/web/"
echo "Press Ctrl+C to stop the local server."
exec python3 -m http.server "$PORT" --bind 127.0.0.1 --directory "$ROOT_DIR"
