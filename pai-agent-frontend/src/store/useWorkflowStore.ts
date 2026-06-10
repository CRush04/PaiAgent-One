import { create } from 'zustand';
import type { Node, Edge, OnNodesChange, OnEdgesChange, OnConnect } from '@xyflow/react';
import { applyNodeChanges, applyEdgeChanges, addEdge } from '@xyflow/react';
import type { WorkflowNodeDef, WorkflowEdgeDef } from '../types/workflow';

interface WorkflowState {
  workflowId: string;
  workflowName: string;
  nodes: Node[];
  edges: Edge[];
  isLoading: boolean;

  setWorkflowId: (id: string) => void;
  setWorkflowName: (name: string) => void;
  setNodes: (nodes: Node[]) => void;
  setEdges: (edges: Edge[]) => void;
  onNodesChange: OnNodesChange;
  onEdgesChange: OnEdgesChange;
  onConnect: OnConnect;
  addNode: (node: Node) => void;
  updateNodeConfig: (nodeId: string, config: Record<string, unknown>) => void;
  loadFromDefinition: (nodes: WorkflowNodeDef[], edges: WorkflowEdgeDef[], id: string, name: string) => void;
  setLoading: (loading: boolean) => void;
}

export const useWorkflowStore = create<WorkflowState>((set) => ({
  workflowId: '',
  workflowName: 'AI 播客工作流',
  nodes: [],
  edges: [],
  isLoading: false,

  setWorkflowId: (id) => set({ workflowId: id }),
  setWorkflowName: (name) => set({ workflowName: name }),
  setNodes: (nodes) => set({ nodes }),
  setEdges: (edges) => set({ edges }),

  onNodesChange: (changes) =>
    set((state) => ({ nodes: applyNodeChanges(changes, state.nodes) })),

  onEdgesChange: (changes) =>
    set((state) => ({ edges: applyEdgeChanges(changes, state.edges) })),

  onConnect: (connection) =>
    set((state) => ({ edges: addEdge({ ...connection, animated: true }, state.edges) })),

  addNode: (node) =>
    set((state) => ({ nodes: [...state.nodes, node] })),

  updateNodeConfig: (nodeId, config) =>
    set((state) => ({
      nodes: state.nodes.map((n) =>
        n.id === nodeId ? { ...n, data: { ...n.data, config } } : n
      ),
    })),

  loadFromDefinition: (nodes, edges, id, name) => {
    const flowNodes: Node[] = nodes.map((n) => ({
      id: n.id,
      type: n.type.toLowerCase(),
      position: n.position,
      data: {
        label: n.label,
        nodeType: n.type,
        config: n.config,
      },
    }));

    const flowEdges: Edge[] = edges.map((e) => ({
      id: e.id,
      source: e.source,
      target: e.target,
      sourceHandle: e.sourceHandle,
      targetHandle: e.targetHandle,
      animated: true,
      style: { stroke: '#94a3b8', strokeWidth: 2 },
    }));

    set({ nodes: flowNodes, edges: flowEdges, workflowId: id, workflowName: name });
  },

  setLoading: (loading) => set({ isLoading: loading }),
}));
