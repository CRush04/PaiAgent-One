export const NODE_TYPES = {
  INPUT: 'INPUT',
  LLM: 'LLM',
  TOOL: 'TOOL',
  END: 'END',
} as const;

export type NodeTypeKey = keyof typeof NODE_TYPES;

export const PALETTE_NODES = [
  {
    type: 'LLM' as const,
    label: '大模型节点',
    description: '调用 AI 大模型处理文本',
    icon: '🤖',
    color: '#7c3aed',
    defaultConfig: {
      provider: 'deepseek',
      model: 'deepseek-chat',
      systemPrompt: '你是一个专业的 AI 助手，请处理用户的输入。',
      temperature: 0.7,
    },
  },
  {
    type: 'TOOL' as const,
    label: '音频合成工具',
    description: '超拟人语音合成（火山引擎 TTS）',
    icon: '🎙️',
    color: '#059669',
    defaultConfig: {
      toolName: 'volcengine_tts',
      voiceType: 'zh_female_cancan_mars_bigtts',
      encoding: 'mp3',
      speedRatio: 1.0,
    },
  },
];

export const NODE_TYPE_COLORS: Record<string, string> = {
  INPUT: '#3b82f6',
  LLM: '#7c3aed',
  TOOL: '#059669',
  END: '#64748b',
};

export const NODE_TYPE_LABELS: Record<string, string> = {
  INPUT: '用户输入',
  LLM: '大模型',
  TOOL: '工具',
  END: '结束',
};

export const VOICE_TYPE_OPTIONS = [
  { value: 'zh_female_cancan_mars_bigtts', label: '粲粲（女声·温柔）' },
  { value: 'zh_male_qn_qingse', label: '青涩青年（男声）' },
  { value: 'zh_female_shuangkuaishuoshi', label: '爽快思思（女声）' },
  { value: 'zh_male_zhhq', label: '磁性男声' },
];

export const DEFAULT_WORKFLOW_ID = 'default-podcast-workflow';
