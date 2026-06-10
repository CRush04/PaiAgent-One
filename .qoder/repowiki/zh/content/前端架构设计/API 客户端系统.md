# API 客户端系统

<cite>
**本文引用的文件**
- [client.ts](file://pai-agent-frontend/src/api/client.ts)
- [executionApi.ts](file://pai-agent-frontend/src/api/executionApi.ts)
- [workflowApi.ts](file://pai-agent-frontend/src/api/workflowApi.ts)
- [useExecutionStore.ts](file://pai-agent-frontend/src/store/useExecutionStore.ts)
- [useWorkflowStore.ts](file://pai-agent-frontend/src/store/useWorkflowStore.ts)
- [useWorkflowExecution.ts](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts)
- [execution.ts](file://pai-agent-frontend/src/types/execution.ts)
- [workflow.ts](file://pai-agent-frontend/src/types/workflow.ts)
- [useDebugStore.ts](file://pai-agent-frontend/src/store/useDebugStore.ts)
- [AudioPlayer.tsx](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx)
- [vite.config.ts](file://pai-agent-frontend/vite.config.ts)
- [package.json](file://pai-agent-frontend/package.json)
- [ExecutionController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java)
- [WorkflowController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java)
- [SseEmitterManager.java](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java)
- [AppConfig.java](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java)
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
本文件面向 PaiAgent-One 的前端 API 客户端系统，提供从设计架构到实现细节的完整技术说明。重点覆盖：
- RESTful API 客户端的请求拦截与响应处理机制
- 执行 API 与工作流 API 的封装策略
- 错误处理与重试机制现状与建议
- 配置管理、认证与超时控制
- 请求队列、并发控制与缓存策略
- API 调用流程图、错误处理流程图与性能优化策略
- API 版本管理、Mock 数据支持与开发调试工具集成

## 项目结构
前端采用 React + TypeScript + Vite 架构，使用 Axios 作为 HTTP 客户端，Zustand 管理状态，Ant Design 提供 UI 组件；后端采用 Spring Boot，提供 /api/v1 前缀的 REST 接口，并通过 SSE 实现实时事件推送。

```mermaid
graph TB
subgraph "前端"
FE_Client["Axios 客户端<br/>基础配置与拦截器"]
FE_ExecAPI["执行 API 封装<br/>POST /executions + SSE"]
FE_WfAPI["工作流 API 封装<br/>GET/POST/PUT/DELETE /workflows"]
FE_Store_Exec["执行状态存储<br/>useExecutionStore"]
FE_Store_Wf["工作流画布存储<br/>useWorkflowStore"]
FE_Hook["执行钩子<br/>useWorkflowExecution"]
FE_Debug["调试存储与播放器<br/>useDebugStore + AudioPlayer"]
FE_Vite["开发代理配置<br/>/api -> 后端 8080"]
end
subgraph "后端"
BE_ExecCtl["执行控制器<br/>/api/v1/executions + /api/v1/executions/{id}/events"]
BE_WfCtl["工作流控制器<br/>/api/v1/workflows/*"]
BE_SSE["SSE 管理器<br/>连接池与事件发送"]
BE_Config["Spring 配置<br/>RestTemplate Bean"]
BE_AppYml["应用配置<br/>OpenAI/VolcEngine/TTS 等"]
end
FE_Client --> FE_ExecAPI
FE_Client --> FE_WfAPI
FE_ExecAPI --> FE_Store_Exec
FE_ExecAPI --> FE_Store_Wf
FE_ExecAPI --> FE_Debug
FE_Hook --> FE_ExecAPI
FE_Hook --> FE_Store_Exec
FE_Hook --> FE_Debug
FE_Vite --> FE_Client
FE_ExecAPI --> BE_ExecCtl
FE_WfAPI --> BE_WfCtl
BE_ExecCtl --> BE_SSE
BE_SSE --> BE_Config
BE_ExecCtl --> BE_Config
BE_WfCtl --> BE_Config
BE_Config --> BE_AppYml
```

图表来源
- [client.ts:1-20](file://pai-agent-frontend/src/api/client.ts#L1-L20)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [workflowApi.ts:1-27](file://pai-agent-frontend/src/api/workflowApi.ts#L1-L27)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)
- [vite.config.ts:1-16](file://pai-agent-frontend/vite.config.ts#L1-L16)
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [WorkflowController.java:1-104](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L1-L104)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)
- [AppConfig.java:1-15](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L1-L15)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)

章节来源
- [client.ts:1-20](file://pai-agent-frontend/src/api/client.ts#L1-L20)
- [vite.config.ts:1-16](file://pai-agent-frontend/vite.config.ts#L1-L16)
- [package.json:1-30](file://pai-agent-frontend/package.json#L1-L30)

## 核心组件
- Axios 客户端：统一基础地址、超时、请求头设置；全局响应拦截器输出错误日志并透传错误。
- 执行 API：封装触发执行与 SSE 事件订阅；解析事件数据并驱动前端状态更新。
- 工作流 API：封装工作流的增删改查；与画布编辑状态联动。
- 状态管理：执行状态与节点记录、工作流画布状态、调试信息与音频播放。
- 开发代理：Vite 代理将 /api 前缀转发至后端 8080 端口，便于本地联调。

章节来源
- [client.ts:1-20](file://pai-agent-frontend/src/api/client.ts#L1-L20)
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [workflowApi.ts:1-27](file://pai-agent-frontend/src/api/workflowApi.ts#L1-L27)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)
- [vite.config.ts:1-16](file://pai-agent-frontend/vite.config.ts#L1-L16)

## 架构总览
前端通过 Axios 客户端访问后端 /api/v1 接口；执行流程分为“触发执行”和“事件订阅”两阶段，后端在异步线程池中运行工作流并通过 SSE 推送事件。工作流 API 提供对工作流定义的 CRUD 操作，前端状态通过 Zustand 管理，SSE 事件驱动 UI 实时更新。

```mermaid
sequenceDiagram
participant UI as "前端界面"
participant Hook as "useWorkflowExecution"
participant ExecAPI as "executionApi"
participant Client as "Axios 客户端"
participant BE_Exec as "后端执行控制器"
participant SSEMgr as "SSE 管理器"
UI->>Hook : "点击执行"
Hook->>ExecAPI : "triggerExecution(workflowId, inputs)"
ExecAPI->>Client : "POST /api/v1/executions"
Client->>BE_Exec : "POST /api/v1/executions"
BE_Exec-->>Client : "ExecutionStartResponse(executionId)"
Client-->>ExecAPI : "返回 executionId"
ExecAPI-->>Hook : "返回 executionId"
Hook->>SSEMgr : "subscribeEvents(executionId)"
BE_Exec-->>SSEMgr : "创建并注册 SSE 连接"
SSEMgr-->>UI : "推送 EXECUTION_STARTED/NODE_* 等事件"
UI-->>UI : "更新执行状态与节点记录"
```

图表来源
- [useWorkflowExecution.ts:21-123](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L21-L123)
- [executionApi.ts:5-7](file://pai-agent-frontend/src/api/executionApi.ts#L5-L7)
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)
- [ExecutionController.java:38-78](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L38-L78)
- [SseEmitterManager.java:21-42](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L21-L42)

## 详细组件分析

### Axios 客户端与拦截器
- 基础配置：baseURL 设为 /api/v1，超时 30 秒，Content-Type 为 application/json。
- 响应拦截器：捕获错误并打印响应体或消息，随后透传错误，便于上层统一处理。

```mermaid
flowchart TD
Start(["请求发起"]) --> Build["构建请求配置<br/>baseURL/headers/timeout"]
Build --> Send["发送请求"]
Send --> Resp["收到响应"]
Resp --> Ok{"是否成功？"}
Ok --> |是| Pass["直接返回响应"]
Ok --> |否| LogErr["记录错误日志"]
LogErr --> Reject["Promise.reject(error)"]
Pass --> End(["结束"])
Reject --> End
```

图表来源
- [client.ts:3-17](file://pai-agent-frontend/src/api/client.ts#L3-L17)

章节来源
- [client.ts:1-20](file://pai-agent-frontend/src/api/client.ts#L1-L20)

### 执行 API 封装与 SSE
- 触发执行：向 /api/v1/executions 发起 POST，携带 workflowId 与 inputs，返回 executionId。
- SSE 订阅：根据 executionId 订阅 /api/v1/executions/{id}/events，按事件类型分发到回调。
- 事件解析：尝试 JSON 解析原始数据，异常时回退为包含 raw 字段的对象。
- 事件回调：onExecutionStarted、onNodeStarted、onNodeCompleted、onNodeFailed、onExecutionCompleted、onExecutionFailed、onError。
- 音频集成：当节点类型为 TOOL 且输出包含 audioId 时，预热请求音频资源并更新调试状态。

```mermaid
sequenceDiagram
participant Hook as "useWorkflowExecution"
participant ExecAPI as "executionApi"
participant SSE as "EventSource"
participant Store as "useExecutionStore"
participant Debug as "useDebugStore"
Hook->>ExecAPI : "triggerExecution(workflowId, inputs)"
ExecAPI-->>Hook : "executionId"
Hook->>SSE : "createSseConnection(executionId, handlers)"
SSE-->>Hook : "EXECUTION_STARTED"
Hook->>Store : "updateNodeStarted(...)"
SSE-->>Hook : "NODE_STARTED/NODE_COMPLETED/NODE_FAILED"
Hook->>Store : "updateNodeCompleted/Failed(...)"
SSE-->>Hook : "NODE_COMPLETED(TOOL+audioId)"
Hook->>Debug : "setAudioLoading(true)"
Hook->>Hook : "fetch(/api/v1/tts/audio/{audioId})"
Hook->>Debug : "setAudio(audioId, url)"
SSE-->>Hook : "EXECUTION_COMPLETED/FAILED"
Hook->>Store : "setExecutionCompleted/Failed(...)"
```

图表来源
- [executionApi.ts:13-77](file://pai-agent-frontend/src/api/executionApi.ts#L13-L77)
- [useWorkflowExecution.ts:47-109](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L47-L109)
- [useExecutionStore.ts:21-94](file://pai-agent-frontend/src/store/useExecutionStore.ts#L21-L94)
- [useDebugStore.ts:20-35](file://pai-agent-frontend/src/store/useDebugStore.ts#L20-L35)

章节来源
- [executionApi.ts:1-78](file://pai-agent-frontend/src/api/executionApi.ts#L1-L78)
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)

### 工作流 API 封装
- GET /api/v1/workflows/{id}：获取工作流详情。
- GET /api/v1/workflows：列出所有工作流。
- POST /api/v1/workflows：创建工作流（名称、描述、节点、边）。
- PUT /api/v1/workflows/{id}：更新工作流。
- DELETE /api/v1/workflows/{id}：删除工作流。
- 与画布编辑状态联动：useWorkflowStore 管理节点、边、加载状态等。

```mermaid
flowchart TD
A["调用 workflowApi"] --> B{"方法类型？"}
B --> |GET /{id}| C["获取工作流详情"]
B --> |GET| D["列出工作流"]
B --> |POST| E["创建工作流"]
B --> |PUT /{id}| F["更新工作流"]
B --> |DELETE /{id}| G["删除工作流"]
C --> H["映射为 WorkflowDefinition"]
D --> H
E --> H
F --> H
G --> H
```

图表来源
- [workflowApi.ts:11-26](file://pai-agent-frontend/src/api/workflowApi.ts#L11-L26)
- [useWorkflowStore.ts:26-83](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L26-L83)

章节来源
- [workflowApi.ts:1-27](file://pai-agent-frontend/src/api/workflowApi.ts#L1-L27)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)

### 状态管理与 UI 集成
- 执行状态：useExecutionStore 管理 executionId、状态、节点记录、最终输出、错误与运行标志；提供节点开始/完成/失败、执行完成/失败、重置等动作。
- 工作流画布：useWorkflowStore 管理节点、边、变更处理器与加载状态；支持节点配置更新与从定义加载。
- 调试与音频：useDebugStore 管理输入文本、音频 URL、播放状态与加载状态；AudioPlayer 组件负责自动播放与 UI 展示。

```mermaid
classDiagram
class ExecutionState {
+string executionId
+ExecutionStatus status
+Record~string, NodeExecutionRecord~ nodeRecords
+Record~string, unknown~ finalOutputs
+string|null error
+boolean isRunning
+startExecution(executionId)
+updateNodeStarted(nodeId, nodeType)
+updateNodeCompleted(nodeId, output, durationMs)
+updateNodeFailed(nodeId, error)
+setExecutionCompleted(outputs)
+setExecutionFailed(error)
+reset()
}
class WorkflowState {
+string workflowId
+string workflowName
+Node[] nodes
+Edge[] edges
+boolean isLoading
+setWorkflowId(id)
+setWorkflowName(name)
+setNodes(nodes)
+setEdges(edges)
+onNodesChange(changes)
+onEdgesChange(changes)
+onConnect(connection)
+addNode(node)
+updateNodeConfig(nodeId, config)
+loadFromDefinition(nodes, edges, id, name)
+setLoading(loading)
}
class DebugState {
+boolean isOpen
+string inputText
+string|null audioUrl
+string|null audioId
+boolean isPlaying
+boolean audioLoading
+open()
+close()
+setInputText(text)
+setAudio(audioId, audioUrl)
+clearAudio()
+setPlaying(playing)
+setAudioLoading(loading)
}
ExecutionState <.. useExecutionStore
WorkflowState <.. useWorkflowStore
DebugState <.. useDebugStore
```

图表来源
- [useExecutionStore.ts:4-19](file://pai-agent-frontend/src/store/useExecutionStore.ts#L4-L19)
- [useWorkflowStore.ts:6-24](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L6-L24)
- [useDebugStore.ts:3-18](file://pai-agent-frontend/src/store/useDebugStore.ts#L3-L18)

章节来源
- [useExecutionStore.ts:1-95](file://pai-agent-frontend/src/store/useExecutionStore.ts#L1-L95)
- [useWorkflowStore.ts:1-84](file://pai-agent-frontend/src/store/useWorkflowStore.ts#L1-L84)
- [useDebugStore.ts:1-36](file://pai-agent-frontend/src/store/useDebugStore.ts#L1-L36)
- [AudioPlayer.tsx:1-71](file://pai-agent-frontend/src/components/AudioPlayer/AudioPlayer.tsx#L1-L71)

### 后端执行控制器与 SSE 管理
- 执行控制器：
  - POST /api/v1/executions：校验工作流存在性，生成 executionId，提交到线程池异步执行。
  - GET /api/v1/executions/{executionId}/events：创建并返回 SSE 连接。
- SSE 管理器：
  - 注册连接（超时 10 分钟），发送事件，完成或错误时清理连接。
- 线程池：cached thread pool 支持异步执行，异常时通过 SSE 发送错误并完成连接。

```mermaid
sequenceDiagram
participant FE as "前端"
participant EC as "ExecutionController"
participant ES as "ExecutorService"
participant SM as "SseEmitterManager"
FE->>EC : "POST /api/v1/executions"
EC->>EC : "校验工作流"
EC->>ES : "submit(run)"
ES-->>SM : "run(definition, inputs, executionId)"
SM-->>FE : "SSE 连接建立"
SM-->>FE : "发送 EXECUTION_STARTED/NODE_*"
ES-->>SM : "完成/异常"
SM-->>FE : "complete/completeWithError"
```

图表来源
- [ExecutionController.java:38-78](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L38-L78)
- [SseEmitterManager.java:21-82](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L21-L82)

章节来源
- [ExecutionController.java:1-80](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L1-L80)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)

### 类型模型
- 执行状态与节点记录：定义执行状态枚举、节点执行记录与 SSE 事件类型。
- 工作流定义：节点、边、工作流定义及 LLM/TTS 节点配置。

章节来源
- [execution.ts:1-33](file://pai-agent-frontend/src/types/execution.ts#L1-L33)
- [workflow.ts:1-40](file://pai-agent-frontend/src/types/workflow.ts#L1-L40)

## 依赖分析
- 前端依赖：React、Ant Design、@xyflow/react、zustand、axios、react-router-dom。
- 开发代理：Vite 将 /api 前缀代理到 http://localhost:8080，便于前后端联调。
- 后端依赖：Spring MVC、SSE、RestTemplate Bean、配置文件 application.yml。

```mermaid
graph LR
Pkg["package.json 依赖"] --> Axios["axios"]
Pkg --> ZS["zustand"]
Pkg --> XY["@xyflow/react"]
Pkg --> AntD["antd"]
ViteCfg["vite.config.ts 代理"] --> Target["http://localhost:8080"]
AppConfig["AppConfig.java"] --> RT["RestTemplate Bean"]
AppYml["application.yml"] --> OpenAI["OpenAI 配置"]
AppYml --> Volc["VolcEngine TTS 配置"]
```

图表来源
- [package.json:12-21](file://pai-agent-frontend/package.json#L12-L21)
- [vite.config.ts:8-13](file://pai-agent-frontend/vite.config.ts#L8-L13)
- [AppConfig.java:10-13](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L10-L13)
- [application.yml:7-25](file://pai-agent-backend/src/main/resources/application.yml#L7-L25)

章节来源
- [package.json:1-30](file://pai-agent-frontend/package.json#L1-L30)
- [vite.config.ts:1-16](file://pai-agent-frontend/vite.config.ts#L1-L16)
- [AppConfig.java:1-15](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L1-L15)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)

## 性能考虑
- 并发与队列
  - 前端：当前未实现请求队列与并发限制；建议在触发执行前进行去重与节流，避免重复请求。
  - 后端：使用 cached thread pool 处理执行任务；建议引入有界队列与拒绝策略，防止突发流量导致内存压力。
- 超时与重试
  - 前端：Axios 超时 30 秒；可结合业务场景增加指数退避重试，但需注意幂等性。
  - 后端：SSE 默认超时 10 分钟；建议在前端断线重连时复用 executionId 重新订阅。
- 缓存策略
  - 前端：可对工作流列表与节点配置做内存缓存；对音频资源可做浏览器缓存与预热。
  - 后端：对工作流定义与常用查询结果做缓存（如 Redis），减少数据库压力。
- SSE 事件风暴
  - 后端：合理聚合事件，避免频繁细粒度事件导致带宽与前端渲染压力。
- 日志与监控
  - 建议在前端拦截器与后端控制器埋点，统计成功率、耗时与错误分布，辅助容量规划。

## 故障排查指南
- 常见问题
  - 无法连接后端：检查 Vite 代理配置与后端端口；确认 /api 前缀是否正确。
  - 执行无事件：确认 executionId 正确，SSE 连接已建立；查看后端日志与 SSE 管理器状态。
  - 节点失败：查看 SSE 事件中的错误信息，定位具体节点与原因。
  - 音频加载失败：确认音频 URL 可访问，跨域与鉴权配置正确。
- 错误处理流程
  - 前端：响应拦截器统一记录错误；useWorkflowExecution 捕获异常并设置执行失败状态。
  - 后端：SSE 管理器在超时/错误时清理连接；异常通过 completeWithError 返回给前端。

```mermaid
flowchart TD
FE_Start["前端发起请求"] --> FE_Error{"发生错误？"}
FE_Error --> |否| FE_Success["正常返回"]
FE_Error --> |是| FE_Log["拦截器记录错误"]
FE_Log --> FE_Msg["弹窗提示/设置失败状态"]
FE_Success --> FE_End["结束"]
BE_Start["后端处理请求"] --> BE_Error{"发生异常？"}
BE_Error --> |否| BE_OK["返回成功"]
BE_Error --> |是| BE_SSEErr["completeWithError"]
BE_SSEErr --> FE_Disconnect["SSE 断开/错误事件"]
BE_OK --> BE_End["结束"]
```

图表来源
- [client.ts:11-17](file://pai-agent-frontend/src/api/client.ts#L11-L17)
- [useWorkflowExecution.ts:118-122](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L118-L122)
- [SseEmitterManager.java:30-38](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L30-L38)

章节来源
- [client.ts:1-20](file://pai-agent-frontend/src/api/client.ts#L1-L20)
- [useWorkflowExecution.ts:1-145](file://pai-agent-frontend/src/pages/Editor/hooks/useWorkflowExecution.ts#L1-L145)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)

## 结论
该 API 客户端系统以 Axios 为核心，结合 Zustand 状态管理与 Ant Design 组件，实现了工作流执行与事件驱动的交互体验。后端通过 SSE 提供实时反馈，整体架构清晰、职责分离明确。后续可在请求队列、重试策略、缓存与并发控制方面进一步增强，以提升稳定性与用户体验。

## 附录
- API 版本管理：前端 baseURL 固定为 /api/v1，后端控制器统一使用 /api/v1 前缀，便于未来版本演进与路由隔离。
- Mock 数据支持：当前未发现内置 Mock；可在前端开发阶段通过 Vite 插件或拦截器注入测试数据。
- 开发调试工具：Vite 提供热更新与代理；可结合浏览器开发者工具与后端日志进行联调；建议接入统一错误上报与性能监控。