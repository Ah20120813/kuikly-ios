#!/bin/bash
# 电务管理 · iOS 一键构建并在模拟器运行
# 用法：在 Mac 上执行  bash run-ios.sh
set -euo pipefail

IOS_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$IOS_DIR/.." && pwd)"
BUNDLE_ID="com.example.kuiklylogin"

echo "==> [1/5] 环境检查"
if [[ "$(uname)" != "Darwin" ]]; then
  echo "错误：iOS 原生编译必须在 macOS + Xcode 环境下执行，当前为 $(uname)" >&2
  exit 1
fi
command -v xcodebuild >/dev/null || { echo "错误：请先安装 Xcode" >&2; exit 1; }
command -v pod >/dev/null || { echo "错误：请先安装 CocoaPods：sudo gem install cocoapods" >&2; exit 1; }
command -v xcodegen >/dev/null || { echo "错误：请先安装 XcodeGen：brew install xcodegen" >&2; exit 1; }

cd "$ROOT_DIR"
chmod +x gradlew

echo "==> [2/5] 生成 Xcode 工程"
cd "$IOS_DIR"
xcodegen generate

echo "==> [3/5] 安装 Pods 依赖"
pod install

echo "==> [4/5] 构建 Debug 模拟器包"
xcodebuild -workspace KuiklyLoginDemo.xcworkspace \
  -scheme KuiklyLoginDemo \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -configuration Debug \
  -derivedDataPath "$IOS_DIR/build" \
  build

APP="$IOS_DIR/build/Build/Products/Debug-iphonesimulator/KuiklyLoginDemo.app"

echo "==> [5/5] 启动模拟器并安装运行"
SIM_NAME="${SIM_NAME:-iPhone 15}"
UDID="$(xcrun simctl list devices available | grep -m1 "${SIM_NAME} (" | sed -E 's/.*\(([0-9A-F-]{36})\).*/\1/' || true)"
if [[ -z "$UDID" ]]; then
  UDID="$(xcrun simctl list devices available | grep -m1 'iPhone' | sed -E 's/.*\(([0-9A-F-]{36})\).*/\1/' || true)"
fi
if [[ -z "$UDID" ]]; then
  echo "未找到可用模拟器，构建产物位于：$APP" >&2
  exit 1
fi

xcrun simctl boot "$UDID" 2>/dev/null || true
open -a Simulator
xcrun simctl install "$UDID" "$APP"
xcrun simctl terminate "$UDID" "$BUNDLE_ID" 2>/dev/null || true
xcrun simctl launch "$UDID" "$BUNDLE_ID"

echo "完成：已启动 $SIM_NAME ($UDID)，应用包名 $BUNDLE_ID"
