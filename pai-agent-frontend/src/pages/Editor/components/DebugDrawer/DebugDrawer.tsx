import { Drawer, Input, Button, Timeline, Tag, Spin } from 'antd';
import {
  PlayCircleOutlined,
  LoadingOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  ClockCircleOutlined,
} from '@ant-design/icons';
import { useDebugStore } from '../../../../store/useDebugStore';
import { useExecutionStore } from '../../../../store/useExecutionStore';
import { useWorkflowStore } from '../../../../store/useWorkflowStore';
import { AudioPlayer } from '../../../../components/AudioPlayer/AudioPlayer';
import { useWorkflowExecution } from '../../hooks/useWorkflowExecution';
import type { NodeExecutionRecord } from '../../../../types/execution';

function getNodeLabel(nodeType: string): string {
  const map: Record<string, string> = {
    INPUT: '📥 用户输入',
    LLM: '🤖 AI 大模型',
    TOOL: '🎙️ 音频合成',
    END: '🏁 结束',
  };
  return map[nodeType] || nodeType;
}

function NodeTimlineItem({ record }: { record: NodeExecutionRecord }) {
  const color =
    record.status === 'SUCCESS'
      ? 'green'
      : record.status === 'FAILED'
        ? 'red'
        : record.status === 'RUNNING'
          ? 'blue'
          : 'gray';

  const icon =
    record.status === 'SUCCESS' ? (
      <CheckCircleOutlined style={{ color: '#10b981' }} />
    ) : record.status === 'FAILED' ? (
      <CloseCircleOutlined style={{ color: '#ef4444' }} />
    ) : record.status === 'RUNNING' ? (
      <LoadingOutlined style={{ color: '#3b82f6' }} />
    ) : (
      <ClockCircleOutlined style={{ color: '#64748b' }} />
    );

  return (
    <Timeline.Item color={color} dot={icon}>
      <div style={{ marginBottom: 2 }}>
        <span style={{ fontSize: 13, color: '#e2e8f0', fontWeight: 500 }}>
          {getNodeLabel(record.nodeType)}
        </span>
        {record.durationMs ? (
          <Tag style={{ marginLeft: 8, fontSize: 10 }} color="default">
            {record.durationMs}ms
          </Tag>
        ) : null}
      </div>
      {record.status === 'RUNNING' && (
        <div style={{ fontSize: 11, color: '#60a5fa' }}>执行中...</div>
      )}
      {record.status === 'SUCCESS' && record.output && (
        <div style={{ fontSize: 11, color: '#6ee7b7' }}>
          {record.output.audioId
            ? `✅ 音频已生成 (${(record.output.durationMs as number || 0) / 1000}s)`
            : record.output.text
              ? `✅ ${String(record.output.text).slice(0, 50)}${String(record.output.text).length > 50 ? '...' : ''}`
              : '✅ 已完成'}
        </div>
      )}
      {record.status === 'FAILED' && (
        <div style={{ fontSize: 11, color: '#f87171' }}>
          ❌ {record.errorMessage || '执行失败'}
        </div>
      )}
    </Timeline.Item>
  );
}

export function DebugDrawer() {
  const { isOpen, close, inputText, setInputText, audioLoading } = useDebugStore();
  const { nodeRecords, isRunning, status } = useExecutionStore();
  const { workflowId } = useWorkflowStore();
  const { execute } = useWorkflowExecution();

  const records = Object.values(nodeRecords);
  const hasRecords = records.length > 0;

  const handleExecute = () => {
    execute(workflowId, inputText);
  };

  return (
    <Drawer
      title={
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span style={{ fontSize: 16 }}>🔬</span>
          <span style={{ color: '#e2e8f0', fontWeight: 600 }}>调试面板</span>
          {isRunning && (
            <Tag color="processing" style={{ marginLeft: 4 }}>
              执行中
            </Tag>
          )}
          {status === 'SUCCESS' && !isRunning && (
            <Tag color="success">已完成</Tag>
          )}
          {status === 'FAILED' && !isRunning && (
            <Tag color="error">执行失败</Tag>
          )}
        </div>
      }
      open={isOpen}
      onClose={close}
      width={420}
      styles={{
        header: { background: '#1e293b', borderBottom: '1px solid rgba(255,255,255,0.06)' },
        body: { background: '#1e293b', padding: '16px' },
        mask: { backdropFilter: 'blur(4px)' },
      }}
      closable
    >
      {/* 输入区域 */}
      <div style={{ marginBottom: 16 }}>
        <div
          style={{
            fontSize: 12,
            color: '#94a3b8',
            marginBottom: 8,
            display: 'flex',
            alignItems: 'center',
            gap: 6,
          }}
        >
          <span>📝</span>
          <span>输入文本（将经 AI 改写后生成播客音频）</span>
        </div>
        <Input.TextArea
          value={inputText}
          onChange={(e) => setInputText(e.target.value)}
          placeholder="请输入任意文本，例如：介绍一下人工智能的发展历程..."
          autoSize={{ minRows: 3, maxRows: 6 }}
          disabled={isRunning}
          style={{
            background: '#0f172a',
            border: '1px solid rgba(255,255,255,0.1)',
            color: '#e2e8f0',
            borderRadius: 8,
            fontSize: 13,
          }}
        />
      </div>

      <Button
        type="primary"
        icon={<PlayCircleOutlined />}
        loading={isRunning}
        disabled={isRunning || !inputText.trim()}
        onClick={handleExecute}
        block
        style={{
          height: 42,
          fontSize: 14,
          fontWeight: 600,
          background: isRunning ? undefined : 'linear-gradient(135deg, #3b82f6, #7c3aed)',
          border: 'none',
          borderRadius: 8,
          marginBottom: 20,
        }}
      >
        {isRunning ? '执行中...' : '▶ 开始执行工作流'}
      </Button>

      {/* 执行时间线 */}
      {hasRecords && (
        <div>
          <div
            style={{
              fontSize: 12,
              color: '#64748b',
              textTransform: 'uppercase',
              letterSpacing: '0.08em',
              marginBottom: 12,
            }}
          >
            执行状态
          </div>
          <Timeline style={{ marginLeft: 4 }}>
            {records.map((record) => (
              <NodeTimlineItem key={record.nodeId} record={record} />
            ))}
          </Timeline>
        </div>
      )}

      {/* 音频加载中 */}
      {audioLoading && (
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            padding: '12px 16px',
            background: 'rgba(16,185,129,0.06)',
            borderRadius: 8,
            marginTop: 12,
          }}
        >
          <Spin size="small" />
          <span style={{ fontSize: 13, color: '#6ee7b7' }}>音频合成中，请稍候...</span>
        </div>
      )}

      {/* 音频播放器 */}
      <AudioPlayer />
    </Drawer>
  );
}
