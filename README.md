# 海洋鱼类信息管理系统 —— 组员 A 客户端

> 面向对象程序设计实践课程作业。本目录为**组员 A 负责的客户端与本地模式完整实现**，
> 不包含组员 B 的服务端正式代码（`marinefish.server.*`、`marinefish.ServerMain`）。
> 为便于 A 侧独立自测联调，附带一个**临时测试桩**（`marinefish.stub.StubServer`），
> 仅用于验证协议交互，不是交付给 B 的代码。

## 一、项目结构

```
marinefish/
├── src/marinefish/
│   ├── Main.java                  本地入口（marinefish.Main）
│   ├── model/
│   │   ├── Fish.java              八字段只读数据对象（共同类）
│   │   └── FishRules.java         字段校验规则（共同类）
│   ├── shared/
│   │   └── Wire.java              长度+UTF-8 传输帧（共同类）
│   ├── io/
│   │   ├── FishFileIO.java        UTF-8 八列文件读写（原子替换）
│   │   ├── FishDocument.java      路径与未保存状态
│   │   ├── ExtStoreBase.java      扩展存储基类（Base64 + 原子替换）
│   │   ├── AnnotationStore.java   批注
│   │   ├── OperationLogStore.java 操作记录
│   │   └── PhotoStore.java        照片关联
│   ├── service/
│   │   └── FishService.java       查询/排序/统计/增删改
│   └── client/
│       ├── AppContext.java        应用状态（本地/协作切换）
│       ├── FishClient.java        网络请求（合同 §7 签名）
│       ├── FishResponse.java      响应解析 + 错误码分支
│       ├── FishTableModel.java    表格模型
│       ├── MainFrame.java         主窗口
│       ├── FishEditDialog.java    新增/修改表单
│       ├── ConnectDialog.java     连接设置
│       ├── ChatDialog.java        聊天 + 长连接接收
│       ├── ChatPushReceiver.java  CHAT_PUSH 长连接线程
│       ├── AnnotationDialog.java  批注窗口
│       ├── OperationLogDialog.java 操作记录窗口
│       ├── PhotoDialog.java       照片窗口
│       ├── CompareDialog.java     两鱼对比
│       └── StatsDialog.java       分类统计
├── test/
│   ├── marinefish/stub/StubServer.java      临时测试桩
│   └── marinefish/dev/*SelfTest.java        自检与集成测试
├── data/sample-fish.txt            合成测试数据（八列 + 表头）
├── build.sh  run-local.sh  run-stub.sh  run-tests.sh
└── docs/测试记录.md
```

## 二、构建与运行

**环境**：JDK 17 及以上（本项目用 `--release 17` 编译，保证 Java SE 17 兼容）。

```bash
cd marinefish
./build.sh            # 编译全部源码与测试到 out/

# 本地模式
./run-local.sh

# 协作模式自测：另开两个终端
./run-stub.sh 63042 ./server-data       # 终端1：启动临时测试桩
./run-local.sh                          # 终端2：客户端A，点“连接服务器”填 127.0.0.1:63042 昵称 组员A
./run-local.sh                          # 终端3：客户端B，昵称 组员B

# 与组员 B 正式服务端联调时，改为运行 B 的入口：
#   java marinefish.ServerMain 63042 ./server-data
```

## 三、已完成功能（对照 PPT）

| 模块 | 功能 | 状态 |
|---|---|---|
| 资料管理 | 浏览/详情、新增、修改、删除（编号不可变、表单校验） | ✅ |
| 查询与分析 | 关键词/科/生境组合筛选、体长排序（未知在后）、分类统计 | ✅ |
| 文件操作 | 打开、保存、另存为、导出当前结果、下载完整资料（纯八列） | ✅ |
| 小组协作 | 连接服务器、共享编辑、刷新、版本冲突处理、requestId 幂等 | ✅ |
| 聊天 | CHAT 提交与回显、长连接广播接收（CHAT_PUSH） | ✅ |
| 协作辅助 | 批注、操作记录、照片、两鱼对比 | ✅ |
| 线程模型 | 所有网络调用在 SwingWorker，EDT 更新界面 | ✅ |

## 四、与接口合同的对应

- **共同类**：`Fish`、`Wire`、`FishRules` 严格按合同 v1.1 实现，字段顺序、命令格式、错误码均未改动。
- **协议**：LIST/GET/ADD/UPDATE/DELETE/CHAT 全部按合同 §4；写操作带 UUID `requestId` 与 `version`。
- **可靠性**：`ERR|VERSION` 不自动重试、保留草稿提示刷新（合同 §5）；断线可用同一 requestId 重试（服务端幂等）。
- **错误码分支**：VERSION/DUP_ID/NOT_FOUND/BAD_DATA/BAD_ARGS/BAD_CMD/IO/INTERNAL 均在 `FishResponse.friendlyMessage` 与 `MainFrame.handleError` 中给出界面行为。
- **两模式**：本地模式禁用文件外的网络操作；协作模式禁用本地打开/保存，改用 LIST/下载。

## 五、批注 / 操作记录 / 照片的实现边界（重要）

> 合同 v1.1 的最小集**未为这三项定义网络协议**，且合同 §10 规定"任何命令改动须先升文档版本号并两人确认"。
> 因此本实现将其作为**组员 A 侧本地功能**：按鱼类 `id` 关联，持久化到 `./client-data/` 下的独立文件
> （Base64 编码规避分隔符冲突），**不改动 Fish 八字段、不增加网络命令**，不影响主验收。
>
> 若需**跨机同步**这三项，需与组员 B 协商后按合同 §10 升级接口合同（例如新增 ANNOT/LOG/PHOTO 命令），
> 届时本侧只需替换存储层、界面层无需改动。

## 六、测试

```bash
./run-tests.sh
```

5 组测试共 **72 个断言**全部通过，覆盖：序列化往返、Wire 帧、文件读写与坏文件保护、
响应解析全错误码、批注/记录/照片存储、端到端协议交互（T1/T2/T3/T4/T5/T11）、
聊天回显、磁盘重启恢复（T6）。详见 [docs/测试记录.md](docs/测试记录.md)。

## 七、待办 / 与组员 B 的协作事项

1. 用 B 的正式服务端替换测试桩完成双机局域网联调（合同 §8）。
2. T7（双客户端同时改同一条）、T10（聊天互通）需两人现场跑。
3. 正式物种数据文件（附来源）替换 `data/sample-fish.txt` 合成数据。
4. 共同类 `Fish`/`Wire` 若需改动，按合同 §1、§10 双方确认后同步。
