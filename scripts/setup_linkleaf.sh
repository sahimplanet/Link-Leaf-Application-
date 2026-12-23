#!/usr/bin/env bash
set -euo pipefail

# LinkLeaf Android + Backend Setup Script
# Integrated Backend Repo: https://github.com/sahimplanet/Linkleaf
#
# Usage:
#   ./scripts/setup_linkleaf.sh
#   ./scripts/setup_linkleaf.sh --clone-backend ./linkleaf-backend

BACKEND_REPO="https://github.com/sahimplanet/Linkleaf.git"

echo "==> Checking Android environment..."
if [ -z "${ANDROID_SDK_ROOT:-}" ] && [ -z "${ANDROID_HOME:-}" ]; then
  echo "Warning: ANDROID_SDK_ROOT / ANDROID_HOME is not set."
fi

echo "==> Checking .env configuration..."
if [ ! -f ".env" ]; then
  cp .env.example .env
  echo "Created .env from .env.example — fill in NEXT_PUBLIC_SUPABASE_URL, NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY, and NEXT_PUBLIC_SITE_URL (or configure them in the AI Studio Secrets panel)."
else
  echo "Found existing .env file."
fi

if [ "${1:-}" = "--clone-backend" ]; then
  TARGET_DIR="${2:-./linkleaf-backend}"
  echo "==> Cloning ${BACKEND_REPO} into ${TARGET_DIR}..."
  if [ -d "${TARGET_DIR}" ]; then
    echo "Directory ${TARGET_DIR} already exists; skipping clone."
  else
    git clone "${BACKEND_REPO}" "${TARGET_DIR}"
  fi
  if command -v npm >/dev/null 2>&1; then
    echo "==> Installing Next.js backend dependencies..."
    (cd "${TARGET_DIR}" && npm install)
    echo "==> Remember to apply Supabase SQL migrations in order:"
    echo "    1. ${TARGET_DIR}/supabase/migrations/0001_initial_schema.sql"
    echo "    2. ${TARGET_DIR}/supabase/migrations/0002_extended_features.sql"
    echo "    3. ${TARGET_DIR}/supabase/migrations/0003_ceo_tags_and_tools.sql"
    echo "    4. ${TARGET_DIR}/supabase/migrations/0004_verification_applications.sql"
  else
    echo "npm not found; install Node.js 20+ to run the Next.js backend locally."
  fi
fi

echo "==> Building LinkLeaf Android debug APK..."
./gradlew :app:assembleDebug
echo "==> Done."
