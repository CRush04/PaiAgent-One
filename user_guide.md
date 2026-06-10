# PaiAgent-One 用户使用手册

## 一、环境准备

### 1.1 必要工具

| 工具 | 版本要求 | 说明 |
|------|----------|------|
| Java | 17（推荐 Homebrew 安装的 OpenJDK 17） | 后端运行环境 |
| Maven | 3.8+ | 后端构建工具 |
| Node.js | 18+ | 前端运行环境 |
| npm | 9+ | 前端包管理 |

### 1.2 检查环境

```bash
# 检查 Java 17 是否存在
ls /opt/homebrew/opt/openjdk@17

# 检查 Node.js
node -v

# 检查 npm
npm -v
```

---

## 二、API Key 配置

使用前需申请以下两个服务的密钥：

### 2.1 大模型 API Key（选其一）

**推荐：DeepSeek（兼容 OpenAI 接口，价格低廉）**
- 申请地址：https://platform.deepseek.com
- 申请后得到：`api_key`

**或：OpenAI**
- 申请地址：https://platform.openai.com
- 申请后得到：`api_key`

### 2.2 火山引擎 TTS（语音合成）

- 申请地址：https://console.volcengine.com/speech/service/tts
- 开通「语音合成」服务后，进入「应用管理」→「创建应用」
- 得到：`App ID` 和 `Access Token`

### 2.3 配置环境变量

在终端中执行（每次启动前设置，或写入 `~/.zshrc` 永久生效）：

```bash
# DeepSeek 大模型（推荐）
export OPENAI_API_KEY="sk-your-deepseek-api-key"
export OPENAI_BASE_URL="https://api.deepseek.com"
export AI_MODEL="deepseek-chat"

# 如使用 OpenAI 原生接口
# export OPENAI_API_KEY="sk-your-openai-key"
# export OPENAI_BASE_URL="https://api.openai.com"
# export AI_MODEL="gpt-4o-mini"

# 火山引擎 TTS
export VOLCENGINE_TTS_APP_ID="your-app-id"
export VOLCENGINE_TTS_ACCESS_TOKEN="your-access-token"
```

永久写入（可选）：

```bash
echo 'export OPENAI_API_KEY="sk-your-key"' >> ~/.zshrc
echo 'export OPENAI_BASE_URL="https://api.deepseek.com"' >> ~/.zshrc
echo 'export VOLCENGINE_TTS_APP_ID="your-app-id"' >> ~/.zshrc
echo 'export VOLCENGINE_TTS_ACCESS_TOKEN="your-token"' >> ~/.zshrc
source ~/.zshrc
```

---

## 三、启动服务

### 方式一：一键启动脚本（推荐）

```bash
cd /Users/pumingsong/Desktop/Java/PaiAgent-One
./start.sh
```

脚本会依次启动后端（8080 端口）和前端（5173 端口），并在控制台打印访问地址。

### 方式二：手动分别启动

**启动后端：**

```bash
cd /Users/pumingsong/Desktop/Java/PaiAgent-One/pai-agent-backend

# macOS 需手动指定 Java 17
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  mvn spring-boot:run
```

**启动前端（另开终端）：**

```bash
cd /Users/pumingsong/Desktop/Java/PaiAgent-One/pai-agent-frontend
npm run dev
```

### 3.1 验证服务已启动

```bash
# 验证后端
curl http://localhost:8080/api/v1/workflows/default-podcast-workflow

# 验证前端
open http://localhost:5173
```

后端返回 JSON（含工作流节点信息）即表示正常。

---

## 四、界面说明

打开浏览器访问 **http://localhost:5173**，您将看到：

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

### 4.1 顶部导航栏

| 按钮 | 功能 |
|------|------|
| 保存 | 将当前画布中的节点和连线保存到服务端 |
| 调试 | 打开右侧调试抽屉，输入文本触发工作流执行 |

### 4.2 左侧节点面板

包含两类可拖拽节点：
- **🤖 大模型节点**：调用 AI 大模型处理文本
- **🎙️ 音频合成工具**：调用火山引擎 TTS 合成语音

**拖拽操作：** 按住节点卡片，拖动到右侧画布任意位置释放，即可新增节点。

### 4.3 画布操作

| 操作 | 说明 |
|------|------|
| 鼠标滚轮 | 缩放画布 |
| 拖动画布空白处 | 平移视图 |
| 点击节点 | 选中节点（高亮显示） |
| 拖动节点 | 移动节点位置 |
| 连接节点 | 将鼠标悬停在节点右侧小圆点（Handle），出现十字后拖拽到另一节点左侧 |
| Delete 键 | 删除选中的节点或连线 |

---

## 五、使用调试面板（核心功能）

### 5.1 打开调试

点击右上角 **「调试」** 按钮，右侧弹出调试抽屉。

### 5.2 执行工作流

1. 在输入框中填写任意文本，例如：
   ```
   介绍一下人工智能的发展历程和未来趋势
   ```

2. 点击 **「▶ 开始执行工作流」** 按钮

3. 执行状态时间线会实时更新：
   ```
   📥 用户输入      ● 执行中... → ✅ 已完成
   🤖 AI 大模型     ● 执行中... → ✅ AI播客脚本生成完成
   🎙️ 音频合成      ● 执行中... → ✅ 音频已生成 (15s)
   🏁 结束          ✅ 执行完成
   ```

4. 执行完成后，自动出现 **音频播放器**，点击播放可听到 AI 播客音频。

### 5.3 注意事项

- 输入文本建议在 **200 字以内**（超过 400 字会被自动截断后合成）
- 工作流执行约需 **10~30 秒**（取决于网络和 LLM 响应速度）
- 每次点击「执行」会重置上次的执行结果
- 执行中按钮会变灰，等待完成后方可再次执行

