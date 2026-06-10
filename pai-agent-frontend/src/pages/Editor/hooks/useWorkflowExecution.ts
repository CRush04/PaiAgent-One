import { useCallback, useRef } from 'react';
import { executionApi, createSseConnection } from '../../../api/executionApi';
import { useExecutionStore } from '../../../store/useExecutionStore';
import { useDebugStore } from '../../../store/useDebugStore';
import { message } from 'antd';

export function useWorkflowExecution() {
  const sseRef = useRef<EventSource | null>(null);
  const {
    startExecution,
    updateNodeStarted,
    updateNodeCompleted,
    updateNodeFailed,
    setExecutionCompleted,
    setExecutionFailed,
    reset,
  } = useExecutionStore();

  const { setAudio, setAudioLoading, clearAudio } = useDebugStore();

  const execute = useCallback(
    async (workflowId: string, inputText: string) => {
      if (!workflowId) {
        message.error('未找到工作流 ID');
        return;
      }
      if (!inputText.trim()) {
        message.warning('请输入文本内容');
        return;
      }

      // 关闭上一个 SSE 连接
      sseRef.current?.close();
      reset();
      clearAudio();

      try {
        // 1. 触发执行，获取 executionId
        const { executionId } = await executionApi.triggerExecution(workflowId, {
          text: inputText.trim(),
        });

        // 2. 更新 Store 状态
        startExecution(executionId);

        // 3. 建立 SSE 连接，监听事件
        const sse = createSseConnection(executionId, {
          onExecutionStarted: (data) => {
            console.log('[SSE] Execution started:', data);
          },

          onNodeStarted: (data) => {
            const nodeId = data.nodeId as string;
            const nodeType = data.nodeType as string;
            console.log('[SSE] Node started:', nodeId, nodeType);
            updateNodeStarted(nodeId, nodeType);
          },

          onNodeCompleted: (data) => {
            const nodeId = data.nodeId as string;
            const output = (data.output as Record<string, unknown>) ?? {};
            const durationMs = (data.durationMs as number) ?? 0;
            console.log('[SSE] Node completed:', nodeId, output);
            updateNodeCompleted(nodeId, output, durationMs);

            // 如果 TTS 节点完成，获取音频
            if (data.nodeType === 'TOOL' && output.audioId) {
              const audioId = output.audioId as string;
              setAudioLoading(true);
              const audioUrl = `/api/v1/tts/audio/${audioId}`;
              // 预热请求确认音频可用
              fetch(audioUrl)
                .then((res) => {
                  if (res.ok) {
                    setAudio(audioId, audioUrl);
                  } else {
                    message.error('音频加载失败');
                    setAudioLoading(false);
                  }
                })
                .catch(() => {
                  setAudioLoading(false);
                });
            }
          },

          onNodeFailed: (data) => {
            const nodeId = data.nodeId as string;
            const error = data.error as string;
            console.error('[SSE] Node failed:', nodeId, error);
            updateNodeFailed(nodeId, error);
            message.error(`节点执行失败: ${error}`);
          },

          onExecutionCompleted: (data) => {
            console.log('[SSE] Execution completed:', data);
            const outputs = (data.outputs as Record<string, unknown>) ?? {};
            setExecutionCompleted(outputs);
            message.success('工作流执行完成！');
            sseRef.current?.close();
          },

          onExecutionFailed: (data) => {
            const error = data.error as string;
            console.error('[SSE] Execution failed:', error);
            setExecutionFailed(error);
            message.error(`工作流执行失败: ${error}`);
            sseRef.current?.close();
          },

          onError: (err) => {
            console.error('[SSE] Connection error:', err);
            // 执行完成后 SSE 连接关闭会触发 error 事件，忽略
          },
        });

        sseRef.current = sse;
      } catch (error: unknown) {
        const msg = error instanceof Error ? error.message : '执行失败';
        message.error(msg);
        setExecutionFailed(msg);
      }
    },
    [
      reset,
      clearAudio,
      startExecution,
      updateNodeStarted,
      updateNodeCompleted,
      updateNodeFailed,
      setExecutionCompleted,
      setExecutionFailed,
      setAudio,
      setAudioLoading,
    ]
  );

  const stopExecution = useCallback(() => {
    sseRef.current?.close();
    sseRef.current = null;
  }, []);

  return { execute, stopExecution };
}
