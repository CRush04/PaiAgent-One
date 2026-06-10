#!/bin/zsh
# PaiAgent-One 启动脚本
# 用法：./start.sh

set -e

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAVA_HOME_17="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"

echo "========================================="
echo " PaiAgent-One 启动脚本"
echo "========================================="

# 检查环境变量
if [ -z "$OPENAI_API_KEY" ] && [ -z "$VOLCENGINE_TTS_APP_ID" ]; then
  echo ""
  echo "⚠️  提示：未检测到 API Key 环境变量"
  echo "   如需调用大模型和 TTS，请设置："
  echo "   export OPENAI_API_KEY=your_api_key"
  echo "   export OPENAI_BASE_URL=https://api.deepseek.com"
  echo "   export VOLCENGINE_TTS_APP_ID=your_app_id"
  echo "   export VOLCENGINE_TTS_ACCESS_TOKEN=your_token"
  echo ""
fi

# 启动后端
echo "🚀 启动后端 (Spring Boot :8080)..."
cd "$PROJECT_DIR/pai-agent-backend"
JAVA_HOME=$JAVA_HOME_17 mvn spring-boot:run -q &
BACKEND_PID=$!
echo "   后端 PID: $BACKEND_PID"

# 等待后端启动
echo "   等待后端就绪..."
sleep 8

# 启动前端
echo "🌐 启动前端 (Vite :5173)..."
cd "$PROJECT_DIR/pai-agent-frontend"
npm run dev &
FRONTEND_PID=$!
echo "   前端 PID: $FRONTEND_PID"

echo ""
echo "========================================="
echo " ✅ 启动完成！"
echo "   前端: http://localhost:5173"
echo "   后端: http://localhost:8080"
echo "========================================="
echo ""
echo " 按 Ctrl+C 停止所有服务"

# 捕获退出信号
trap "kill $BACKEND_PID $FRONTEND_PID 2>/dev/null; echo '服务已停止'" EXIT INT TERM

wait
