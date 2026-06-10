import { Handle, Position, type NodeProps } from '@xyflow/react';
import { useExecutionStore } from '../../../../../store/useExecutionStore';

type StatusClass = 'pending' | 'running' | 'success' | 'failed';

function getStatusClass(status?: string): StatusClass {
  if (!status) return 'pending';
  const s = status.toLowerCase();
  if (s === 'running') return 'running';
  if (s === 'success') return 'success';
  if (s === 'failed') return 'failed';
  return 'pending';
}

// ─── Input Node ───────────────────────────────────────────────────────────────
export function InputNodeComponent({ id }: NodeProps) {
  const record = useExecutionStore((s) => s.nodeRecords[id]);
  const statusClass = getStatusClass(record?.status);

  return (
    <div className="pai-node" style={{ background: 'linear-gradient(135deg, #1e3a5f 0%, #1e40af 100%)' }}>
      <div className="pai-node-header" style={{ color: '#93c5fd' }}>
        <span className="pai-node-icon">📥</span>
        <span>用户输入</span>
        <span className={`node-status-dot ${statusClass}`} />
      </div>
      <div className="pai-node-body">
        <div className="pai-node-field">
          <div className="pai-node-field-label">Input</div>
          <div className="pai-node-field-value">文本输入</div>
        </div>
      </div>
      <Handle type="source" position={Position.Right} style={{ background: '#3b82f6', border: '2px solid #1e40af' }} />
    </div>
  );
}

// ─── LLM Node ─────────────────────────────────────────────────────────────────
export function LlmNodeComponent({ id, data }: NodeProps) {
  const record = useExecutionStore((s) => s.nodeRecords[id]);
  const statusClass = getStatusClass(record?.status);
  const config = (data?.config as Record<string, unknown>) ?? {};

  return (
    <div className="pai-node" style={{ background: 'linear-gradient(135deg, #3b1f7c 0%, #5b21b6 100%)' }}>
      <div className="pai-node-header" style={{ color: '#c4b5fd' }}>
        <span className="pai-node-icon">🤖</span>
        <span>{(data?.label as string) || '大模型节点'}</span>
        <span className={`node-status-dot ${statusClass}`} />
      </div>
      <div className="pai-node-body">
        <div className="pai-node-field">
          <div className="pai-node-field-label">模型</div>
          <div className="pai-node-field-value">
            {(config.provider as string || 'deepseek')} / {(config.model as string || 'deepseek-chat')}
          </div>
        </div>
        <div className="pai-node-field">
          <div className="pai-node-field-label">System Prompt</div>
          <div className="pai-node-field-value" title={(config.systemPrompt as string) || ''}>
            {config.systemPrompt
              ? ((config.systemPrompt as string).length > 28
                ? (config.systemPrompt as string).slice(0, 28) + '…'
                : config.systemPrompt as string)
              : '(默认提示词)'}
          </div>
        </div>
        {record?.durationMs && (
          <div className="pai-node-field">
            <div className="pai-node-field-label">耗时</div>
            <div className="pai-node-field-value">{record.durationMs}ms</div>
          </div>
        )}
      </div>
      <Handle type="target" position={Position.Left} style={{ background: '#7c3aed', border: '2px solid #5b21b6' }} />
      <Handle type="source" position={Position.Right} style={{ background: '#7c3aed', border: '2px solid #5b21b6' }} />
    </div>
  );
}

// ─── TTS Tool Node ─────────────────────────────────────────────────────────────
export function TtsToolNodeComponent({ id, data }: NodeProps) {
  const record = useExecutionStore((s) => s.nodeRecords[id]);
  const statusClass = getStatusClass(record?.status);
  const config = (data?.config as Record<string, unknown>) ?? {};

  const voiceLabel = (config.voiceType as string || '').includes('female') ? '女声' : '男声';

  return (
    <div className="pai-node" style={{ background: 'linear-gradient(135deg, #065032 0%, #065f46 100%)' }}>
      <div className="pai-node-header" style={{ color: '#6ee7b7' }}>
        <span className="pai-node-icon">🎙️</span>
        <span>{(data?.label as string) || '音频合成工具'}</span>
        <span className={`node-status-dot ${statusClass}`} />
      </div>
      <div className="pai-node-body">
        <div className="pai-node-field">
          <div className="pai-node-field-label">工具</div>
          <div className="pai-node-field-value">火山引擎 TTS</div>
        </div>
        <div className="pai-node-field">
          <div className="pai-node-field-label">音色</div>
          <div className="pai-node-field-value">{voiceLabel} · {config.encoding as string || 'mp3'}</div>
        </div>
        {record?.output?.durationMs !== undefined && (
          <div className="pai-node-field">
            <div className="pai-node-field-label">音频时长</div>
            <div className="pai-node-field-value">{Math.round((record.output.durationMs as number) / 1000)}s</div>
          </div>
        )}
      </div>
      <Handle type="target" position={Position.Left} style={{ background: '#059669', border: '2px solid #065f46' }} />
      <Handle type="source" position={Position.Right} style={{ background: '#059669', border: '2px solid #065f46' }} />
    </div>
  );
}

// ─── End Node ─────────────────────────────────────────────────────────────────
export function EndNodeComponent({ id }: NodeProps) {
  const record = useExecutionStore((s) => s.nodeRecords[id]);
  const statusClass = getStatusClass(record?.status);

  return (
    <div className="pai-node" style={{ background: 'linear-gradient(135deg, #1e293b 0%, #334155 100%)' }}>
      <div className="pai-node-header" style={{ color: '#94a3b8' }}>
        <span className="pai-node-icon">🏁</span>
        <span>结束</span>
        <span className={`node-status-dot ${statusClass}`} />
      </div>
      <div className="pai-node-body">
        <div className="pai-node-field">
          <div className="pai-node-field-value" style={{ textAlign: 'center', color: '#64748b' }}>
            {statusClass === 'success' ? '✅ 执行完成' : 'End of Flow'}
          </div>
        </div>
      </div>
      <Handle type="target" position={Position.Left} style={{ background: '#64748b', border: '2px solid #334155' }} />
    </div>
  );
}
