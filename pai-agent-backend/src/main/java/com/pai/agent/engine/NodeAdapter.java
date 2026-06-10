package com.pai.agent.engine;

import com.pai.agent.model.WorkflowNode;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * L3 编排层 - NodeAdapter
 * 桥接编排层节点 ↔ 执行层节点
 * 负责 State ↔ I/O 转换，屏蔽差异
 */
@Slf4j
public class NodeAdapter {

    /**
     * 将 StateManager 中的全局状态转换为当前节点的输入
     * 策略：传入当前全局状态快照（包含所有上游输出）
     */
    public Map<String, Object> adaptInput(WorkflowNode node, StateManager state,
                                           List<String> upstreamNodeIds) {
        Map<String, Object> input = new HashMap<>();

        // 从直接上游节点的输出中收集输入
        for (String upstreamId : upstreamNodeIds) {
            Map<String, Object> upstreamOutput = state.getNodeOutput(upstreamId);
            if (upstreamOutput != null) {
                input.putAll(upstreamOutput);
            }
        }

        // 如果没有上游节点（InputNode），使用全局初始状态
        if (input.isEmpty()) {
            input.putAll(state.getGlobalState());
        }

        log.debug("[NodeAdapter] Adapted input for node={}, keys={}", node.getId(), input.keySet());
        return input;
    }

    /**
     * 将节点执行输出写回 StateManager
     */
    public void adaptOutput(WorkflowNode node, Map<String, Object> output, StateManager state) {
        state.setNodeOutput(node.getId(), output);
        log.debug("[NodeAdapter] Adapted output for node={}, keys={}", node.getId(), output.keySet());
    }
}
