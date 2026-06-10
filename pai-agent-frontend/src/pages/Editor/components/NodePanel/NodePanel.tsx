import { Tooltip } from 'antd';
import { PALETTE_NODES } from '../../../../constants/nodeTypes';

export function NodePanel() {
  const handleDragStart = (event: React.DragEvent, node: (typeof PALETTE_NODES)[number]) => {
    event.dataTransfer.setData('application/pai-node', JSON.stringify(node));
    event.dataTransfer.effectAllowed = 'move';
  };

  return (
    <aside
      style={{
        width: 220,
        background: '#0f172a',
        borderRight: '1px solid rgba(255,255,255,0.06)',
        display: 'flex',
        flexDirection: 'column',
        userSelect: 'none',
        flexShrink: 0,
      }}
    >
      {/* Header */}
      <div
        style={{
          padding: '16px 16px 12px',
          borderBottom: '1px solid rgba(255,255,255,0.06)',
        }}
      >
        <div style={{ fontSize: 11, color: '#64748b', textTransform: 'uppercase', letterSpacing: '0.08em', marginBottom: 4 }}>
          节点库
        </div>
        <div style={{ fontSize: 12, color: '#94a3b8' }}>
          拖拽节点到画布
        </div>
      </div>

      {/* Section: 大模型 */}
      <div style={{ padding: '12px 12px 6px' }}>
        <div style={{ fontSize: 10, color: '#475569', textTransform: 'uppercase', letterSpacing: '0.08em', marginBottom: 8 }}>
          🤖 大模型节点
        </div>
        {PALETTE_NODES.filter((n) => n.type === 'LLM').map((node) => (
          <Tooltip key={node.type} title={node.description} placement="right">
            <div
              draggable
              onDragStart={(e) => handleDragStart(e, node)}
              style={{
                background: 'linear-gradient(135deg, #3b1f7c 0%, #5b21b6 100%)',
                borderRadius: 10,
                padding: '10px 12px',
                marginBottom: 8,
                cursor: 'grab',
                border: '1px solid rgba(124, 58, 237, 0.3)',
                display: 'flex',
                alignItems: 'center',
                gap: 8,
                transition: 'transform 0.15s, box-shadow 0.15s',
              }}
              onMouseEnter={(e) => {
                (e.currentTarget as HTMLElement).style.transform = 'translateY(-1px)';
                (e.currentTarget as HTMLElement).style.boxShadow = '0 4px 12px rgba(124,58,237,0.3)';
              }}
              onMouseLeave={(e) => {
                (e.currentTarget as HTMLElement).style.transform = '';
                (e.currentTarget as HTMLElement).style.boxShadow = '';
              }}
            >
              <span style={{ fontSize: 18 }}>{node.icon}</span>
              <div>
                <div style={{ fontSize: 12, fontWeight: 600, color: '#c4b5fd' }}>{node.label}</div>
                <div style={{ fontSize: 10, color: 'rgba(196,181,253,0.6)', marginTop: 2 }}>
                  LLM · DeepSeek / OpenAI
                </div>
              </div>
            </div>
          </Tooltip>
        ))}
      </div>

      {/* Section: 工具节点 */}
      <div style={{ padding: '6px 12px 12px' }}>
        <div style={{ fontSize: 10, color: '#475569', textTransform: 'uppercase', letterSpacing: '0.08em', marginBottom: 8 }}>
          🛠️ 工具节点
        </div>
        {PALETTE_NODES.filter((n) => n.type === 'TOOL').map((node) => (
          <Tooltip key={node.type + node.label} title={node.description} placement="right">
            <div
              draggable
              onDragStart={(e) => handleDragStart(e, node)}
              style={{
                background: 'linear-gradient(135deg, #065032 0%, #065f46 100%)',
                borderRadius: 10,
                padding: '10px 12px',
                marginBottom: 8,
                cursor: 'grab',
                border: '1px solid rgba(5, 150, 105, 0.3)',
                display: 'flex',
                alignItems: 'center',
                gap: 8,
                transition: 'transform 0.15s, box-shadow 0.15s',
              }}
              onMouseEnter={(e) => {
                (e.currentTarget as HTMLElement).style.transform = 'translateY(-1px)';
                (e.currentTarget as HTMLElement).style.boxShadow = '0 4px 12px rgba(5,150,105,0.3)';
              }}
              onMouseLeave={(e) => {
                (e.currentTarget as HTMLElement).style.transform = '';
                (e.currentTarget as HTMLElement).style.boxShadow = '';
              }}
            >
              <span style={{ fontSize: 18 }}>{node.icon}</span>
              <div>
                <div style={{ fontSize: 12, fontWeight: 600, color: '#6ee7b7' }}>{node.label}</div>
                <div style={{ fontSize: 10, color: 'rgba(110,231,183,0.6)', marginTop: 2 }}>
                  火山引擎 TTS
                </div>
              </div>
            </div>
          </Tooltip>
        ))}
      </div>

      {/* 分隔 */}
      <div style={{ flex: 1 }} />

      {/* 底部提示 */}
      <div
        style={{
          padding: '12px 16px',
          borderTop: '1px solid rgba(255,255,255,0.06)',
          fontSize: 11,
          color: '#475569',
          lineHeight: 1.5,
        }}
      >
        💡 拖拽节点到右侧画布<br />
        连接节点构建流程
      </div>
    </aside>
  );
}
