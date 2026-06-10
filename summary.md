# PaiAgent-One 项目总结

## 一、项目概述

PaiAgent-One 是一个**全栈 AI Agent 工作流编排平台**，实现了从可视化流程设计到后端引擎执行、再到 TTS 音频输出的完整链路。核心演示场景为"AI 播客生成器"：用户输入任意文本，经 AI 改写后合成为播客音频并实时播放。

---

## 二、整体架构

```
┌─────────────────────────────────────────────────┐
│                 L4 · API 层                      │
│   REST API (工作流CRUD)  │  SSE 实时事件流       │
│   TTS 音频代理接口       │  工作流执行触发       │
├─────────────────────────────────────────────────┤
│                 L3 · 编排层                      │
│   EngineSelector  │  GraphRunner（Kahn拓扑排序） │
│   StateManager    │  NodeAdapter（I/O适配）      │
│   SseEmitterManager（SSE连接管理）               │
├─────────────────────────────────────────────────┤
│                 L2 · 节点执行层                  │
│   InputNode  │  LlmNode  │  ToolNode  │ EndNode  │
│        每种节点实现统一 INode.execute() 接口     │
├─────────────────────────────────────────────────┤
│                 L1 · 模型调用层                  │
│   Spring AI → OpenAI / DeepSeek / Ollama         │
│   VolcEngineTtsTool → 火山引擎 TTS HTTP API      │
└─────────────────────────────────────────────────┘
```

---

## 三、技术栈

| 模块 | 技术选型 |
|------|----------|
| 后端框架 | Spring Boot 3.2.5 + Java 17 |
| 大模型接入 | Spring AI 1.0.0-M6（OpenAI 兼容接口，默认 DeepSeek） |
| TTS 合成 | 火山引擎语音合成 HTTP V1 API |
| 前端框架 | React 18 + Vite 5 + TypeScript |
| 流程画布 | @xyflow/react（React Flow v12） |
| UI 组件库 | Ant Design 5 |
| 全局状态 | Zustand 5 |
| HTTP 客户端 | Axios |
| 实时通信 | SSE（Server-Sent Events） |
| 工作流存储 | InMemoryWorkflowStore（ConcurrentHashMap，MVP 阶段） |

---

## 四、目录结构

```
PaiAgent-One/
├── start.sh                          # 一键启动脚本
├── pai-agent-backend/                # Spring Boot 后端（端口 8080）
│   ├── pom.xml
│   └── src/main/java/com/pai/agent/
│       ├── PaiAgentApplication.java
│       ├── config/
│       │   ├── WebConfig.java        # CORS 配置
│       │   ├── AppConfig.java        # RestTemplate Bean
│       │   ├── GlobalExceptionHandler.java
│       │   └── DefaultWorkflowInitializer.java   # 预置默认工作流
│       ├── controller/               # L4 API 层
│       │   ├── WorkflowController.java
│       │   ├── ExecutionController.java
│       │   └── TtsController.java
│       ├── engine/                   # L3 编排层
│       │   ├── GraphRunner.java      # 自定义图执行引擎（核心）
│       │   ├── StateManager.java
│       │   ├── NodeAdapter.java
│       │   └── SseEmitterManager.java（在 sse/ 包）
│       ├── node/                     # L2 节点执行层
│       │   ├── INode.java
│       │   ├── AbstractNode.java
│       │   ├── InputNode.java
│       │   ├── LlmNode.java
│       │   ├── ToolNode.java
│       │   └── EndNode.java
│       ├── tool/                     # 工具实现
│       │   ├── ITool.java
│       │   └── VolcEngineTtsTool.java
│       ├── llm/                      # L1 模型调用层
│       │   ├── LlmClientFactory.java
│       │   └── LlmProvider.java
│       ├── model/                    # 领域模型
│       │   ├── WorkflowDefinition.java
│       │   ├── WorkflowNode.java
│       │   ├── WorkflowEdge.java
│       │   ├── ExecutionInstance.java
│       │   ├── ExecutionStatus.java
│       │   └── NodeType.java
│       ├── store/                    # 持久化（内存）
│       │   ├── IWorkflowStore.java
│       │   └── InMemoryWorkflowStore.java
│       ├── sse/                      # SSE 事件推送
│       │   ├── SseEmitterManager.java
│       │   └── SseEventType.java
│       └── dto/                      # 请求/响应 DTO
│
└── pai-agent-frontend/               # React 前端（端口 5173）
    └── src/
        ├── api/                      # 接口层
        │   ├── client.ts             # Axios 实例
        │   ├── workflowApi.ts
        │   └── executionApi.ts       # 含 SSE 连接封装
        ├── store/                    # Zustand 全局状态
        │   ├── useWorkflowStore.ts
        │   ├── useExecutionStore.ts
        │   └── useDebugStore.ts
        ├── pages/Editor/
        │   ├── EditorPage.tsx        # 主编辑器页面（三栏布局）
        │   ├── components/
        │   │   ├── NodePanel/        # 左侧节点面板（可拖拽）
        │   │   ├── FlowCanvas/       # 中间 React Flow 画布
        │   │   │   └── customNodes/  # 四种自定义节点组件
        │   │   └── DebugDrawer/      # 右侧调试抽屉
        │   └── hooks/
        │       └── useWorkflowExecution.ts   # 执行 + SSE Hook
        ├── components/AudioPlayer/   # 音频播放器组件
        ├── types/                    # TypeScript 类型定义
        └── constants/nodeTypes.ts    # 节点类型、颜色、音色配置
```

