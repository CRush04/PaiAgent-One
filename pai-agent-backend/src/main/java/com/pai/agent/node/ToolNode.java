package com.pai.agent.node;

import com.pai.agent.tool.ITool;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * 工具节点 - 根据 toolName 分发到对应工具实现
 * config 字段：
 *   - toolName: 工具名称（如 volcengine_tts）
 *   - 其他工具特定配置
 */
@Slf4j
public class ToolNode extends AbstractNode {

    private final Map<String, ITool> toolMap;

    public ToolNode(String nodeId, Map<String, Object> config, Map<String, ITool> toolMap) {
        super(nodeId, "TOOL", config);
        this.toolMap = toolMap;
    }

    @Override
    public String getTypeId() {
        return "TOOL";
    }

    @Override
    protected Map<String, Object> doExecute(Map<String, Object> input) {
        String toolName = getConfigString("toolName", "");
        if (toolName.isBlank()) {
            throw new IllegalArgumentException("ToolNode: config 'toolName' is required");
        }

        ITool tool = toolMap.get(toolName);
        if (tool == null) {
            throw new IllegalArgumentException("ToolNode: unknown tool '" + toolName + "'");
        }

        log.info("[TOOL] Executing tool={}", toolName);
        return tool.execute(input, config);
    }
}
