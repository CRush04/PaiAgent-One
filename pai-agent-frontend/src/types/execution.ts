export type ExecutionStatus = 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED';

export interface NodeExecutionRecord {
  nodeId: string;
  nodeType: string;
  status: ExecutionStatus;
  input?: Record<string, unknown>;
  output?: Record<string, unknown>;
  errorMessage?: string;
  durationMs?: number;
  startedAt?: string;
  completedAt?: string;
}

export interface ExecutionStartResponse {
  executionId: string;
  workflowId: string;
  status: string;
}

export interface SseEvent {
  type: string;
  data: Record<string, unknown>;
}

export type SseEventType =
  | 'EXECUTION_STARTED'
  | 'NODE_STARTED'
  | 'NODE_COMPLETED'
  | 'NODE_FAILED'
  | 'EXECUTION_COMPLETED'
  | 'EXECUTION_FAILED';
