package com.pai.agent.node;

import java.util.HashMap;
import java.util.Map;

/**
 * 结束节点 - 标记执行完成，传递最终输出
 */
public class EndNode extends AbstractNode {

    public EndNode(String nodeId, Map<String, Object> config) {
        super(nodeId, "END", config);
    }

    @Override
    public String getTypeId() {
        return "END";
    }

    @Override
    protected Map<String, Object> doExecute(Map<String, Object> input) {
        // 直接传递所有上游输入作为最终输出
        return new HashMap<>(input);
    }
}
