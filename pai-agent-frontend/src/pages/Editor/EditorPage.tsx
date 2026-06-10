import { useEffect } from 'react';
import { Button, Tooltip, message } from 'antd';
import { BugOutlined, SaveOutlined } from '@ant-design/icons';
import { ReactFlowProvider } from '@xyflow/react';
import { NodePanel } from './components/NodePanel/NodePanel';
import { FlowCanvas } from './components/FlowCanvas/FlowCanvas';
import { DebugDrawer } from './components/DebugDrawer/DebugDrawer';
import { useWorkflowStore } from '../../store/useWorkflowStore';
import { useDebugStore } from '../../store/useDebugStore';
import { workflowApi } from '../../api/workflowApi';
import { DEFAULT_WORKFLOW_ID } from '../../constants/nodeTypes';

export function EditorPage() {
  const { workflowId, workflowName, nodes, edges, loadFromDefinition, setLoading } = useWorkflowStore();
  const { open: openDebug } = useDebugStore();

  // 初始化：加载默认工作流
  useEffect(() => {
    setLoading(true);
    workflowApi
      .getWorkflow(DEFAULT_WORKFLOW_ID)
      .then((workflow) => {
        loadFromDefinition(workflow.nodes, workflow.edges, workflow.id, workflow.name);
        message.success('工作流已加载');
      })
      .catch((err) => {
        console.error('Failed to load default workflow:', err);
        message.warning('加载默认工作流失败，请确认后端已启动');
      })
      .finally(() => setLoading(false));
  }, [loadFromDefinition, setLoading]);

  // 保存工作流
  const handleSave = async () => {
    if (!workflowId) return;
    try {
      const nodePayload = nodes.map((n) => ({
        id: n.id,
        type: (n.data?.nodeType as string || n.type?.toUpperCase() || 'INPUT') as 'INPUT' | 'LLM' | 'TOOL' | 'END',
        label: (n.data?.label as string) || '',
        config: (n.data?.config as Record<string, unknown>) || {},
        position: n.position,
      }));

      const edgePayload = edges.map((e) => ({
        id: e.id,
        source: e.source,
        target: e.target,
        sourceHandle: e.sourceHandle || undefined,
        targetHandle: e.targetHandle || undefined,
      }));

      await workflowApi.updateWorkflow(workflowId, {
        name: workflowName,
        nodes: nodePayload,
        edges: edgePayload,
      });
      message.success('工作流已保存');
    } catch (err) {
      console.error('Save failed:', err);
      message.error('保存失败');
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100vh', background: '#0f172a' }}>
      {/* Top Bar */}
      <header
        style={{
          height: 52,
          background: '#1e293b',
          borderBottom: '1px solid rgba(255,255,255,0.06)',
          display: 'flex',
          alignItems: 'center',
          padding: '0 16px',
          gap: 12,
          flexShrink: 0,
        }}
      >
        {/* Logo */}
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <span style={{ fontSize: 20 }}>🤖</span>
          <span
            style={{
              fontWeight: 700,
              fontSize: 16,
              background: 'linear-gradient(135deg, #60a5fa, #a78bfa)',
              WebkitBackgroundClip: 'text',
              WebkitTextFillColor: 'transparent',
            }}
          >
            PaiAgent
          </span>
        </div>

        {/* Divider */}
        <div style={{ width: 1, height: 20, background: 'rgba(255,255,255,0.1)' }} />

        {/* Workflow Name */}
        <div style={{ fontSize: 14, color: '#94a3b8', flex: 1 }}>{workflowName}</div>

        {/* Actions */}
        <Tooltip title="保存工作流">
          <Button
            icon={<SaveOutlined />}
            onClick={handleSave}
            style={{
              background: 'rgba(255,255,255,0.05)',
              border: '1px solid rgba(255,255,255,0.1)',
              color: '#94a3b8',
              borderRadius: 8,
            }}
          >
            保存
          </Button>
        </Tooltip>

        <Button
          type="primary"
          icon={<BugOutlined />}
          onClick={openDebug}
          style={{
            background: 'linear-gradient(135deg, #3b82f6, #7c3aed)',
            border: 'none',
            borderRadius: 8,
            fontWeight: 600,
          }}
        >
          调试
        </Button>
      </header>

      {/* Main Content */}
      <div style={{ display: 'flex', flex: 1, overflow: 'hidden' }}>
        <NodePanel />
        <div style={{ flex: 1, overflow: 'hidden' }}>
          <ReactFlowProvider>
            <FlowCanvas />
          </ReactFlowProvider>
        </div>
      </div>

      {/* Debug Drawer */}
      <DebugDrawer />
    </div>
  );
}