---

## 五、核心数据流

```
用户在 DebugDrawer 输入文本
  ↓
POST /api/v1/executions  →  返回 executionId
  ↓
GET /api/v1/executions/{id}/events  →  建立 SSE 连接
  ↓
GraphRunner 异步执行（拓扑顺序）
  │
  ├─ InputNode：pass-through 传递输入文本
  ├─ LlmNode：调用 DeepSeek API，将文本改写为播客脚本
  ├─ ToolNode[volcengine_tts]：HTTP POST 火山引擎 TTS → 得到 audioId
  └─ EndNode：标记完成
  ↓
每个节点完成时推送 SSE 事件（NODE_COMPLETED）
  ↓
前端 ExecutionTimeline 实时更新节点状态
  ↓
TTS 完成后，前端 GET /api/v1/tts/audio/{audioId} → mp3 流
  ↓
AudioPlayer 自动播放 AI 播客音频
```

---

## 六、关键设计决策

| 决策点 | 选择 | 理由 |
|--------|------|------|
| 工作流引擎 | 自定义 GraphRunner（非 LangGraph4j） | 完全可控，代码清晰，易于扩展 |
| 执行模式 | SSE + 异步线程池 | 无阻塞，前端实时感知进度 |
| 节点间通信 | StateManager（全局共享状态快照） | 简单可靠，节点只关心 input→output |
| TTS 接口 | HTTP V1 非流式 | MVP 实现最简，后续可平滑升级 V3 流式 |
| 数据持久化 | InMemoryWorkflowStore | MVP 阶段，后续替换为 MySQL/Redis |
| 前端状态 | Zustand 三 Store 分离 | workflow / execution / debug 职责清晰 |
| Java 版本 | Java 17（需手动指定 JAVA_HOME） | macOS 上 Maven 可能默认使用更高版本 |

---

## 七、已知限制与后续扩展

### 当前限制
- 工作流数据存储在内存，重启后丢失
- TTS 音频文件也缓存在内存，服务重启后失效
- 单次 TTS 文本限制约 400 字（自动截断）
- SSE 连接在执行完成后由服务端主动关闭

### 后续扩展路径
1. **数据持久化**：集成 MySQL/PostgreSQL + JPA，存储工作流定义和执行历史
2. **TTS 升级**：接入 V3 SSE 流式接口，实现边合成边播放
3. **多引擎支持**：通过 EngineSelector 接入 LangGraph4j 等其他引擎
4. **节点扩展**：添加 RAG 节点（检索增强）、Human 节点（人工审批）、条件分支节点
5. **多工作流管理**：工作流列表页、版本管理
6. **用户认证**：Spring Security + JWT
7. **音频文件服务**：替换为对象存储（OSS/MinIO）
