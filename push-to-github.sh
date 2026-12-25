#!/bin/bash
# Windows Git Bash 下执行，把这整套工程推送到 GitHub 触发免费 macOS runner 构建：
#   GITHUB_REPO=https://github.com/你的用户名/仓库名.git bash push-to-github.sh
set -euo pipefail

cd "$(dirname "$0")"
: "${GITHUB_REPO:?请先设置 GITHUB_REPO，例如：GITHUB_REPO=https://github.com/yourname/kuikly-ios.git bash push-to-github.sh}"

if [[ ! -d .git ]]; then
  git init -b main
fi

git config user.name "${GIT_USER:-KuiklyBuilder}"
git config user.email "${GIT_EMAIL:-builder@example.com}"

echo "==> 添加文件"
git add -A
if git diff --cached --quiet; then
  echo "没有需要提交的改动"
else
  git commit -m "chore: build iOS via GitHub Actions free macOS runner"
fi

git remote remove origin 2>/dev/null || true
git remote add origin "$GITHUB_REPO"

echo "==> 推送到 $GITHUB_REPO"
git push -u origin HEAD:main

echo "完成。打开 GitHub 仓库的 Actions 页即可看到 iOS 构建进度，完成后下载 KuiklyLoginDemo-iphonesimulator 构件。"
