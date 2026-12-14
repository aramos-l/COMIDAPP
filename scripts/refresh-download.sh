#!/usr/bin/env bash
# Run only when publishing an intentionally updated personal APK.
set -euo pipefail
cd "$(dirname "$0")/.."
python3 scripts/build-personal-apk.py
mkdir -p downloads
cp app/build/outputs/apk/release/app-release.apk downloads/ComidApp.apk
(cd downloads && sha256sum ComidApp.apk > ComidApp.apk.sha256)
