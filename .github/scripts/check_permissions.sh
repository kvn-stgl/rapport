#!/usr/bin/env bash
# Fails when a built APK asks for a permission the app must never have (AGENTS.md, Privacy).
# Reads the APK itself, so permissions that a library adds through manifest merging count too.
# Usage: check_permissions.sh <apk>...
set -euo pipefail

forbidden=(android.permission.INTERNET)

build_tools="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"
status=0
for apk in "$@"; do
  permissions="$("$build_tools/aapt2" dump permissions "$apk")"
  for p in "${forbidden[@]}"; do
    if grep -qF "name='$p'" <<<"$permissions"; then
      echo "::error::$apk requests $p; find the library that adds it (merged manifest report) and remove it"
      status=1
    fi
  done
  echo "Permissions of $apk:"
  echo "$permissions"
done
exit $status
