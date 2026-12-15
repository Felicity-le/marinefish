#!/usr/bin/env bash
# 编译整个项目（源码 + 测试桩 + 测试）到 out/ 目录
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
javac --release 17 -encoding UTF-8 -d out $(find src test -name '*.java')
echo "编译完成，产物在 out/"
