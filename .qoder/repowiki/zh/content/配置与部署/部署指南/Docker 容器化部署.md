# Docker 容器化部署

<cite>
**本文引用的文件**
- [application.yml](file://pai-agent-backend/src/main/resources/application.yml)
- [pom.xml](file://pai-agent-backend/pom.xml)
- [package.json](file://pai-agent-frontend/package.json)
- [start.sh](file://start.sh)
- [DefaultWorkflowInitializer.java](file://pai-agent-backend/src/main/java/com/pai/agent/config/DefaultWorkflowInitializer.java)
- [InMemoryWorkflowStore.java](file://pai-agent-backend/src/main/java/com/pai/agent/store/InMemoryWorkflowStore.java)
- [ToolNode.java](file://pai-agent-backend/src/main/java/com/pai/agent/node/ToolNode.java)
- [workflow.ts](file://pai-agent-frontend/src/types/workflow.ts)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖关系分析](#依赖关系分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本指南面向 PaiAgent-One 的容器化部署，提供后端（Spring Boot）与前端（Vite/React）的 Dockerfile 多阶段构建方案、Docker Compose 编排建议、容器网络与卷挂载最佳实践、环境变量传递策略，以及容器运行监控与日志收集的配置思路。文档同时结合项目实际配置文件，确保方案可落地且与现有代码一致。

## 项目结构
PaiAgent-One 采用前后端分离架构：
- 后端：Spring Boot 应用，默认监听 8080 端口，使用 Maven 构建。
- 前端：Vite + React 应用，开发时默认监听 5173 端口。
- 启动脚本：提供本地开发一键启动后端与前端的服务组合方式。

```mermaid
graph TB
subgraph "后端服务"
BE["Spring Boot 应用<br/>端口 8080"]
end
subgraph "前端服务"
FE["Vite/React 应用<br/>端口 5173"]
end
subgraph "外部依赖"
LLM["大模型服务<br/>OpenAI 兼容接口"]
TTS["火山引擎 TTS 服务"]
end
FE --> BE
BE --> LLM
BE --> TTS
```

**章节来源**
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)
- [pom.xml:1-111](file://pai-agent-backend/pom.xml#L1-L111)
- [package.json:1-30](file://pai-agent-frontend/package.json#L1-L30)
- [start.sh:1-57](file://start.sh#L1-L57)

## 核心组件
- 后端应用
  - 默认端口：8080
  - 关键依赖：Spring Web、Spring AI OpenAI Starter、Jackson、Lombok
  - 环境变量：OPENAI_API_KEY、OPENAI_BASE_URL、AI_MODEL、VOLCENGINE_TTS_APP_ID、VOLCENGINE_TTS_ACCESS_TOKEN
- 前端应用
  - 开发端口：5173
  - 依赖：React、Ant Design、Zustand、Axios、@xyflow/react
- 默认工作流初始化
  - 启动时预置包含 InputNode → LlmNode → ToolNode(TTS) → EndNode 的工作流模板
- 内存工作流存储
  - 使用并发 Map 存储工作流定义，便于演示与开发
- 工具节点分发
  - 根据配置中的 toolName 将执行分发至具体工具实现

**章节来源**
- [application.yml:1-31](file://pai-agent-backend/src/main/resources/application.yml#L1-L31)
- [pom.xml:25-58](file://pai-agent-backend/pom.xml#L25-L58)
- [DefaultWorkflowInitializer.java:18-55](file://pai-agent-backend/src/main/java/com/pai/agent/config/DefaultWorkflowInitializer.java#L18-L55)
- [InMemoryWorkflowStore.java:12-37](file://pai-agent-backend/src/main/java/com/pai/agent/store/InMemoryWorkflowStore.java#L12-L37)
- [ToolNode.java:9-45](file://pai-agent-backend/src/main/java/com/pai/agent/node/ToolNode.java#L9-L45)
- [workflow.ts:1-39](file://pai-agent-frontend/src/types/workflow.ts#L1-L39)

## 架构总览
下图展示容器化后的典型部署形态：后端容器暴露 8080 端口；前端通过反向代理或直接访问后端；后端按需调用外部 LLM 与 TTS 服务。

```mermaid
graph TB
subgraph "容器网络"
subgraph "后端容器"
BE_PORT["8080/tcp"]
end
subgraph "前端容器"
FE_PORT["5173/tcp"]
end
subgraph "外部服务"
LLM["OpenAI 兼容接口"]
TTS["火山引擎 TTS 接口"]
end
end
FE_PORT --> BE_PORT
BE_PORT --> LLM
BE_PORT --> TTS
```

[此图为概念性架构示意，不直接映射具体源码文件，故无图表来源]

## 详细组件分析

### 后端容器化设计
- 基础镜像选择
  - 使用官方 JDK 17 运行时镜像作为最终运行基础，确保二进制可执行与最小化运行时体积。
- 多阶段构建
  - 阶段一：使用 Maven 构建生产包（跳过测试），输出可执行 JAR。
  - 阶段二：仅复制 JAR 到运行时镜像，不携带构建工具，显著减小镜像体积。
- 端口与健康检查
  - 对外暴露 8080 端口；可选添加健康检查探针以配合编排平台。
- 环境变量注入
  - 通过 Docker 环境变量传入 OPENAI_API_KEY、OPENAI_BASE_URL、AI_MODEL、VOLCENGINE_TTS_APP_ID、VOLCENGINE_TTS_ACCESS_TOKEN，与后端配置保持一致。
- 日志与安全
  - 建议将日志输出到 stdout/stderr，便于容器日志收集；敏感信息通过环境变量管理，避免硬编码。

```mermaid
flowchart TD
Start(["开始"]) --> BuildStage["阶段一：构建<br/>Maven 打包跳过测试"]
BuildStage --> RuntimeStage["阶段二：运行时<br/>复制 JAR 至运行时镜像"]
RuntimeStage --> EnvInject["注入环境变量<br/>OPENAI_* / VOLCENGINE_*"]
EnvInject --> ExposePort["暴露 8080 端口"]
ExposePort --> HealthCheck["可选健康检查"]
HealthCheck --> End(["结束"])
```

[此图为流程示意，不直接映射具体源码文件，故无图表来源]

**章节来源**
- [pom.xml:79-109](file://pai-agent-backend/pom.xml#L79-L109)
- [application.yml:4-31](file://pai-agent-backend/src/main/resources/application.yml#L4-L31)

### 前端容器化设计
- 基础镜像与构建
  - 使用轻量 Nginx 或 Node.js 构建产物静态文件镜像；若使用 Nginx，建议启用 gzip/缓存头以提升性能。
- 构建与产物
  - 使用 npm run build 生成静态资源；将 dist 目录挂载到 Nginx 的静态目录。
- 端口与反向代理
  - 前端容器对外暴露 80 端口；在编排中由反向代理统一入口，或直接暴露给浏览器访问。
- 与后端通信
  - 前端通过相对路径或环境变量配置的后端地址访问后端 API；在容器网络中可通过服务名进行解析。

```mermaid
flowchart TD
Dev(["开发模式 5173"]) --> ProdBuild["生产构建<br/>npm run build"]
ProdBuild --> StaticFiles["生成 dist 静态文件"]
StaticFiles --> Nginx["Nginx 提供静态服务<br/>端口 80"]
Nginx --> Users["浏览器访问"]
```

[此图为流程示意，不直接映射具体源码文件，故无图表来源]

**章节来源**
- [package.json:6-11](file://pai-agent-frontend/package.json#L6-L11)

### Docker Compose 编排建议
- 服务定义
  - backend：映射 8080 端口；挂载必要配置（如 application.yml 可通过环境变量替代）；注入环境变量。
  - frontend：映射 80 端口；挂载 dist；与 backend 在同一网络内通信。
  - 反向代理（可选）：统一入口，转发前端静态资源与后端 API。
- 网络与卷
  - 自定义桥接网络，使服务间通过服务名互通。
  - 卷挂载用于持久化数据（如工作流存储）或热更新前端静态资源。
- 环境变量
  - 通过 env 文件集中管理 OPENAI_* 与 VOLCENGINE_* 变量，避免明文写入 Compose 文件。

```mermaid
graph TB
subgraph "Docker Compose 网络"
subgraph "backend 服务"
BE["容器：8080"]
end
subgraph "frontend 服务"
FE["容器：80"]
end
subgraph "反向代理"
RP["统一入口"]
end
end
RP --> FE
RP --> BE
```

[此图为概念性编排示意，不直接映射具体源码文件，故无图表来源]

**章节来源**
- [application.yml:4-31](file://pai-agent-backend/src/main/resources/application.yml#L4-L31)
- [package.json:6-11](file://pai-agent-frontend/package.json#L6-L11)

### 容器网络、卷挂载与环境变量最佳实践
- 网络
  - 使用自定义桥接网络，服务间通过服务名互访；避免使用 host 网络降低可移植性。
- 卷
  - 前端：挂载 dist 目录以便热更新；或在 CI 中构建后只挂载只读静态目录。
  - 后端：如需持久化工作流，挂载 InMemoryWorkflowStore 替代实现的持久化目录。
- 环境变量
  - 通过 env 文件注入 OPENAI_API_KEY、OPENAI_BASE_URL、AI_MODEL、VOLCENGINE_TTS_APP_ID、VOLCENGINE_TTS_ACCESS_TOKEN。
  - 避免在镜像层硬编码密钥；生产环境建议使用机密管理工具。

**章节来源**
- [application.yml:4-31](file://pai-agent-backend/src/main/resources/application.yml#L4-L31)
- [InMemoryWorkflowStore.java:12-37](file://pai-agent-backend/src/main/java/com/pai/agent/store/InMemoryWorkflowStore.java#L12-L37)

### 容器运行监控与日志收集
- 日志
  - Spring Boot 输出到 stdout/stderr，便于 Docker 日志驱动采集；可配置日志级别与格式。
- 健康检查
  - 在 Compose 中添加 healthcheck，探测后端 /actuator/health（如启用 Actuator）。
- 监控
  - 结合 Prometheus/Grafana 或云厂商监控方案，采集容器 CPU/内存/网络指标与应用指标。

**章节来源**
- [application.yml:27-31](file://pai-agent-backend/src/main/resources/application.yml#L27-L31)
- [pom.xml:25-58](file://pai-agent-backend/pom.xml#L25-L58)

## 依赖关系分析
后端对 LLM 与 TTS 的依赖通过配置文件注入，前端通过 API 与后端交互。

```mermaid
graph LR
FE["前端应用"] --> API["后端 API"]
API --> LLM["OpenAI 兼容接口"]
API --> TTS["火山引擎 TTS 接口"]
```

[此图为概念性依赖示意，不直接映射具体源码文件，故无图表来源]

**章节来源**
- [application.yml:8-25](file://pai-agent-backend/src/main/resources/application.yml#L8-L25)
- [workflow.ts:17-25](file://pai-agent-frontend/src/types/workflow.ts#L17-L25)

## 性能考虑
- 镜像体积
  - 多阶段构建仅保留运行时所需文件，减少镜像层数与体积。
- 启动时间
  - 运行时镜像直接执行 JAR，避免重复安装依赖；前端静态文件由 Nginx 提供，响应更快。
- 资源限制
  - 在 Compose 中设置 CPU/内存限制，避免资源争用。
- 缓存与压缩
  - 前端静态资源启用 gzip/缓存头；后端合理设置日志级别，避免过多 IO。

[本节为通用指导，不直接分析具体文件，故无章节来源]

## 故障排查指南
- 端口占用
  - 确认宿主机 8080/80 端口未被占用；或在 Compose 中修改映射端口。
- 环境变量缺失
  - 若未设置 OPENAI_API_KEY/VOLCENGINE_TTS_APP_ID，后端相关功能将不可用；检查 env 文件与注入方式。
- CORS 与跨域
  - 如前端直连后端，需在后端开启跨域支持；或通过反向代理统一处理。
- 日志定位
  - 查看容器日志输出，确认 Spring 日志级别与异常堆栈；关注 LLM/TTS 请求失败原因。

**章节来源**
- [application.yml:8-25](file://pai-agent-backend/src/main/resources/application.yml#L8-L25)
- [start.sh:14-24](file://start.sh#L14-L24)

## 结论
通过多阶段构建的 Docker 方案与合理的 Compose 编排，PaiAgent-One 可实现前后端快速容器化部署。结合环境变量注入、网络与卷挂载最佳实践，以及日志与健康检查配置，可在生产环境中获得稳定、可观测的运行体验。

## 附录
- 快速验证
  - 启动后访问前端页面与后端 API，确认默认工作流可用；检查日志中是否出现 LLM/TTS 请求记录。
- 扩展建议
  - 引入数据库持久化工作流存储；增加反向代理与 SSL 终止；配置自动扩缩容与滚动更新策略。

[本节为通用建议，不直接分析具体文件，故无章节来源]