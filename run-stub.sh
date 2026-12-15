#!/usr/bin/env bash
# 启动临时测试桩服务端（仅用于 A 侧自测联调，不是组员 B 的正式服务端）
# 用法：./run-stub.sh [port] [dataDir]
set -e
cd "$(dirname "$0")"
PORT="${1:-63042}"
DIR="${2:-./server-data}"
java -cp out marinefish.stub.StubServer "$PORT" "$DIR"
