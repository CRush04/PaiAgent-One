import { create } from 'zustand';
import type { NodeExecutionRecord, ExecutionStatus } from '../types/execution';

interface ExecutionState {
  executionId: string;
  status: ExecutionStatus | null;
  nodeRecords: Record<string, NodeExecutionRecord>;
  finalOutputs: Record<string, unknown>;
  error: string | null;
  isRunning: boolean;

  startExecution: (executionId: string) => void;
  updateNodeStarted: (nodeId: string, nodeType: string) => void;
  updateNodeCompleted: (nodeId: string, output: Record<string, unknown>, durationMs: number) => void;
  updateNodeFailed: (nodeId: string, error: string) => void;
  setExecutionCompleted: (outputs: Record<string, unknown>) => void;
  setExecutionFailed: (error: string) => void;
  reset: () => void;
}

export const useExecutionStore = create<ExecutionState>((set) => ({
  executionId: '',
  status: null,
  nodeRecords: {},
  finalOutputs: {},
  error: null,
  isRunning: false,

  startExecution: (executionId) =>
    set({
      executionId,
      status: 'RUNNING',
      nodeRecords: {},
      finalOutputs: {},
      error: null,
      isRunning: true,
    }),

  updateNodeStarted: (nodeId, nodeType) =>
    set((state) => ({
      nodeRecords: {
        ...state.nodeRecords,
        [nodeId]: {
          nodeId,
          nodeType,
          status: 'RUNNING',
          startedAt: new Date().toISOString(),
        },
      },
    })),

  updateNodeCompleted: (nodeId, output, durationMs) =>
    set((state) => ({
      nodeRecords: {
        ...state.nodeRecords,
        [nodeId]: {
          ...state.nodeRecords[nodeId],
          status: 'SUCCESS',
          output,
          durationMs,
          completedAt: new Date().toISOString(),
        },
      },
    })),

  updateNodeFailed: (nodeId, error) =>
    set((state) => ({
      nodeRecords: {
        ...state.nodeRecords,
        [nodeId]: {
          ...state.nodeRecords[nodeId],
          status: 'FAILED',
          errorMessage: error,
          completedAt: new Date().toISOString(),
        },
      },
    })),

  setExecutionCompleted: (outputs) =>
    set({ status: 'SUCCESS', finalOutputs: outputs, isRunning: false }),

  setExecutionFailed: (error) =>
    set({ status: 'FAILED', error, isRunning: false }),

  reset: () =>
    set({
      executionId: '',
      status: null,
      nodeRecords: {},
      finalOutputs: {},
      error: null,
      isRunning: false,
    }),
}));
