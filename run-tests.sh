#!/usr/bin/env bash
# 运行全部自检与集成测试
set -e
cd "$(dirname "$0")"
./build.sh
echo "===== 1/5 逻辑自检 ====="
java -cp out marinefish.dev.LogicSelfTest
echo "===== 2/5 响应解析自检 ====="
java -cp out marinefish.dev.ResponseParseSelfTest
echo "===== 3/5 扩展存储自检 ====="
java -cp out marinefish.dev.ExtStoreSelfTest
echo "===== 4/5 端到端集成测试 ====="
java -cp out marinefish.dev.IntegrationTest
echo "===== 5/5 磁盘恢复测试 ====="
java -cp out marinefish.dev.RestartRecoveryTest
echo "===== 全部测试通过 ====="
