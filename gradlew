#!/usr/bin/env sh
# Lightweight Gradle bootstrap for this repository. Uses an installed Gradle when
# available; otherwise downloads the pinned Gradle distribution into GRADLE_USER_HOME.
set -eu
VERSION="8.10.2"
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
GH="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST="$GH/e80-bootstrap/gradle-$VERSION"
BIN="$DIST/bin/gradle"
if [ ! -x "$BIN" ]; then
  mkdir -p "$GH/e80-bootstrap"
  ZIP="$GH/e80-bootstrap/gradle-$VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then curl -fL "$URL" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then wget -O "$ZIP" "$URL"
  else echo "Install curl or wget to download Gradle $VERSION." >&2; exit 1; fi
  command -v unzip >/dev/null 2>&1 || { echo "Install unzip to extract Gradle." >&2; exit 1; }
  unzip -q -o "$ZIP" -d "$GH/e80-bootstrap"
fi
exec "$BIN" "$@"
