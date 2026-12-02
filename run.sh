#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if ! command -v java >/dev/null 2>&1; then
    echo "Error: Java is required (JDK 17+)." >&2
    exit 1
fi

if ! command -v mvn >/dev/null 2>&1; then
    echo "Error: Maven 3.8+ is required." >&2
    exit 1
fi

java_version=$(java -version 2>&1 | awk -F '"' '/version/ { print $2; exit }')
java_major=${java_version%%.*}
if [[ "$java_major" == "1" ]]; then
    java_major=$(printf '%s' "$java_version" | cut -d. -f2)
fi
if [[ -z "$java_major" || "$java_major" -lt 17 ]]; then
    echo "Error: JDK 17+ is required; found ${java_version:-unknown}." >&2
    exit 1
fi

exec mvn -q compile exec:java -Dexec.args="$*"
