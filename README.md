# 🤖 PaiAgent-One

> 全栈 AI Agent 工作流编排平台 — 从可视化流程设计到后端引擎执行、再到 TTS 音频输出的完整链路

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-green.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61dafb.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178c6.svg)](https://www.typescriptlang.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## 📖 项目简介

PaiAgent-One 是一个**全栈 AI Agent 工作流编排平台**，核心演示场景为 **"AI 播客生成器"**：用户输入任意文本，经 AI 大模型改写后合成为播客音频并实时播放。

**主要特性：**

- 🎨 **可视化流程编辑器** — 基于 React Flow 的拖拽式画布，支持节点自由编排
- ⚡ **实时执行反馈** — SSE (Server-Sent Events) 推送每个节点的执行状态
- 🧠 **大模型集成** — 通过 Spring AI 接入 DeepSeek / OpenAI / Ollama 等多种 LLM
- 🎙️ **语音合成** — 集成火山引擎 TTS，支持多种音色选择
- 🔄 **异步执行引擎** — 自定义 GraphRunner，基于 Kahn 拓扑排序的有向图执行
- 📊 **调试面板** — 实时展示执行时间线，支持音频预览

## 🏗️ 系统架构

```
┌─────────────────────────────────────────────────┐
│                 L4 · API 层                      │
│   REST API (工作流CRUD)  │  SSE 实时事件流       │
│   TTS 音频代理接口       │  工作流执行触发       │
├─────────────────────────────────────────────────┤
│                 L3 · 编排层                      │
│   GraphRunner（Kahn拓扑排序）│ StateManager      │
│   NodeAdapter（I/O适配）   │ SseEmitterManager   │
├─────────────────────────────────────────────────┤
│                 L2 · 节点执行层                  │
│   InputNode  │  LlmNode  │  ToolNode  │ EndNode  │
├─────────────────────────────────────────────────┤
│                 L1 · 模型调用层                  │
│   Spring AI → OpenAI / DeepSeek / Ollama         │
│   VolcEngineTtsTool → 火山引擎 TTS HTTP API      │
└─────────────────────────────────────────────────┘
```

## 🛠️ 技术栈

| 模块 | 技术选型 |
|------|----------|
| 后端框架 | Spring Boot 3.2.5 + Java 17 |
| 大模型接入 | Spring AI 1.0.0-M6（OpenAI 兼容接口） |
| TTS 合成 | 火山引擎语音合成 HTTP V1 API |
| 前端框架 | React 18 + Vite 5 + TypeScript |
| 流程画布 | @xyflow/react（React Flow v12） |
| UI 组件库 | Ant Design 5 |
| 全局状态 | Zustand 5 |
| 实时通信 | SSE（Server-Sent Events） |

## 🚀 快速开始

### 环境要求

| 工具 | 版本要求 |
|------|----------|
| Java | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| npm | 9+ |

### 1. 配置 API Key

在使用前需要配置以下环境变量：

```bash
# 大模型配置（推荐使用 DeepSeek）
export OPENAI_API_KEY="sk-your-api-key"
export OPENAI_BASE_URL="https://api.deepseek.com"
export AI_MODEL="deepseek-chat"

# 火山引擎 TTS 配置
export VOLCENGINE_TTS_APP_ID="your-app-id"
export VOLCENGINE_TTS_ACCESS_TOKEN="your-access-token"
```

> 💡 **提示：** 可以将上述配置写入 `~/.zshrc` 或 `~/.bashrc` 以永久生效

### 2. 一键启动（推荐）

```bash
# 克隆项目
git clone https://github.com/CRush04/PaiAgent-One.git
cd PaiAgent-One

# 一键启动后端和前端
./start.sh
```

### 3. 手动启动

**后端服务（端口 8080）：**

```bash
cd pai-agent-backend

# macOS 需要指定 Java 17
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  mvn spring-boot:run
```

**前端服务（端口 5173）：**

```bash
cd pai-agent-frontend
npm install
npm run dev
```

### 4. 访问应用

打开浏览器访问：**http://localhost:5173**

## 📖 使用指南

### 界面布局

```
┌──────────┬───────────────────────────────────┬─────────┐
│          │          顶部导航栏                 │         │
│          │  [🤖 PaiAgent]  工作流名称  [保存] [调试] │    │
│  左侧    ├───────────────────────────────────┤         │
│  节点库  │                                   │         │
│          │        React Flow 画布              │         │
│  ──────  │    ┌──────┐  ┌──────┐  ┌──────┐  │         │
│  🤖 大模型│    │输入  │→ │ LLM  │→ │ TTS  │  │         │
│  节点    │    └──────┘  └──────┘  └──────┘  │         │
│          │                     ↓             │         │
│  🎙️ 音频 │               ┌──────┐            │         │
│  合成工具 │               │ 结束  │            │         │
│          │               └──────┘            │         │
└──────────┴───────────────────────────────────┘
```

### 操作步骤

1. **拖拽节点** — 从左侧面板拖拽节点到画布
2. **连接节点** — 将鼠标悬停在节点右侧的 Handle 上，拖拽到下一个节点
3. **保存工作流** — 点击顶部「保存」按钮
4. **调试执行** — 点击右上角「调试」按钮，输入文本后开始执行
5. **查看结果** — 执行完成后自动播放 AI 生成的播客音频

### 画布操作

| 操作 | 说明 |
|------|------|
| 鼠标滚轮 | 缩放画布 |
| 拖动画布空白处 | 平移视图 |
| 连接节点 | 从节点右侧 Handle 拖拽到下一个节点 |
| Delete 键 | 删除选中的节点或连线 |

## 📡 API 接口

基础路径：`http://localhost:8080/api/v1`

### 工作流管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/workflows` | 列出所有工作流 |
| GET | `/workflows/{id}` | 获取工作流详情 |
| POST | `/workflows` | 创建工作流 |
| PUT | `/workflows/{id}` | 更新工作流 |
| DELETE | `/workflows/{id}` | 删除工作流 |

### 执行控制

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/executions` | 触发执行，返回 `executionId` |
| GET | `/executions/{id}/events` | 订阅 SSE 实时事件流 |

### TTS 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/tts/synthesize` | 直接合成音频，返回 `audioId` |
| GET | `/tts/audio/{audioId}` | 下载/播放合成音频（mp3） |

**触发执行示例：**

```bash
curl -X POST http://localhost:8080/api/v1/executions \
  -H "Content-Type: application/json" \
  -d '{
    "workflowId": "default-podcast-workflow",
    "inputs": {"text": "介绍一下人工智能的发展历程"}
  }'
```

## 📂 项目结构

```
PaiAgent-One/
├── start.sh                          # 一键启动脚本
├── pai-agent-backend/                # Spring Boot 后端（端口 8080）
│   ├── pom.xml
│   └── src/main/java/com/pai/agent/
│       ├── controller/               # REST API 控制器
│       ├── engine/                   # 工作流执行引擎
│       ├── node/                     # 节点实现（Input/LLM/Tool/End）
│       ├── tool/                     # 工具集成（TTS等）
│       ├── llm/                      # 大模型调用
│       ├── model/                    # 领域模型
│       ├── store/                    # 数据存储（内存）
│       └── sse/                      # SSE 事件推送
│
└── pai-agent-frontend/               # React 前端（端口 5173）
    └── src/
        ├── api/                      # API 客户端
        ├── store/                    # Zustand 全局状态
        ├── pages/Editor/             # 编辑器页面
        │   ├── components/
        │   │   ├── NodePanel/        # 左侧节点面板
        │   │   ├── FlowCanvas/       # React Flow 画布
        │   │   └── DebugDrawer/      # 右侧调试抽屉
        │   └── hooks/                # 自定义 Hooks
        └── components/AudioPlayer/   # 音频播放器
```

## 🔧 配置说明

### 大模型配置

编辑 `pai-agent-backend/src/main/resources/application.yml`：

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      base-url: ${OPENAI_BASE_URL}
      chat:
        options:
          model: ${AI_MODEL:deepseek-chat}
          temperature: 0.7
```

### 支持的 TTS 音色

| 音色名 | 说明 |
|--------|------|
| zh_female_cancan_mars_bigtts | 粲粲（女声·温柔，默认） |
| zh_male_qn_qingse | 青涩青年（男声） |
| zh_female_shuangkuaishuoshi | 爽快思思（女声） |
| zh_male_zhhq | 磁性男声 |

## ❓ 常见问题

<details>
<summary><strong>Q: 后端启动失败，提示 JAVA_HOME 错误</strong></summary>

macOS 上 Maven 默认使用系统 Java 版本，需要手动指定 Java 17：

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  mvn spring-boot:run
```

</details>

<details>
<summary><strong>Q: 执行工作流时 LLM 节点失败</strong></summary>

检查 API Key 是否正确配置：

```bash
echo $OPENAI_API_KEY
echo $OPENAI_BASE_URL
```

</details>

<details>
<summary><strong>Q: TTS 节点失败</strong></summary>

检查火山引擎配置：

```bash
echo $VOLCENGINE_TTS_APP_ID
echo $VOLCENGINE_TTS_ACCESS_TOKEN
```

常见错误码：
- `4001` — 认证失败，检查 Access Token
- `4003` — AppID 无效，检查 App ID
- `4040` — 服务未开通，请先到火山引擎开通语音合成服务

</details>

<details>
<summary><strong>Q: 重启后工作流数据丢失</strong></summary>

当前版本使用内存存储（MVP），重启后数据会清空。系统会自动重新加载默认工作流，已生成的音频链接会失效，只需重新执行即可。

</details>

## 🗺️ 后续规划

- [ ] 数据持久化（MySQL/PostgreSQL + JPA）
- [ ] TTS 升级（V3 SSE 流式接口，边合成边播放）
- [ ] 多引擎支持（LangGraph4j 等）
- [ ] 节点扩展（RAG 节点、Human 节点、条件分支节点）
- [ ] 多工作流管理（列表页、版本管理）
- [ ] 用户认证（Spring Security + JWT）
- [ ] 音频文件服务（OSS/MinIO 对象存储）

## 📄 License

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📧 联系

如有问题，请通过 GitHub Issues 反馈。

---

**⭐ 如果这个项目对你有帮助，请给一个 Star！**
