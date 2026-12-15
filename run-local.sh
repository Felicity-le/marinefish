#!/usr/bin/env bash
# 本地模式启动（组员 A 的本地入口 marinefish.Main）
set -e
cd "$(dirname "$0")"
java -cp out marinefish.Main
