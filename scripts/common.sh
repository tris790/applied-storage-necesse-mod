#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NECESSE_JAVA_HOME="${NECESSE_JAVA_HOME:-/home/fbi/.local/share/Steam/steamapps/common/Necesse/jre}"

export JAVA_HOME="${JAVA_HOME:-$NECESSE_JAVA_HOME}"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$ROOT_DIR/.gradle-home}"

cd "$ROOT_DIR"
