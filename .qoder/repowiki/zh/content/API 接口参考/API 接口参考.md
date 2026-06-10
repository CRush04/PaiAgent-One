# API 接口参考

<cite>
**本文引用的文件**
- [ExecutionController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java)
- [WorkflowController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java)
- [TtsController.java](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java)
- [ExecutionTriggerRequest.java](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/ExecutionTriggerRequest.java)
- [WorkflowSaveRequest.java](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/WorkflowSaveRequest.java)
- [ExecutionStartResponse.java](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/ExecutionStartResponse.java)
- [WorkflowResponse.java](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/WorkflowResponse.java)
- [IWorkflowStore.java](file://pai-agent-backend/src/main/java/com/pai/agent/store/IWorkflowStore.java)
- [SseEmitterManager.java](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java)
- [GraphRunner.java](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java)
- [application.yml](file://pai-agent-backend/src/main/resources/application.yml)
- [client.ts](file://pai-agent-frontend/src/api/client.ts)
- [executionApi.ts](file://pai-agent-frontend/src/api/executionApi.ts)
- [workflowApi.ts](file://pai-agent-frontend/src/api/workflowApi.ts)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本文件为 PaiAgent-One 的完整 API 接口参考，覆盖执行接口、工作流接口与 TTS 接口。内容包括：
- 所有 RESTful 端点的 HTTP 方法、URL 模式、请求参数、响应格式与错误码说明
- 请求与响应示例路径（不直接展示代码片段）
- 认证机制、参数校验规则与数据格式规范
- API 版本管理策略与向后兼容性说明
- 常见使用模式、最佳实践与性能优化建议
- 面向前端开发者的集成指南

## 项目结构
后端采用 Spring Boot，控制器位于 /controller，数据传输对象位于 /dto，模型位于 /model，存储接口位于 /store，事件推送位于 /sse，编排引擎位于 /engine。前端基于 axios 封装基础客户端，并在 /api 下提供执行与工作流 API。

```mermaid
graph TB
subgraph "后端"
EC["ExecutionController<br/>POST /api/v1/executions<br/>GET /api/v1/executions/{executionId}/events"]
WC["WorkflowController<br/>REST /api/v1/workflows/*"]
TC["TtsController<br/>POST /api/v1/tts/synthesize<br/>GET /api/v1/tts/audio/{audioId}"]
GR["GraphRunner<br/>执行引擎"]
SEM["SseEmitterManager<br/>SSE 管理"]
IWS["IWorkflowStore<br/>工作流存储接口"]
end
subgraph "前端"
AX["axios 客户端<br/>/api/v1 前缀"]
EA["executionApi.ts<br/>触发+订阅 SSE"]
WA["workflowApi.ts<br/>增删改查工作流"]
end
AX --> EC
AX --> WC
AX --> TC
EC --> GR
EC --> SEM
WC --> IWS
TC --> |调用工具| AX
```

图表来源
- [ExecutionController.java:24-79](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L24-L79)
- [WorkflowController.java:21-103](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L21-L103)
- [TtsController.java:15-63](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L15-L63)
- [GraphRunner.java:24-191](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L24-L191)
- [SseEmitterManager.java:16-82](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L16-L82)
- [IWorkflowStore.java:8-17](file://pai-agent-backend/src/main/java/com/pai/agent/store/IWorkflowStore.java#L8-L17)
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)
- [executionApi.ts:4-77](file://pai-agent-frontend/src/api/executionApi.ts#L4-L77)
- [workflowApi.ts:11-26](file://pai-agent-frontend/src/api/workflowApi.ts#L11-L26)

章节来源
- [ExecutionController.java:24-79](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L24-L79)
- [WorkflowController.java:21-103](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L21-L103)
- [TtsController.java:15-63](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L15-L63)
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)

## 核心组件
- 执行接口：触发工作流异步执行并返回 executionId；通过 SSE 推送执行过程事件。
- 工作流接口：对工作流进行创建、查询、列表、更新与删除。
- TTS 接口：直接合成音频并返回结果，或按 audioId 返回音频二进制流。
- SSE 管理：负责 SSE 连接生命周期与事件发送。
- 图执行引擎：基于拓扑排序的图执行器，负责节点调度与事件推送。
- 存储接口：抽象工作流持久化能力。

章节来源
- [ExecutionController.java:34-78](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L34-L78)
- [WorkflowController.java:27-72](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L27-L72)
- [TtsController.java:21-62](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L21-L62)
- [SseEmitterManager.java:18-81](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L18-L81)
- [GraphRunner.java:37-191](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L37-L191)
- [IWorkflowStore.java:10-16](file://pai-agent-backend/src/main/java/com/pai/agent/store/IWorkflowStore.java#L10-L16)

## 架构总览
下图展示了从前端到后端的典型调用链路与事件推送流程。

```mermaid
sequenceDiagram
participant FE as "前端"
participant EC as "ExecutionController"
participant GR as "GraphRunner"
participant SEM as "SseEmitterManager"
FE->>EC : "POST /api/v1/executions"
EC-->>FE : "ExecutionStartResponse(executionId)"
FE->>EC : "GET /api/v1/executions/{executionId}/events"
EC-->>FE : "SSE 连接建立"
EC->>GR : "run(definition, inputs, executionId)"
GR->>SEM : "send EXECUTION_STARTED"
GR->>SEM : "send NODE_STARTED/NODE_COMPLETED/... 持续推送"
GR->>SEM : "send EXECUTION_COMPLETED/FAILED"
SEM-->>FE : "SSE 事件流"
```

图表来源
- [ExecutionController.java:38-78](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L38-L78)
- [GraphRunner.java:72-187](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L72-L187)
- [SseEmitterManager.java:44-81](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L44-L81)

## 详细组件分析

### 执行接口（Execution）
- 基础路径：/api/v1
- 触发执行
  - 方法与路径：POST /api/v1/executions
  - 请求体：ExecutionTriggerRequest
    - 字段
      - workflowId: 字符串，必填，工作流标识
      - inputs: 对象映射，可选，键值对输入
  - 成功响应：ExecutionStartResponse
    - 字段
      - executionId: 字符串，执行标识
      - workflowId: 字符串，工作流标识
      - status: 字符串，初始状态 RUNNING
  - 错误码
    - 400：请求体缺失或无效
    - 404：工作流不存在
    - 500：内部异常
  - 使用场景
    - 前端提交工作流与输入参数，立即获得 executionId 并订阅事件流
  - 示例
    - 请求示例路径：[ExecutionTriggerRequest.java:8-11](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/ExecutionTriggerRequest.java#L8-L11)
    - 响应示例路径：[ExecutionStartResponse.java:12-16](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/ExecutionStartResponse.java#L12-L16)
- 订阅事件流（SSE）
  - 方法与路径：GET /api/v1/executions/{executionId}/events
  - 响应类型：text/event-stream
  - 事件类型（由后端推送）
    - EXECUTION_STARTED：执行开始
    - NODE_STARTED：节点开始
    - NODE_COMPLETED：节点成功完成
    - NODE_FAILED：节点执行失败
    - EXECUTION_COMPLETED：执行成功完成
    - EXECUTION_FAILED：执行失败
  - 使用场景
    - 前端在获取 executionId 后订阅该接口，实时接收执行进度与结果
  - 示例
    - 前端订阅封装路径：[executionApi.ts:13-77](file://pai-agent-frontend/src/api/executionApi.ts#L13-L77)

章节来源
- [ExecutionController.java:38-78](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L38-L78)
- [ExecutionTriggerRequest.java:8-11](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/ExecutionTriggerRequest.java#L8-L11)
- [ExecutionStartResponse.java:12-16](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/ExecutionStartResponse.java#L12-L16)
- [executionApi.ts:13-77](file://pai-agent-frontend/src/api/executionApi.ts#L13-L77)

### 工作流接口（Workflow）
- 基础路径：/api/v1/workflows
- 创建工作流
  - 方法与路径：POST /api/v1/workflows
  - 请求体：WorkflowSaveRequest
    - 字段
      - name: 字符串，必填
      - description: 字符串，可选
      - nodes: 数组，元素为 NodeDTO
        - id/type/label/config/position
      - edges: 数组，元素为 EdgeDTO
        - id/source/target/sourceHandle/targetHandle
  - 成功响应：WorkflowResponse
  - 使用场景：首次保存工作流画布
  - 示例路径：[WorkflowSaveRequest.java:9-32](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/WorkflowSaveRequest.java#L9-L32)，[WorkflowResponse.java:14-34](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/WorkflowResponse.java#L14-L34)
- 查询工作流
  - 方法与路径：GET /api/v1/workflows/{id}
  - 成功响应：WorkflowResponse
  - 使用场景：加载指定工作流详情
- 列出工作流
  - 方法与路径：GET /api/v1/workflows
  - 成功响应：WorkflowResponse[]（数组）
  - 使用场景：工作流列表页
- 更新工作流
  - 方法与路径：PUT /api/v1/workflows/{id}
  - 请求体：WorkflowSaveRequest
  - 成功响应：WorkflowResponse
  - 使用场景：保存画布修改
- 删除工作流
  - 方法与路径：DELETE /api/v1/workflows/{id}
  - 成功响应：204 No Content
  - 使用场景：删除不再需要的工作流

章节来源
- [WorkflowController.java:27-72](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L27-L72)
- [WorkflowSaveRequest.java:9-32](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/WorkflowSaveRequest.java#L9-L32)
- [WorkflowResponse.java:14-34](file://pai-agent-backend/src/main/java/com/pai/agent/dto/response/WorkflowResponse.java#L14-L34)
- [IWorkflowStore.java:10-16](file://pai-agent-backend/src/main/java/com/pai/agent/store/IWorkflowStore.java#L10-L16)

### TTS 接口（Text-to-Speech）
- 基础路径：/api/v1/tts
- 直接合成音频（调试用）
  - 方法与路径：POST /api/v1/tts/synthesize
  - 请求体：JSON 对象
    - 字段
      - text: 字符串，必填
  - 成功响应：JSON 对象（工具执行结果）
  - 错误码
    - 400：text 缺失或为空
    - 500：内部异常
  - 使用场景：快速测试文本转语音
- 获取音频文件
  - 方法与路径：GET /api/v1/tts/audio/{audioId}
  - 成功响应：audio/mpeg 二进制流
  - 头部
    - Content-Type: audio/mpeg
    - Content-Length: 字节数
    - Accept-Ranges: bytes
    - Cache-Control: no-cache
  - 使用场景：播放已合成的音频
  - 示例路径：[TtsController.java:46-62](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L46-L62)

章节来源
- [TtsController.java:21-62](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L21-L62)

### SSE 事件与事件类型
- SSE 连接生命周期
  - 超时时间：10 分钟
  - 事件类型枚举（后端推送）
    - EXECUTION_STARTED
    - NODE_STARTED
    - NODE_COMPLETED
    - NODE_FAILED
    - EXECUTION_COMPLETED
    - EXECUTION_FAILED
- 前端订阅封装
  - 前端通过 EventSource 订阅 /api/v1/executions/{executionId}/events
  - 支持多种事件回调：onExecutionStarted/onNodeCompleted/.../onError
- 示例路径：[SseEmitterManager.java:18-81](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L18-L81)，[executionApi.ts:13-77](file://pai-agent-frontend/src/api/executionApi.ts#L13-L77)

章节来源
- [SseEmitterManager.java:18-81](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L18-L81)
- [executionApi.ts:13-77](file://pai-agent-frontend/src/api/executionApi.ts#L13-L77)

### 图执行引擎与拓扑排序
- 执行流程要点
  - 基于 Kahn 拓扑排序确定执行顺序
  - 每个节点执行前适配上游输入，执行后写回全局状态
  - 失败节点会中断后续执行，并推送失败事件
  - 输出中大字段会被清洗，避免 SSE 消息过大
- 示例路径：[GraphRunner.java:37-191](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L37-L191)

章节来源
- [GraphRunner.java:37-191](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L37-L191)

## 依赖分析
- 控制器依赖
  - ExecutionController 依赖 IWorkflowStore、GraphRunner、SseEmitterManager
  - WorkflowController 依赖 IWorkflowStore
  - TtsController 依赖 VolcEngineTtsTool（通过工具类注入）
- 前端依赖
  - axios 客户端统一设置 baseURL=/api/v1
  - executionApi.ts/workflowApi.ts 提供高层封装

```mermaid
graph LR
EC["ExecutionController"] --> IWS["IWorkflowStore"]
EC --> GR["GraphRunner"]
EC --> SEM["SseEmitterManager"]
WC["WorkflowController"] --> IWS
TC["TtsController"] --> |工具| AX["axios 客户端"]
FE_EA["executionApi.ts"] --> AX
FE_WA["workflowApi.ts"] --> AX
```

图表来源
- [ExecutionController.java:28-32](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L28-L32)
- [WorkflowController.java:25](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L25)
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)
- [executionApi.ts:4-7](file://pai-agent-frontend/src/api/executionApi.ts#L4-L7)
- [workflowApi.ts:11-26](file://pai-agent-frontend/src/api/workflowApi.ts#L11-L26)

章节来源
- [ExecutionController.java:28-32](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L28-L32)
- [WorkflowController.java:25](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L25)
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)
- [executionApi.ts:4-7](file://pai-agent-frontend/src/api/executionApi.ts#L4-L7)
- [workflowApi.ts:11-26](file://pai-agent-frontend/src/api/workflowApi.ts#L11-L26)

## 性能考虑
- SSE 连接超时与并发
  - 默认超时 10 分钟，适合长时间运行的执行任务
  - 建议前端在断线时重试并携带上次事件时间戳（如有）
- 输出数据清洗
  - 大型字段（如 base64 音频）会被清洗，降低消息体积
- 异步执行
  - 触发执行即返回 executionId，避免阻塞
- 并发与资源
  - 异步线程池缓存线程，避免频繁创建销毁
- 最佳实践
  - 前端在收到 EXECUTION_STARTED 后立即订阅 SSE
  - 对 NODE_COMPLETED 的输出做增量处理，避免全量刷新
  - 在高并发场景下限制同时执行的工作流数量

章节来源
- [SseEmitterManager.java:22-42](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L22-L42)
- [GraphRunner.java:273-287](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L273-L287)
- [ExecutionController.java:32](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L32)

## 故障排查指南
- 常见错误与定位
  - 400 Bad Request：检查请求体字段是否正确（如 TTS 的 text 是否为空）
  - 404 Not Found：确认工作流 ID 是否存在
  - 500 Internal Server Error：查看后端日志，关注 GraphRunner 中节点执行异常
- 日志与追踪
  - application.yml 中配置了日志级别，便于定位问题
- 前端调试
  - 使用 executionApi.ts 的 onError 回调捕获 SSE 错误
  - 对事件数据进行容错解析（raw fallback）

章节来源
- [TtsController.java:27-39](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L27-L39)
- [WorkflowController.java:39-41](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L39-L41)
- [GraphRunner.java:131-149](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L131-L149)
- [application.yml:27-31](file://pai-agent-backend/src/main/resources/application.yml#L27-L31)
- [executionApi.ts:72-74](file://pai-agent-frontend/src/api/executionApi.ts#L72-L74)

## 结论
PaiAgent-One 的 API 设计遵循 REST 风格，结合 SSE 实现实时反馈，具备良好的扩展性与可观测性。执行接口支持异步与事件驱动，工作流接口覆盖全生命周期，TTS 接口满足音视频合成需求。建议在生产环境中配合限流、缓存与监控体系，确保稳定与高性能。

## 附录

### API 版本管理与兼容性
- 版本策略
  - 基础路径包含 /v1，便于未来引入 /v2
- 兼容性建议
  - 新增字段采用可选策略，避免破坏既有客户端
  - 变更现有字段需通过新增版本实现平滑过渡

章节来源
- [ExecutionController.java:24](file://pai-agent-backend/src/main/java/com/pai/agent/controller/ExecutionController.java#L24)
- [WorkflowController.java:21](file://pai-agent-backend/src/main/java/com/pai/agent/controller/WorkflowController.java#L21)
- [TtsController.java:15](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L15)

### 认证机制
- 当前实现未内置认证逻辑，建议在网关或过滤器层统一接入 JWT/OAuth2
- 前端 axios 客户端默认不附加鉴权头，可在拦截器中统一注入

章节来源
- [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)

### 参数验证与数据格式
- 请求体均为 JSON，字段命名与类型以 DTO 类为准
- 输入校验
  - TTS 文本必填且非空
  - 执行触发需提供有效的 workflowId
- 数据格式
  - 时间字段使用 ISO-8601 字符串
  - 音频文件为 audio/mpeg 流

章节来源
- [TtsController.java:27-29](file://pai-agent-backend/src/main/java/com/pai/agent/controller/TtsController.java#L27-L29)
- [ExecutionTriggerRequest.java:9-10](file://pai-agent-backend/src/main/java/com/pai/agent/dto/request/ExecutionTriggerRequest.java#L9-L10)
- [application.yml:7-25](file://pai-agent-backend/src/main/resources/application.yml#L7-L25)

### 前端集成指南
- 基础客户端
  - baseURL 设置为 /api/v1
  - 统一错误处理
- 执行流程
  - 先调用触发接口获取 executionId
  - 再订阅 /api/v1/executions/{executionId}/events
  - 根据事件类型更新 UI
- 工作流操作
  - 使用 workflowApi.ts 的 CRUD 方法
- 示例路径
  - [client.ts:3-9](file://pai-agent-frontend/src/api/client.ts#L3-L9)
  - [executionApi.ts:5-77](file://pai-agent-frontend/src/api/executionApi.ts#L5-L77)
  - [workflowApi.ts:11-26](file://pai-agent-frontend/src/api/workflowApi.ts#L11-L26)