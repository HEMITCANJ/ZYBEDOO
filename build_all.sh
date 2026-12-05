#!/usr/bin/env bash
# Z-BEDOO 一键构建：JDK21 + Android SDK 36 + Gradle 8.14.6
# 用法: bash build_all.sh        # 环境准备 + 编译
#       bash build_all.sh setup  # 仅环境准备
set -u

PROXY_HOST=127.0.0.1
PROXY_PORT=18080
export http_proxy=http://$PROXY_HOST:$PROXY_PORT
export https_proxy=http://$PROXY_HOST:$PROXY_PORT

JDK_DIR=/opt/jdk21
SDK_DIR=/opt/android-sdk
GRADLE_DIR=/opt/gradle-8.14.6
APK_OUT=/workspace/Z-BEDOO-v0.0.1beta2-debug.apk
LOG=/tmp/build_log.txt
STATUS=/tmp/build_status.txt

exec >>"$LOG" 2>&1
echo "===== $(date '+%F %T') build_all start (mode=${1:-all}) ====="
echo running > "$STATUS"

setup_env() {
    if [ ! -x "$JDK_DIR/bin/java" ]; then
        echo "[env] 下载 JDK 21 ..."
        curl -fL --retry 3 -o /tmp/jdk21.tar.gz \
            "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse" || return 1
        mkdir -p "$JDK_DIR"
        tar -xzf /tmp/jdk21.tar.gz -C "$JDK_DIR" --strip-components=1 || return 1
    fi
    echo "[env] JDK OK: $("$JDK_DIR/bin/java" -version 2>&1 | head -1)"

    if [ ! -x "$GRADLE_DIR/bin/gradle" ]; then
        echo "[env] 下载 Gradle 8.14.6 ..."
        curl -fL --retry 3 -o /tmp/gradle.zip \
            "https://services.gradle.org/distributions/gradle-8.14.6-bin.zip" || return 1
        unzip -q -o /tmp/gradle.zip -d /opt || return 1
    fi
    echo "[env] Gradle OK: $("$GRADLE_DIR/bin/gradle" --version 2>/dev/null | grep '^Gradle' || echo 8.14.6)"

    if [ ! -x "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" ]; then
        echo "[env] 下载 cmdline-tools ..."
        curl -fL --retry 3 -o /tmp/cmdline-tools.zip \
            "https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip" || return 1
        mkdir -p "$SDK_DIR/cmdline-tools"
        unzip -q -o /tmp/cmdline-tools.zip -d "$SDK_DIR/cmdline-tools" || return 1
        rm -rf "$SDK_DIR/cmdline-tools/latest"
        mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest" || return 1
    fi

    export JAVA_HOME="$JDK_DIR"
    yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --licenses > /dev/null 2>&1
    echo "[env] 安装 platform-tools / platforms;android-37 / build-tools;37.0.0 ..."
    "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" \
        "platform-tools" "platforms;android-37" "build-tools;37.0.0" || return 1

    # 新版仓库提供点版本平台（android-37.0 等），AGP 需要经典 android-37 布局
    if [ -d "$SDK_DIR/platforms/android-37.0" ]; then
        rm -rf "$SDK_DIR/platforms/android-37"
        mv "$SDK_DIR/platforms/android-37.0" "$SDK_DIR/platforms/android-37"
    fi
    P="$SDK_DIR/platforms/android-37"
    if [ -f "$P/package.xml" ]; then
        sed -i 's#path="platforms;android-37.0"#path="platforms;android-37"#;
                s#<api-level>37.0</api-level>#<api-level>37</api-level>#;
                /<codename><\/codename>/d;
                s#Android SDK Platform 37.0#Android SDK Platform 37#' "$P/package.xml"
    fi
    if [ -f "$P/source.properties" ]; then
        sed -i '/^AndroidVersion.CodeName=/d;
                /^AndroidVersion.PreviewSdkInt=/d;
                /^AndroidVersion.BetaVersion=/d;
                s/^AndroidVersion.ApiLevel=.*/AndroidVersion.ApiLevel=37/' "$P/source.properties"
    fi
    echo "[env] 环境准备完成"
    return 0
}

build_apk() {
    export JAVA_HOME="$JDK_DIR"
    export ANDROID_HOME="$SDK_DIR"
    export ANDROID_SDK_ROOT="$SDK_DIR"
    cd /workspace || return 1
    echo "[build] gradle assembleDebug ..."
    "$GRADLE_DIR/bin/gradle" --no-daemon --max-workers=2 \
        -Dkotlin.compiler.execution.strategy=in-process \
        -Dorg.gradle.jvmargs="-Xmx1536m -XX:MaxMetaspaceSize=384m" \
        -Dhttp.proxyHost=$PROXY_HOST -Dhttp.proxyPort=$PROXY_PORT \
        -Dhttps.proxyHost=$PROXY_HOST -Dhttps.proxyPort=$PROXY_PORT \
        -p /workspace assembleDebug
    local rc=$?
    if [ $rc -eq 0 ] && [ -f /workspace/app/build/outputs/apk/debug/app-debug.apk ]; then
        cp /workspace/app/build/outputs/apk/debug/app-debug.apk "$APK_OUT"
        echo "[build] 成功 -> $APK_OUT"
        echo success > "$STATUS"
        return 0
    fi
    echo "[build] 失败 rc=$rc"
    echo failed > "$STATUS"
    return 1
}

if ! setup_env; then
    echo "[env] 环境准备失败"
    echo env_failed > "$STATUS"
    exit 1
fi

if [ "${1:-}" = "setup" ]; then
    echo setup_done > "$STATUS"
    echo "[env] 仅环境准备模式完成"
    exit 0
fi

build_apk
echo "===== $(date '+%F %T') build_all end ====="
