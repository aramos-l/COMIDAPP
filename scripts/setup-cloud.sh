#!/usr/bin/env bash
set -euo pipefail
TOOLS=/workspace/toolchains
mkdir -p "$TOOLS/downloads"
cd "$TOOLS/downloads"
JDK=OpenJDK21U-jdk_x64_linux_hotspot_21.0.9_10.tar.gz
BASE=https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.9%2B10
if [ ! -x "$TOOLS/jdk/bin/javac" ]; then
  curl -fL --retry 3 "$BASE/$JDK" -o "$JDK"
  curl -fL --retry 3 "$BASE/$JDK.sha256.txt" -o "$JDK.sha256.txt"
  sha256sum -c "$JDK.sha256.txt"
  mkdir -p "$TOOLS/jdk"
  tar -xzf "$JDK" -C "$TOOLS/jdk" --strip-components=1
fi
export JAVA_HOME="$TOOLS/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
if [ ! -x "$TOOLS/gradle-8.13/bin/gradle" ]; then
  curl -fL --retry 3 https://downloads.gradle.org/distributions/gradle-8.13-bin.zip -o gradle-8.13-bin.zip
  curl -fL --retry 3 https://downloads.gradle.org/distributions/gradle-8.13-bin.zip.sha256 -o gradle.sha256
  printf '%s  gradle-8.13-bin.zip\n' "$(cat gradle.sha256)" | sha256sum -c -
  unzip -q gradle-8.13-bin.zip -d "$TOOLS"
fi
export ANDROID_HOME="$TOOLS/android-sdk"
export ANDROID_USER_HOME="$TOOLS/android-user"
mkdir -p "$ANDROID_USER_HOME" "$TOOLS/java-home"
if [ ! -x "$ANDROID_HOME/cmdline-tools/13.0/bin/sdkmanager" ]; then
  curl -fL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-11479570_latest.zip -o android-tools.zip
  echo '2e1a11866ce7146dee1456152ff64d6c8158b2c0  android-tools.zip' | sha1sum -c -
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  unzip -q android-tools.zip -d "$ANDROID_HOME/cmdline-tools"
  mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/13.0"
fi
# Use the platform CA trust and inherited proxy for Java clients.
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts -Duser.home=$TOOLS/java-home"
proxy_args=()
if [ -n "${HTTPS_PROXY:-}" ]; then
  proxy_host=$(python3 -c 'import os,urllib.parse; print(urllib.parse.urlsplit(os.environ["HTTPS_PROXY"]).hostname)')
  proxy_port=$(python3 -c 'import os,urllib.parse; print(urllib.parse.urlsplit(os.environ["HTTPS_PROXY"]).port or 80)')
  proxy_args=(--proxy=http --proxy_host="$proxy_host" --proxy_port="$proxy_port")
fi
# sdkmanager verifies downloaded package checksums. Accept SDK licenses noninteractively.
set +o pipefail
yes | "$ANDROID_HOME/cmdline-tools/13.0/bin/sdkmanager" "${proxy_args[@]}" --licenses >/dev/null
license_status=${PIPESTATUS[1]}
set -o pipefail
[ "$license_status" -eq 0 ]
"$ANDROID_HOME/cmdline-tools/13.0/bin/sdkmanager" "${proxy_args[@]}" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
