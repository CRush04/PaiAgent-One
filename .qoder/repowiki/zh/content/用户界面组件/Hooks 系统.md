# Hooks 系统

<cite>
**本文引用的文件**
- [useWorkflowExecution.ts](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts)
- [executionApi.ts](file://pai-agent-frontend/src/api/executionApi.ts)
- [useExecutionStore.ts](file://pai-agent-frontend/src/store/useExecutionStore.ts)
- [useDebugStore.ts](file://pai-agent-frontend/src/store/useDebugStore.ts)
- [useWorkflowStore.ts](file://pai-agent-frontend/src/store/useWorkflowStore.ts)
- [DebugDrawer.tsx](file://pai-agent-frontend/src/pages/Editor/components/DebugDrawer/DebugDrawer.tsx)
- [AudioPlayer.tsx](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx)
- [FlowCanvas.tsx](file://pai-agent-frontend/src/pages/Editor/components/FlowCanvas/FlowCanvas.tsx)
- [execution.ts](file://pai-agent-frontend/src/types/execution.ts)
- [workflow.ts](file://pai-agent-frontend/src/types/workflow.ts)
- [ExecutionController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java)
- [GraphRunner.java](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java)
- [StateManager.java](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java)
- [ExecutionInstance.java](file://pai-agent-backend/src/main/java/com/pai/agent/model/ExecutionInstance.java)
- [application.yml](file://pai-agent-backend/src/main/resources/application.yml)
</cite>

## 目录
1. [引言](#引言)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 引言
本文件面向 PaiAgent-One 的 Hooks 系统，聚焦前端自定义 Hooks 的设计与实现，尤其是工作流执行钩子的设计理念、生命周期管理、与状态/事件/副作用的交互模式，并提供使用指南、性能优化策略与最佳实践。Hooks 在本项目中以 React Hooks 的形式存在，负责协调执行触发、SSE 事件订阅、状态更新与副作用（如音频加载与播放）。

## 项目结构
前端采用 React + Zustand 状态管理，后端采用 Spring Boot，通过 SSE 将执行过程事件推送给前端。编辑器页面通过 Hooks 驱动执行流程，Store 统一管理执行状态，SSE 事件驱动 UI 更新与副作用处理。

```mermaid
graph TB
subgraph "前端"
UI["编辑器界面<br/>FlowCanvas/DebugDrawer/AudioPlayer"]
Hook["useWorkflowExecution 钩子"]
ExecStore["useExecutionStore 执行状态"]
DebugStore["useDebugStore 调试状态"]
Api["executionApi/SSE 封装"]
end
subgraph "后端"
Ctrl["ExecutionController 控制器"]
Runner["GraphRunner 执行引擎"]
StateMgr["StateManager 共享状态"]
Model["ExecutionInstance 数据模型"]
end
UI --> Hook
Hook --> ExecStore
Hook --> DebugStore
Hook --> Api
Api --> Ctrl
Ctrl --> Runner
Runner --> StateMgr
Runner --> Model
```

图表来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)
- [ExecutionInstance.java:1-43](file://pai-agent-backend/src/main/java/com/pai/agent/model/ExecutionInstance.java#L1-L43)

章节来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)
- [ExecutionInstance.java:1-43](file://pai-agent-backend/src/main/java/com/pai/agent/model/ExecutionInstance.java#L1-L43)

## 核心组件
- useWorkflowExecution 钩子：封装执行触发、SSE 连接建立与事件处理、Store 状态更新、以及 TTS 音频加载与播放的副作用。
- executionApi：封装执行触发与 SSE 连接创建，统一事件类型分发。
- useExecutionStore：集中管理执行状态、节点执行记录、最终输出与错误信息。
- useDebugStore：管理调试面板状态、音频 URL、播放状态与加载状态。
- DebugDrawer：可视化执行状态、节点时间线、音频加载与播放入口。
- AudioPlayer：基于 HTMLAudioElement 的音频播放组件，受调试状态控制。
- FlowCanvas：工作流画布，承载节点拖拽与连线，配合工作流存储进行持久化与渲染。
- 后端控制器与执行引擎：提供 SSE 事件推送、拓扑执行、状态管理与输出清洗。

章节来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [DebugDrawer.tsx:1-218](file://pai-agent-frontend/src/pages/Editor/components/DebugDrawer/DebugDrawer.tsx#L1-L218)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)
- [FlowCanvas.tsx:1-116](file://pai-agent-frontend/src/pages/Editor/components/FlowCanvas/FlowCanvas.tsx#L1-L116)

## 架构总览
前端通过 useWorkflowExecution 钩子触发后端执行，后端 GraphRunner 基于拓扑排序逐节点执行，期间通过 SSE 推送 EXECUTION_STARTED/NODE_STARTED/NODE_COMPLETED/NODE_FAILED/EXECUTION_COMPLETED/EXECUTION_FAILED 等事件。前端的 executionApi 将事件分发到 useExecutionStore 与 useDebugStore，UI 通过 DebugDrawer 展示节点时间线与最终输出，AudioPlayer 基于调试状态自动播放音频。

```mermaid
sequenceDiagram
participant UI as "调试抽屉(DebugDrawer)"
participant Hook as "useWorkflowExecution"
participant API as "executionApi"
participant Ctrl as "ExecutionController"
participant Runner as "GraphRunner"
participant State as "StateManager"
participant Store as "useExecutionStore/useDebugStore"
UI->>Hook : "点击开始执行"
Hook->>API : "POST /executions 触发执行"
API-->>Ctrl : "请求转发"
Ctrl-->>Runner : "异步运行工作流"
Runner->>State : "初始化全局状态"
Runner-->>API : "SSE : EXECUTION_STARTED"
API-->>Hook : "onExecutionStarted 回调"
Hook->>Store : "startExecution 更新状态"
loop 节点执行
Runner-->>API : "SSE : NODE_STARTED"
API-->>Hook : "onNodeStarted 回调"
Hook->>Store : "updateNodeStarted"
Runner->>Runner : "执行节点逻辑"
Runner-->>API : "SSE : NODE_COMPLETED 或 NODE_FAILED"
API-->>Hook : "onNodeCompleted/onNodeFailed 回调"
Hook->>Store : "updateNodeCompleted/updateNodeFailed"
alt TTS 节点完成
Hook->>Hook : "预热音频 URL 并设置音频状态"
end
end
alt 执行成功
Runner-->>API : "SSE : EXECUTION_COMPLETED"
API-->>Hook : "onExecutionCompleted 回调"
Hook->>Store : "setExecutionCompleted"
else 执行失败
Runner-->>API : "SSE : EXECUTION_FAILED"
API-->>Hook : "onExecutionFailed 回调"
Hook->>Store : "setExecutionFailed"
end
```

图表来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)

## 详细组件分析

### useWorkflowExecution 钩子
- 设计理念
  - 将“执行触发—SSE 订阅—状态更新—副作用处理”整合为单一 Hook，便于在组件中复用与测试。
  - 使用 useRef 管理 EventSource 生命周期，确保每次执行前清理旧连接，避免事件泄漏。
  - 将节点完成后的副作用（如 TTS 音频加载）与状态更新解耦，提升可维护性。
- 生命周期管理
  - 组件挂载：由调用方决定何时使用该 Hook；内部通过 useRef 存储 SSE 实例。
  - 组件更新：execute 作为 useCallback 包裹，依赖项明确，避免不必要重渲染。
  - 组件卸载：stopExecution 主动关闭 SSE；在执行完成或失败时，钩子也会主动关闭连接。
- 事件处理与副作用
  - onNodeCompleted 中识别 TOOL 类型节点并触发音频预热与状态设置。
  - onExecutionCompleted 设置最终输出并提示成功；onExecutionFailed 设置错误并提示失败。
  - 错误边界：捕获异常并设置执行失败状态，同时向用户提示。
- 参数与返回
  - execute(workflowId, inputText)：触发执行；返回值为对象 { execute, stopExecution }。
  - stopExecution：手动停止执行，关闭 SSE 连接。

```mermaid
flowchart TD
Start(["进入 execute"]) --> Validate["校验 workflowId 与输入"]
Validate --> Valid{"有效?"}
Valid -- 否 --> Warn["提示并返回"]
Valid -- 是 --> ClosePrev["关闭上一次 SSE 连接"]
ClosePrev --> Reset["重置执行与音频状态"]
Reset --> Trigger["POST /executions 获取 executionId"]
Trigger --> UpdateStore["startExecution 更新状态"]
UpdateStore --> Connect["建立 SSE 连接并注册事件处理器"]
Connect --> Listen["监听事件并更新 Store"]
Listen --> AudioCheck{"是否 TOOL 节点完成且有音频?"}
AudioCheck -- 是 --> Warm["预热音频 URL 并设置音频状态"]
AudioCheck -- 否 --> Wait["等待下一个事件"]
Wait --> Done{"执行完成/失败?"}
Done -- 成功 --> Complete["setExecutionCompleted 并关闭连接"]
Done -- 失败 --> Fail["setExecutionFailed 并关闭连接"]
Warn --> End(["退出"])
Complete --> End
Fail --> End
```

图表来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)

章节来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)

### executionApi 与 SSE 事件封装
- 功能
  - 提供 triggerExecution 发起执行，返回 executionId。
  - createSseConnection 封装 EventSource，按事件类型注册回调，解析消息体为 JSON。
- 事件类型
  - EXECUTION_STARTED、NODE_STARTED、NODE_COMPLETED、NODE_FAILED、EXECUTION_COMPLETED、EXECUTION_FAILED。
- 错误处理
  - onError 回调允许上层忽略正常关闭导致的错误（如执行结束后 SSE 关闭）。

章节来源
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [execution.ts:21-33](file://pai-agent-frontend/src/types/execution.ts#L21-L33)

### useExecutionStore 执行状态管理
- 数据结构
  - executionId、status、nodeRecords、finalOutputs、error、isRunning。
- 方法
  - startExecution、updateNodeStarted、updateNodeCompleted、updateNodeFailed、setExecutionCompleted、setExecutionFailed、reset。
- 复杂度
  - 状态更新为 O(1)，节点记录按节点数量线性增长，适合中等规模工作流。

章节来源
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [execution.ts:1-33](file://pai-agent-frontend/src/types/execution.ts#L1-L33)

### useDebugStore 调试与音频状态
- 数据结构
  - isOpen、inputText、audioUrl、audioId、isPlaying、audioLoading。
- 方法
  - open/close、setInputText、setAudio/clearAudio、setPlaying、setAudioLoading。
- 作用
  - 驱动 DebugDrawer 的展示与交互；驱动 AudioPlayer 的音频加载与播放。

章节来源
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)

### DebugDrawer 与 AudioPlayer
- DebugDrawer
  - 展示节点时间线、执行状态标签、音频加载状态与播放器。
  - 通过 useWorkflowExecution 的 execute 触发执行。
- AudioPlayer
  - 基于 HTMLAudioElement 自动播放音频；监听 ended 事件更新播放状态。

章节来源
- [DebugDrawer.tsx:1-218](file://pai-agent-frontend/src/pages/Editor/components/DebugDrawer/DebugDrawer.tsx#L1-L218)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)

### FlowCanvas 工作流画布
- 负责节点拖拽、连线、缩放与背景样式。
- 与 useWorkflowStore 协作，持久化节点与边配置。

章节来源
- [FlowCanvas.tsx:1-116](file://pai-agent-frontend/src/pages/Editor/components/FlowCanvas/FlowCanvas.tsx#L1-L116)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [workflow.ts:1-40](file://pai-agent-frontend/src/types/workflow.ts#L1-L40)

### 后端执行链路（GraphRunner 与 StateManager）
- GraphRunner
  - 基于 Kahn 拓扑排序执行节点，逐节点推送 SSE 事件。
  - 输出清洗：过滤过大的二进制数据，避免 SSE 消息过大。
  - 失败短路：任一节点失败即终止后续执行。
- StateManager
  - 全局状态共享，节点输出同步写入全局状态，供下游节点读取。
- ExecutionController
  - 提供 /executions 触发执行与 /executions/{executionId}/events 订阅事件。
- ExecutionInstance
  - 描述单次执行的输入、输出、节点记录与时间戳。

```mermaid
classDiagram
class GraphRunner {
+run(definition, inputs, executionId) ExecutionInstance
-topologicalSort(nodes, edges) String[]
-buildUpstreamMap(edges, nodeIds) Map~String, String[]~
-createNode(node) INode
-sendSseEvent(id, type, data) void
-sanitizeOutput(output) Map~String, Object~
}
class StateManager {
-globalState Map~String, Object~
-nodeOutputs Map~String, Map~String, Object~~
+initialize(inputs) void
+setNodeOutput(nodeId, output) void
+getNodeOutput(nodeId) Map~String, Object~
+getGlobalState() Map~String, Object~
+get(key, type) T
+getAllNodeOutputs() Map~String, Map~String, Object~~
}
class ExecutionController {
+triggerExecution(request) ResponseEntity
+subscribeEvents(executionId) SseEmitter
}
class ExecutionInstance {
+id : String
+workflowId : String
+status : ExecutionStatus
+inputs : Map
+outputs : Map
+nodeRecords : Map
+errorMessage : String
+startedAt : LocalDateTime
+completedAt : LocalDateTime
}
GraphRunner --> StateManager : "使用"
GraphRunner --> ExecutionController : "被调用"
ExecutionController --> GraphRunner : "调度"
GraphRunner --> ExecutionInstance : "构建"
```

图表来源
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [ExecutionInstance.java:1-43](file://pai-agent-backend/src/main/java/com/pai/agent/model/ExecutionInstance.java#L1-L43)

章节来源
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [ExecutionInstance.java:1-43](file://pai-agent-backend/src/main/java/com/pai/agent/model/ExecutionInstance.java#L1-L43)

## 依赖分析
- 前端
  - useWorkflowExecution 依赖 executionApi、useExecutionStore、useDebugStore。
  - DebugDrawer 依赖 useWorkflowExecution、useExecutionStore、useWorkflowStore、useDebugStore。
  - AudioPlayer 依赖 useDebugStore。
- 后端
  - ExecutionController 依赖 IWorkflowStore、GraphRunner、SseEmitterManager。
  - GraphRunner 依赖 LlmClientFactory、VolcEngineTtsTool、SseEmitterManager、StateManager。

```mermaid
graph LR
Hook["useWorkflowExecution"] --> API["executionApi"]
Hook --> ExecStore["useExecutionStore"]
Hook --> DebugStore["useDebugStore"]
DebugDrawer["DebugDrawer"] --> Hook
DebugDrawer --> ExecStore
DebugDrawer --> DebugStore
DebugDrawer --> WFStore["useWorkflowStore"]
AudioPlayer["AudioPlayer"] --> DebugStore
API --> Ctrl["ExecutionController"]
Ctrl --> Runner["GraphRunner"]
Runner --> StateMgr["StateManager"]
```

图表来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [DebugDrawer.tsx:1-218](file://pai-agent-frontend/src/pages/Editor/components/DebugDrawer/DebugDrawer.tsx#L1-L218)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)

章节来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [DebugDrawer.tsx:1-218](file://pai-agent-frontend/src/pages/Editor/components/DebugDrawer/DebugDrawer.tsx#L1-L218)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [StateManager.java:1-60](file://pai-agent-backend/src/main/java/com/pai/agent/engine/StateManager.java#L1-L60)

## 性能考虑
- SSE 消息大小控制
  - 后端对输出进行清洗，过滤超长字符串，避免 SSE 消息过大导致传输与解析开销。
- 事件驱动的增量更新
  - 前端按事件逐步更新节点状态，避免一次性渲染大量数据。
- 连接生命周期管理
  - 每次执行前关闭旧连接，防止内存泄漏与事件重复处理。
- Store 状态粒度
  - 使用节点级记录与最终输出分离，减少不必要的重渲染。
- 建议
  - 对高频事件（如节点完成）进行节流/去抖（可在上层封装）。
  - 对大体积输出（如音频）采用流式下载或分片加载策略。
  - 在 UI 层对时间线进行虚拟滚动，限制可视节点数量。

## 故障排查指南
- 执行无响应
  - 检查 workflowId 与输入是否为空；确认 SSE 连接是否建立成功。
  - 查看后端日志是否存在异常或执行中断。
- 节点失败
  - 查看 onNodeFailed 回调中的错误信息；检查对应节点配置与工具可用性。
- 音频无法播放
  - 确认音频 URL 可访问；检查 useDebugStore 的音频状态是否正确设置。
- 执行完成后仍显示“执行中”
  - 确认 SSE 是否正常关闭；检查 onExecutionCompleted 是否被触发。
- 配置问题
  - 检查后端 application.yml 中的 AI 与火山引擎 TTS 配置是否正确。

章节来源
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)

## 结论
本 Hooks 系统通过 useWorkflowExecution 将执行触发、SSE 事件处理、状态更新与副作用管理一体化，结合前端 Store 与后端 GraphRunner 的事件驱动机制，实现了清晰、可维护且可扩展的工作流执行体验。遵循本文的生命周期管理、交互模式与性能优化建议，可进一步提升系统的稳定性与用户体验。

## 附录
- 使用指南
  - 参数配置：workflowId 必填；inputText 不能为空；节点配置通过工作流定义传入。
  - 返回值处理：execute 返回 { execute, stopExecution }；onExecutionCompleted 返回最终输出。
  - 错误边界：onError 与 onExecutionFailed 用于处理异常；建议在上层封装统一错误提示。
- 最佳实践
  - 明确事件回调职责，避免在事件处理中做过多副作用。
  - 对大体量输出进行清洗或延迟加载。
  - 在组件卸载时主动关闭 SSE 连接，释放资源。