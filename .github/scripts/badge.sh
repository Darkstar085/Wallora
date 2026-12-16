#!/usr/bin/env bash
set -euo pipefail

releases_url="https://api.github.com/repos/Darkstar085/Wallora/releases?per_page=100"

auth_header=()
if [[ -n "${GITHUB_TOKEN:-}" ]]; then
  auth_header=(-H "Authorization: Bearer $GITHUB_TOKEN")
fi

curl --fail --silent --show-error \
  -H "Accept: application/vnd.github+json" \
  -H "X-GitHub-Api-Version: 2022-11-28" \
  "${auth_header[@]}" \
  "$releases_url" \
  -o /tmp/wallora-releases.json

total=$(
  jq '[.[].assets[]? | select(.name | endswith(".apk")) | .download_count] | add // 0' \
    /tmp/wallora-releases.json
)

kotlin_version=$(
  sed -nE 's/.*id\("org\.jetbrains\.kotlin\.plugin\.compose"\)\s+version\s+"([^"]+)".*/\1/p' build.gradle.kts | head -n 1
)

if [[ ! "$kotlin_version" =~ ^[0-9]+(\.[0-9]+){1,3}([.-][A-Za-z0-9.-]+)?$ ]]; then
  echo "Could not read a valid Kotlin version from build.gradle.kts" >&2
  exit 1
fi

mkdir -p .github/badges

jq -n --arg version "$kotlin_version" '{
  schemaVersion: 1,
  label: "Kotlin",
  message: $version,
  color: "7F52FF"
}' > .github/badges/kotlin.json

jq -n --arg total "$total" '{
  schemaVersion: 1,
  label: "APK Downloads",
  message: $total,
  color: "00ACC1"
}' > .github/badges/downloads.json
