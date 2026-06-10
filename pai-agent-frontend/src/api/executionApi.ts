import client from './client';
import type { ExecutionStartResponse } from '../types/execution';

export const executionApi = {
  triggerExecution: (workflowId: string, inputs: Record<string, unknown>) =>
    client.post<ExecutionStartResponse>('/executions', { workflowId, inputs }).then((r) => r.data),
};

/**
 * SSE 客户端封装
 * 订阅执行事件流，支持各类 SSE 事件的回调处理
 */
export function createSseConnection(
  executionId: string,
  handlers: {
    onExecutionStarted?: (data: Record<string, unknown>) => void;
    onNodeStarted?: (data: Record<string, unknown>) => void;
    onNodeCompleted?: (data: Record<string, unknown>) => void;
    onNodeFailed?: (data: Record<string, unknown>) => void;
    onExecutionCompleted?: (data: Record<string, unknown>) => void;
    onExecutionFailed?: (data: Record<string, unknown>) => void;
    onError?: (error: Event) => void;
  }
): EventSource {
  const url = `/api/v1/executions/${executionId}/events`;
  const eventSource = new EventSource(url);

  const parseData = (rawData: string): Record<string, unknown> => {
    try {
      return JSON.parse(rawData);
    } catch {
      return { raw: rawData };
    }
  };

  if (handlers.onExecutionStarted) {
    eventSource.addEventListener('EXECUTION_STARTED', (e: MessageEvent) => {
      handlers.onExecutionStarted!(parseData(e.data));
    });
  }

  if (handlers.onNodeStarted) {
    eventSource.addEventListener('NODE_STARTED', (e: MessageEvent) => {
      handlers.onNodeStarted!(parseData(e.data));
    });
  }

  if (handlers.onNodeCompleted) {
    eventSource.addEventListener('NODE_COMPLETED', (e: MessageEvent) => {
      handlers.onNodeCompleted!(parseData(e.data));
    });
  }

  if (handlers.onNodeFailed) {
    eventSource.addEventListener('NODE_FAILED', (e: MessageEvent) => {
      handlers.onNodeFailed!(parseData(e.data));
    });
  }

  if (handlers.onExecutionCompleted) {
    eventSource.addEventListener('EXECUTION_COMPLETED', (e: MessageEvent) => {
      handlers.onExecutionCompleted!(parseData(e.data));
    });
  }

  if (handlers.onExecutionFailed) {
    eventSource.addEventListener('EXECUTION_FAILED', (e: MessageEvent) => {
      handlers.onExecutionFailed!(parseData(e.data));
    });
  }

  if (handlers.onError) {
    eventSource.onerror = handlers.onError;
  }

  return eventSource;
}
