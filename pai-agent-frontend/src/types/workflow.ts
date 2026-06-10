export interface WorkflowNodeDef {
  id: string;
  type: 'INPUT' | 'LLM' | 'TOOL' | 'END';
  label: string;
  config: Record<string, unknown>;
  position: { x: number; y: number };
}

export interface WorkflowEdgeDef {
  id: string;
  source: string;
  target: string;
  sourceHandle?: string;
  targetHandle?: string;
}

export interface WorkflowDefinition {
  id: string;
  name: string;
  description?: string;
  nodes: WorkflowNodeDef[];
  edges: WorkflowEdgeDef[];
  createdAt?: string;
  updatedAt?: string;
}

export interface LlmNodeConfig {
  provider?: string;
  model?: string;
  systemPrompt?: string;
  temperature?: number;
}

export interface TtsToolNodeConfig {
  toolName: string;
  voiceType?: string;
  encoding?: string;
  speedRatio?: number;
}
