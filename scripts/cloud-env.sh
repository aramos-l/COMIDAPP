# Source from the repository root in the Codex cloud environment.
export JAVA_HOME=/workspace/toolchains/jdk
export ANDROID_HOME=/workspace/toolchains/android-sdk
export GRADLE_USER_HOME=/workspace/toolchains/gradle-cache
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
# Java does not automatically honor HTTP(S)_PROXY. Keep the platform CA verification.
if [ -n "${HTTPS_PROXY:-}" ]; then
    comidapp_proxy_host=$(python3 -c 'import os,urllib.parse; print(urllib.parse.urlsplit(os.environ["HTTPS_PROXY"]).hostname)')
    comidapp_proxy_port=$(python3 -c 'import os,urllib.parse; print(urllib.parse.urlsplit(os.environ["HTTPS_PROXY"]).port or 80)')
    export GRADLE_OPTS="${GRADLE_OPTS:-} -Dhttps.proxyHost=$comidapp_proxy_host -Dhttps.proxyPort=$comidapp_proxy_port -Dhttp.proxyHost=$comidapp_proxy_host -Dhttp.proxyPort=$comidapp_proxy_port -Dhttp.nonProxyHosts=localhost|127.* -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts"
fi

export ANDROID_USER_HOME=/workspace/toolchains/android-user
mkdir -p "$ANDROID_USER_HOME" /workspace/toolchains/java-home
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} ${GRADLE_OPTS:-} -Duser.home=/workspace/toolchains/java-home"
