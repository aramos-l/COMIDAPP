#!/usr/bin/env bash
# Pin the two runtimes used by Robolectric 4.14.1 (test API 28 and target API 35).
set -euo pipefail
mkdir -p "$ROBOLECTRIC_JARS"
fetch_runtime() {
  local version=$1 checksum=$2
  local name="android-all-instrumented-$version.jar"
  local path="org/robolectric/android-all-instrumented/$version/$name"
  local target="$ROBOLECTRIC_JARS/$name"
  if [[ ! -s "$target" ]]; then
    for repo in https://maven-central.storage-download.googleapis.com/maven2 https://repo.maven.apache.org/maven2 https://repo1.maven.org/maven2; do
      if curl -fsSL --max-time 120 "$repo/$path" -o "$target"; then
        break
      fi
    done
  fi
  printf '%s  %s\n' "$checksum" "$target" | sha512sum -c -
}
fetch_runtime 9-robolectric-4913185-2-i7 24687b9ea919eb20f5e27e47274f2aa711e98eb332d4769d34044a3b4952a71393831d0a3f61ba726dc8fe220673a76138c11a0716f304999e5b029146fe88eb
fetch_runtime 15-robolectric-12650502-i7 87bdd0341838f5f630e1ff412ab29cb2f06e0f8cb7751f14679d11b4ee6084873001f8f6a8581ae6e139fa7c9a654b632412827430f984ebecc3c2588674f7e7
