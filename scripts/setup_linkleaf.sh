#!/usr/bin/env bash
set -euo pipefail

# LinkLeaf Android setup & build helper script.
# Optional: set LINKLEAF_API_BASE_URL before running to pre-configure the backend URL in BuildConfig.
# Example:
#   LINKLEAF_API_BASE_URL="https://your-server.example.com/" ./scripts/setup_linkleaf.sh

echo "Checking Android environment..."
if [ -z "${ANDROID_SDK_ROOT:-}" ] && [ -z "${ANDROID_HOME:-}" ]; then
  echo "Warning: ANDROID_SDK_ROOT / ANDROID_HOME is not set."
fi

if [ -n "${LINKLEAF_API_BASE_URL:-}" ]; then
  echo "Using LINKLEAF_API_BASE_URL=${LINKLEAF_API_BASE_URL}"
else
  echo "LINKLEAF_API_BASE_URL not set; users can configure the backend URL in-app (Sync tab)."
fi

echo "Building LinkLeaf debug APK..."
./gradlew :app:assembleDebug
echo "Done."
