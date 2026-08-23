#!/bin/sh
# Lightweight Gradle launcher for environments where Gradle is provisioned by CI.
# GitHub Actions workflow installs Gradle before invoking this script.
set -e
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
echo "Gradle bulunamadi. GitHub Actions'ta gradle/actions/setup-gradle adimi calismali." >&2
exit 1
