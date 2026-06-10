import client from './client';
import type { WorkflowDefinition } from '../types/workflow';

export interface WorkflowSavePayload {
  name: string;
  description?: string;
  nodes: WorkflowDefinition['nodes'];
  edges: WorkflowDefinition['edges'];
}

export const workflowApi = {
  getWorkflow: (id: string) =>
    client.get<WorkflowDefinition>(`/workflows/${id}`).then((r) => r.data),

  listWorkflows: () =>
    client.get<WorkflowDefinition[]>('/workflows').then((r) => r.data),

  createWorkflow: (payload: WorkflowSavePayload) =>
    client.post<WorkflowDefinition>('/workflows', payload).then((r) => r.data),

  updateWorkflow: (id: string, payload: WorkflowSavePayload) =>
    client.put<WorkflowDefinition>(`/workflows/${id}`, payload).then((r) => r.data),

  deleteWorkflow: (id: string) =>
    client.delete(`/workflows/${id}`),
};
