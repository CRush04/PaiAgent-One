# LLM 集成系统

<cite>
**本文引用的文件**   
- [LlmClientFactory.java](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java)
- [LlmProvider.java](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmProvider.java)
- [LlmNode.java](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java)
- [AbstractNode.java](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java)
- [INode.java](file://pai-agent-backend/src/main/java/com/pai/agent/node/INode.java)
- [GraphRunner.java](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java)
- [WorkflowNode.java](file://pai-agent-backend/src/main/java/com/pai/agent/model/WorkflowNode.java)
- [application.yml](file://pai-agent-backend/src/main/resources/application.yml)
- [PaiAgentApplication.java](file://pai-agent-backend/src/main/java/com/pai/agent/PaiAgentApplication.java)
- [SseEmitterManager.java](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java)
- [GlobalExceptionHandler.java](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java)
- [AppConfig.java](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java)
- [VolcEngineTtsTool.java](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java)
- [InMemoryWorkflowStore.java](file://pai-agent-backend/src/main/java/com/pai/agent/store/InMemoryWorkflowStore.java)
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
本文件面向 PaiAgent-One 的 LLM 集成系统，系统采用“节点化工作流 + 统一客户端工厂”的架构设计，通过 LLM 客户端工厂与 Spring AI ChatClient 集成，实现对多提供商（OpenAI、DeepSeek、Ollama）的抽象与统一调用。LLM 节点作为工作流中的一个标准节点类型，负责接收上游输入、拼装系统提示词与用户消息、调用统一客户端并返回标准化输出。编排引擎基于拓扑排序驱动节点执行，结合 SSE 实时推送执行状态；全局异常处理器提供统一错误响应；配置文件集中管理提供商密钥与基础地址。

## 项目结构
后端采用 Spring Boot 结构，核心模块划分如下：
- 配置层：应用启动入口、全局异常处理、RestTemplate Bean 注册
- 引擎层：工作流图执行引擎、节点适配与状态管理
- 节点层：统一节点接口与抽象基类，具体节点实现（LLM、工具等）
- LLM 层：LLM 客户端工厂与提供商枚举
- 模型层：工作流节点、边、执行实例等数据模型
- SSE 层：事件推送管理
- 工具层：第三方能力封装（如火山引擎 TTS）

```mermaid
graph TB
subgraph "配置层"
A1["PaiAgentApplication<br/>应用启动"]
A2["GlobalExceptionHandler<br/>全局异常处理"]
A3["AppConfig<br/>RestTemplate Bean"]
end
subgraph "引擎层"
B1["GraphRunner<br/>工作流执行引擎"]
B2["SseEmitterManager<br/>SSE 事件管理"]
end
subgraph "节点层"
C1["INode<br/>节点接口"]
C2["AbstractNode<br/>抽象节点基类"]
C3["LlmNode<br/>LLM 节点"]
end
subgraph "LLM 层"
D1["LlmClientFactory<br/>客户端工厂"]
D2["LlmProvider<br/>提供商枚举"]
end
subgraph "模型层"
E1["WorkflowNode<br/>工作流节点"]
end
subgraph "工具层"
F1["VolcEngineTtsTool<br/>TTS 工具"]
end
A1 --> B1
A2 --> B1
A3 --> F1
B1 --> C1
C1 --> C2
C2 --> C3
C3 --> D1
D1 --> D2
B1 --> B2
B1 --> E1
B1 --> F1
```

图表来源
- [PaiAgentApplication.java:1-13](file://pai-agent-backend/src/main/java/com/pai/agent/PaiAgentApplication.java#L1-L13)
- [GlobalExceptionHandler.java:1-32](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L1-L32)
- [AppConfig.java:1-14](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L1-L14)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)
- [INode.java:1-21](file://pai-agent-backend/src/main/java/com/pai/agent/node/INode.java#L1-L21)
- [AbstractNode.java:1-57](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java#L1-L57)
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [LlmProvider.java:1-8](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmProvider.java#L1-L8)
- [WorkflowNode.java:1-31](file://pai-agent-backend/src/main/java/com/pai/agent/model/WorkflowNode.java#L1-L31)
- [VolcEngineTtsTool.java:1-182](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L1-L182)

章节来源
- [PaiAgentApplication.java:1-13](file://pai-agent-backend/src/main/java/com/pai/agent/PaiAgentApplication.java#L1-L13)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)

## 核心组件
- LLM 客户端工厂：负责根据提供商返回统一的 ChatClient 实例，当前版本默认构建 Spring AI 自动配置的客户端，预留多提供商注册扩展点。
- LLM 节点：作为工作流节点，读取配置中的提供商、模型、系统提示词与温度等参数，组装 prompt 并调用 ChatClient 获取回复，输出标准化结果。
- 图执行引擎：基于拓扑排序调度节点执行，维护节点状态与执行记录，通过 SSE 推送节点开始/完成/失败以及整体执行事件。
- 统一节点接口与抽象基类：定义节点类型标识与执行模板方法，提供配置安全读取与统一异常捕获。
- 配置与环境变量：通过 application.yml 集中管理 OpenAI/DeepSeek 基础地址、模型与温度等参数，同时支持 VolcEngine TTS 的密钥与默认参数。
- 全局异常处理：对非法参数与通用异常进行统一响应，便于前端与调用方识别错误码与信息。
- SSE 事件管理：维护执行 ID 到 SSE 连接的映射，发送节点与执行级事件，并在完成后清理连接。
- 工具集成：示例包含火山引擎 TTS 工具，演示如何在节点体系中接入第三方能力。

章节来源
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [AbstractNode.java:1-57](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java#L1-L57)
- [INode.java:1-21](file://pai-agent-backend/src/main/java/com/pai/agent/node/INode.java#L1-L21)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)
- [GlobalExceptionHandler.java:1-32](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L1-L32)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)
- [VolcEngineTtsTool.java:1-182](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L1-L182)

## 架构总览
系统采用“配置即客户端”的思路：通过 Spring AI 的自动配置与 ChatClient.Builder，将 OpenAI/DeepSeek/Ollama 等提供商的差异隐藏在客户端内部。LLM 节点仅关注“输入 → 输出”，通过工厂按提供商选择客户端，从而实现多提供商的统一调用。

```mermaid
graph TB
subgraph "配置与客户端"
CFG["application.yml<br/>提供商基础配置"]
FAC["LlmClientFactory<br/>按提供商返回 ChatClient"]
SPR["Spring AI ChatClient<br/>OpenAI/DeepSeek/Ollama 适配"]
end
subgraph "节点与编排"
LLM["LlmNode<br/>LLM 节点"]
ENG["GraphRunner<br/>工作流执行引擎"]
SSE["SseEmitterManager<br/>事件推送"]
end
CFG --> FAC
FAC --> SPR
LLM --> SPR
ENG --> LLM
ENG --> SSE
```

图表来源
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)

## 详细组件分析

### LLM 客户端工厂与提供商抽象
- 设计模式：工厂模式。对外暴露 getClient/getDefaultClient，内部持有 ChatClient.Builder，未来可扩展多提供商注册与路由。
- 多提供商支持：通过 LlmProvider 枚举声明支持的提供商集合，为后续按提供商选择客户端提供基础。
- 动态客户端创建：当前版本统一返回默认客户端；扩展时可在工厂内按提供商返回不同配置的 ChatClient。

```mermaid
classDiagram
class LlmClientFactory {
+getClient(provider) ChatClient
+getDefaultClient() ChatClient
}
class LlmProvider {
<<enum>>
+OPENAI
+DEEPSEEK
+OLLAMA
}
LlmClientFactory ..> LlmProvider : "使用"
```

图表来源
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [LlmProvider.java:1-8](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmProvider.java#L1-L8)

章节来源
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [LlmProvider.java:1-8](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmProvider.java#L1-L8)

### LLM 节点的集成与调用流程
- 参数传递：从节点配置读取提供商、模型、系统提示词与温度；从上游输入读取用户消息；校验输入非空。
- 调用链路：通过工厂获取 ChatClient，设置系统提示词与用户消息，调用客户端并提取内容。
- 输出标准化：将响应文本、原始输入与提供商信息写入输出 Map，供下游节点使用。

```mermaid
sequenceDiagram
participant GR as "GraphRunner"
participant LN as "LlmNode"
participant FAC as "LlmClientFactory"
participant CC as "ChatClient"
GR->>LN : "execute(input)"
LN->>LN : "读取配置与上游输入"
LN->>FAC : "getClient(provider)"
FAC-->>LN : "ChatClient"
LN->>CC : "prompt().system().user().call()"
CC-->>LN : "content()"
LN-->>GR : "标准化输出"
```

图表来源
- [GraphRunner.java:104-108](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L104-L108)
- [LlmNode.java:34-64](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L34-L64)
- [LlmClientFactory.java:25-28](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L25-L28)

章节来源
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)

### 统一节点接口与抽象基类
- 接口职责：定义节点类型标识与执行契约，屏蔽具体实现细节。
- 抽象基类：提供模板方法 execute，封装日志、异常捕获与配置安全读取；子类仅需实现 doExecute。

```mermaid
classDiagram
class INode {
+getTypeId() String
+execute(input) Map
}
class AbstractNode {
-nodeId String
-nodeType String
-config Map
+execute(input) Map
#doExecute(input) Map
#getConfigString(key, default) String
#getConfigDouble(key, default) Double
}
class LlmNode
INode <|.. AbstractNode
AbstractNode <|-- LlmNode
```

图表来源
- [INode.java:1-21](file://pai-agent-backend/src/main/java/com/pai/agent/node/INode.java#L1-L21)
- [AbstractNode.java:1-57](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java#L1-L57)
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)

章节来源
- [INode.java:1-21](file://pai-agent-backend/src/main/java/com/pai/agent/node/INode.java#L1-L21)
- [AbstractNode.java:1-57](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java#L1-L57)

### 工作流编排与事件推送
- 拓扑排序：基于入度与邻接表实现 Kahn 算法，确保有向无环图按依赖顺序执行。
- 节点执行：适配上游输出到节点输入，执行后写回状态并记录耗时；任一节点失败即终止后续执行。
- 事件推送：通过 SSE 推送节点开始/完成/失败与整体执行完成/失败事件，前端可实时订阅。

```mermaid
flowchart TD
START(["开始执行"]) --> INIT["初始化状态与映射"]
INIT --> SORT["Kahn 拓扑排序"]
SORT --> LOOP{"遍历节点"}
LOOP --> |输入适配| EXEC["创建节点并执行"]
EXEC --> WRITE["写回状态与记录"]
WRITE --> SSE["推送节点事件"]
SSE --> NEXT["下一个节点"]
NEXT --> LOOP
LOOP --> |失败| FAIL["记录错误并终止"]
LOOP --> |完成| DONE["汇总执行实例并推送完成事件"]
FAIL --> CLEAN["关闭 SSE 连接"]
DONE --> CLEAN
CLEAN --> END(["结束"])
```

图表来源
- [GraphRunner.java:37-191](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L37-L191)
- [SseEmitterManager.java:44-61](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L44-L61)

章节来源
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [SseEmitterManager.java:1-83](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L1-L83)

### 配置管理、认证与限流策略
- 配置管理：通过 application.yml 集中管理 OpenAI/DeepSeek 基础地址、模型、温度与最大 token 数等；TTS 参数独立配置。
- 认证机制：OpenAI/DeepSeek 使用 API Key；火山引擎 TTS 使用 Bearer;token 形式的 Authorization 头。
- 限流策略：当前未见显式限流实现。建议在客户端层引入速率限制与并发控制，或在网关/代理层实施限流。

章节来源
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)
- [VolcEngineTtsTool.java:87-91](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L87-L91)

### 错误处理、重试与监控告警
- 错误处理：节点执行异常由抽象基类捕获并向上抛出；全局异常处理器统一返回错误码与信息。
- 重试机制：当前未见自动重试逻辑。建议在客户端层或调用侧增加指数退避重试，针对网络瞬时错误与 429/5xx 场景。
- 监控告警：SSE 事件可用于前端可视化监控；建议补充指标埋点（耗时、错误率、QPS）与日志分级。

章节来源
- [AbstractNode.java:24-34](file://pai-agent-backend/src/main/java/com/pai/agent/node/AbstractNode.java#L24-L34)
- [GlobalExceptionHandler.java:14-31](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L14-L31)

### 集成新 LLM 提供商指南
- 步骤一：在提供商枚举中新增提供商常量。
- 步骤二：在客户端工厂中扩展按提供商返回客户端的分支逻辑，或注册对应 ChatClient Bean。
- 步骤三：在 LLM 节点配置中支持该提供商的模型与参数键位。
- 步骤四：在配置文件中添加该提供商的基础地址、API Key 等必要参数。
- 步骤五：编写单元测试覆盖调用路径与异常场景；评估性能并进行压测优化。

章节来源
- [LlmProvider.java:1-8](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmProvider.java#L1-L8)
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)

## 依赖分析
- 组件耦合：GraphRunner 依赖 LLM 客户端工厂与工具、SSE 管理器；LlmNode 依赖工厂；工厂依赖 Spring AI ChatClient Builder。
- 外部依赖：Spring AI OpenAI Starter、RestTemplate、SSE 支持。
- 可能的循环依赖：当前未发现直接循环依赖；注意在工厂中避免对具体提供商 Bean 的直接注入，保持解耦。

```mermaid
graph LR
GR["GraphRunner"] --> FAC["LlmClientFactory"]
GR --> SSE["SseEmitterManager"]
GR --> TTS["VolcEngineTtsTool"]
LN["LlmNode"] --> FAC
FAC --> CC["ChatClient.Builder"]
APP["PaiAgentApplication"] --> GR
APP --> GEX["GlobalExceptionHandler"]
APP --> AC["AppConfig"]
```

图表来源
- [GraphRunner.java:26-28](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L26-L28)
- [LlmNode.java:21-26](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L21-L26)
- [LlmClientFactory.java:19](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L19)
- [PaiAgentApplication.java:1-13](file://pai-agent-backend/src/main/java/com/pai/agent/PaiAgentApplication.java#L1-L13)
- [GlobalExceptionHandler.java:1-32](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L1-L32)
- [AppConfig.java:1-14](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L1-L14)
- [VolcEngineTtsTool.java:50-51](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L50-L51)

章节来源
- [GraphRunner.java:1-297](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L1-L297)
- [LlmNode.java:1-66](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L1-L66)
- [LlmClientFactory.java:1-35](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L1-L35)
- [PaiAgentApplication.java:1-13](file://pai-agent-backend/src/main/java/com/pai/agent/PaiAgentApplication.java#L1-L13)
- [GlobalExceptionHandler.java:1-32](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L1-L32)
- [AppConfig.java:1-14](file://pai-agent-backend/src/main/java/com/pai/agent/config/AppConfig.java#L1-L14)
- [VolcEngineTtsTool.java:1-182](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L1-L182)

## 性能考虑
- 客户端复用：ChatClient.Builder 构建的客户端应复用，避免频繁重建。
- 请求批量化：对多轮对话或批量任务可合并请求，减少网络往返。
- 缓存策略：对热点提示词与常用参数进行缓存；TTS 已内置内存缓存音频字节。
- 超时与重试：为外部调用设置合理超时与指数退避重试，避免雪崩效应。
- SSE 大字段过滤：已对大字符串进行裁剪，避免 SSE 消息过大影响传输。

章节来源
- [GraphRunner.java:273-287](file://pai-agent-backend/src/main/java/com/pai/agent/engine/GraphRunner.java#L273-L287)
- [VolcEngineTtsTool.java:47-48](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L47-L48)

## 故障排查指南
- 输入为空：LLM 节点会校验用户消息是否为空，抛出非法参数异常；检查上游节点输出与工作流连接。
- 客户端获取：工厂当前统一返回默认客户端；若需要按提供商区分，请扩展工厂逻辑。
- SSE 连接：若前端无法收到事件，检查 SSE 管理器是否正确创建与完成；查看日志中的超时/错误回调。
- 异常响应：非法参数返回 400，其他异常返回 500；前端可根据错误码进行提示与重试。
- TTS 失败：检查火山引擎 API Key、授权头格式与文本长度限制；确认返回码与音频数据完整性。

章节来源
- [LlmNode.java:42-44](file://pai-agent-backend/src/main/java/com/pai/agent/node/LlmNode.java#L42-L44)
- [LlmClientFactory.java:25-28](file://pai-agent-backend/src/main/java/com/pai/agent/llm/LlmClientFactory.java#L25-L28)
- [SseEmitterManager.java:21-42](file://pai-agent-backend/src/main/java/com/pai/agent/sse/SseEmitterManager.java#L21-L42)
- [GlobalExceptionHandler.java:14-31](file://pai-agent-backend/src/main/java/com/pai/agent/config/GlobalExceptionHandler.java#L14-L31)
- [VolcEngineTtsTool.java:100-146](file://pai-agent-backend/src/main/java/com/pai/agent/tool/VolcEngineTtsTool.java#L100-L146)

## 结论
本系统通过“统一客户端工厂 + 节点化工作流”的设计，实现了对多提供商 LLM 的抽象与统一调用。当前版本聚焦 MVP 能力，具备良好的扩展性：可在工厂层扩展多提供商客户端，在节点层新增更多节点类型，并通过配置文件与 SSE 事件实现灵活的运行时管理。建议后续完善限流、重试与监控告警机制，以满足生产级稳定性要求。

## 附录
- 数据模型：工作流节点包含类型、标签、配置与画布位置；执行实例记录每个节点的状态、输入输出与耗时。
- 工具存储：工作流定义采用内存存储，适合开发与演示；生产环境建议替换为持久化存储实现。

章节来源
- [WorkflowNode.java:1-31](file://pai-agent-backend/src/main/java/com/pai/agent/model/WorkflowNode.java#L1-L31)
- [InMemoryWorkflowStore.java:1-37](file://pai-agent-backend/src/main/java/com/pai/agent/store/InMemoryWorkflowStore.java#L1-L37)