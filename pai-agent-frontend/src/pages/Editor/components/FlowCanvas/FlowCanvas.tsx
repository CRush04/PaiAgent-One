import { useCallback, useRef } from 'react';
import {
  ReactFlow,
  Background,
  Controls,
  MiniMap,
  BackgroundVariant,
  type NodeTypes,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { useWorkflowStore } from '../../../../store/useWorkflowStore';
import {
  InputNodeComponent,
  LlmNodeComponent,
  TtsToolNodeComponent,
  EndNodeComponent,
} from './customNodes';
import type { PALETTE_NODES } from '../../../../constants/nodeTypes';

const nodeTypes: NodeTypes = {
  input: InputNodeComponent,
  llm: LlmNodeComponent,
  tool: TtsToolNodeComponent,
  end: EndNodeComponent,
};

type PaletteNode = (typeof PALETTE_NODES)[number];

export function FlowCanvas() {
  const { nodes, edges, onNodesChange, onEdgesChange, onConnect, addNode } = useWorkflowStore();
  const reactFlowWrapper = useRef<HTMLDivElement>(null);

  const onDragOver = useCallback((event: React.DragEvent) => {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'move';
  }, []);

  const onDrop = useCallback(
    (event: React.DragEvent) => {
      event.preventDefault();
      const rawData = event.dataTransfer.getData('application/pai-node');
      if (!rawData) return;

      const paletteNode: PaletteNode = JSON.parse(rawData);
      const bounds = reactFlowWrapper.current?.getBoundingClientRect();
      if (!bounds) return;

      const position = {
        x: event.clientX - bounds.left - 100,
        y: event.clientY - bounds.top - 40,
      };

      const newNode = {
        id: `${paletteNode.type.toLowerCase()}-${Date.now()}`,
        type: paletteNode.type.toLowerCase(),
        position,
        data: {
          label: paletteNode.label,
          nodeType: paletteNode.type,
          config: { ...paletteNode.defaultConfig },
        },
      };

      addNode(newNode);
    },
    [addNode]
  );

  return (
    <div ref={reactFlowWrapper} className="flow-canvas-wrapper">
      <ReactFlow
        nodes={nodes}
        edges={edges}
        onNodesChange={onNodesChange}
        onEdgesChange={onEdgesChange}
        onConnect={onConnect}
        onDrop={onDrop}
        onDragOver={onDragOver}
        nodeTypes={nodeTypes}
        fitView
        fitViewOptions={{ padding: 0.2 }}
        minZoom={0.3}
        maxZoom={2}
        defaultEdgeOptions={{
          animated: true,
          style: { stroke: '#475569', strokeWidth: 2 },
        }}
        style={{ background: '#0f172a' }}
      >
        <Background
          variant={BackgroundVariant.Dots}
          gap={24}
          size={1}
          color="rgba(148, 163, 184, 0.12)"
        />
        <Controls
          style={{
            background: '#1e293b',
            border: '1px solid rgba(255,255,255,0.08)',
            borderRadius: 8,
          }}
        />
        <MiniMap
          style={{
            background: '#1e293b',
            border: '1px solid rgba(255,255,255,0.08)',
            borderRadius: 8,
          }}
          nodeColor={() => '#3b4a6b'}
          maskColor="rgba(15, 23, 42, 0.7)"
        />
      </ReactFlow>
    </div>
  );
}