---

## 六、节点配置说明

### 6.1 默认预置工作流

系统启动后自动加载「AI 播客工作流」，包含：

| 节点 | 类型 | 默认配置 |
|------|------|----------|
| 用户输入 | INPUT | 接收 `text` 字段 |
| AI 播客脚本生成 | LLM | provider=deepseek, model=deepseek-chat |
| 超拟人语音合成 | TOOL | 粲粲女声·mp3 格式 |
| 结束 | END | 输出最终结果 |

### 6.2 LLM 节点配置（当前版本通过代码修改）

修改文件：`pai-agent-backend/src/main/resources/application.yml`

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}       # 大模型 API Key
      base-url: ${OPENAI_BASE_URL}     # API 地址（DeepSeek 或 OpenAI）
      chat:
        options:
          model: ${AI_MODEL:deepseek-chat}   # 模型名称
          temperature: 0.7                    # 创意度（0~1）
```

### 6.3 TTS 节点支持的音色

| 音色名 | 说明 |
|--------|------|
| zh_female_cancan_mars_bigtts | 粲粲（女声·温柔，默认） |
| zh_male_qn_qingse | 青涩青年（男声） |
| zh_female_shuangkuaishuoshi | 爽快思思（女声） |
| zh_male_zhhq | 磁性男声 |

---

## 七、API 接口参考

后端服务提供以下 REST API（基础路径：`http://localhost:8080/api/v1`）：

### 7.1 工作流管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/workflows` | 列出所有工作流 |
| GET | `/workflows/{id}` | 获取工作流详情 |
| POST | `/workflows` | 创建工作流 |
| PUT | `/workflows/{id}` | 更新工作流 |
| DELETE | `/workflows/{id}` | 删除工作流 |

### 7.2 执行控制

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/executions` | 触发执行，返回 `executionId` |
| GET | `/executions/{id}/events` | 订阅 SSE 实时事件流 |

**触发执行示例：**
```bash
curl -X POST http://localhost:8080/api/v1/executions \
  -H "Content-Type: application/json" \
  -d '{
    "workflowId": "default-podcast-workflow",
    "inputs": {"text": "介绍一下人工智能"}
  }'

# 返回：{"executionId":"xxx","workflowId":"...","status":"RUNNING"}
```

### 7.3 TTS 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/tts/synthesize` | 直接合成音频，返回 audioId |
| GET | `/tts/audio/{audioId}` | 下载/播放合成音频（mp3） |

**直接合成示例：**
```bash
curl -X POST http://localhost:8080/api/v1/tts/synthesize \
  -H "Content-Type: application/json" \
  -d '{"text": "你好，欢迎使用 PaiAgent AI 播客系统"}'
```

---

## 八、常见问题排查

### Q1：后端启动失败，提示 JAVA_HOME 或版本问题

**原因：** macOS 上 Maven 默认使用系统 Java 版本（可能是 Java 25），与项目 Java 17 不兼容。

**解决：**
```bash
# 确认 Java 17 路径存在
ls /opt/homebrew/opt/openjdk@17

# 手动指定 Java 17 启动
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  mvn spring-boot:run
```

---

### Q2：前端访问后提示"加载默认工作流失败"

**原因：** 后端未启动或端口冲突。

**解决：**
```bash
# 检查后端是否运行
curl http://localhost:8080/api/v1/workflows

# 检查 8080 端口占用
lsof -i :8080
```

---

### Q3：执行工作流时 LLM 节点失败

**原因：** API Key 未配置或无效。

**解决：**
```bash
# 验证环境变量是否设置
echo $OPENAI_API_KEY
echo $OPENAI_BASE_URL

# 手动测试 DeepSeek API
curl -X POST https://api.deepseek.com/chat/completions \
  -H "Authorization: Bearer $OPENAI_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"deepseek-chat","messages":[{"role":"user","content":"hello"}]}'
```

---

### Q4：TTS 节点失败，提示 "error code=3000" 以外的错误码

**常见错误码：**

| 错误码 | 含义 | 解决方案 |
|--------|------|----------|
| 4001 | 认证失败 | 检查 VOLCENGINE_TTS_ACCESS_TOKEN 是否正确 |
| 4003 | AppID 无效 | 检查 VOLCENGINE_TTS_APP_ID 是否正确 |
| 4040 | 集群不存在 | 确认已开通语音合成服务 |
| 5000 | 服务端错误 | 稍后重试 |

```bash
# 检查 TTS 环境变量
echo $VOLCENGINE_TTS_APP_ID
echo $VOLCENGINE_TTS_ACCESS_TOKEN
```

---

### Q5：前端 5173 端口被占用

前端会自动尝试 5174 端口，控制台会提示实际使用的端口：

```
Port 5173 is in use, trying another one...
  ➜  Local: http://localhost:5174/
```

访问提示的实际端口即可。

---

### Q6：重启后工作流/音频数据丢失

**原因：** MVP 阶段使用内存存储，进程重启后数据清空，但系统会自动重新预置默认工作流。

**影响：** 已生成的 TTS 音频链接（audioId）在重启后会失效。只需重新执行工作流即可。

---

## 九、项目文件位置速查

```
/Users/pumingsong/Desktop/Java/PaiAgent-One/
├── start.sh                    # 一键启动脚本
├── summary.md                  # 项目总结文档
├── user_guide.md               # 本文件
├── pai-agent-backend/
│   └── src/main/resources/
│       └── application.yml     # 后端配置文件（API Key 等）
└── pai-agent-frontend/
    └── src/constants/
        └── nodeTypes.ts        # 节点类型、颜色、音色配置
```
