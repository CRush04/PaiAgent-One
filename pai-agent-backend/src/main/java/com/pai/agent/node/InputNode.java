package com.pai.agent.node;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户输入节点 - 直接 pass-through，将用户输入传递给下游
 */
public class InputNode extends AbstractNode {

    public InputNode(String nodeId, Map<String, Object> config) {
        super(nodeId, "INPUT", config);
    }

    @Override
    public String getTypeId() {
        return "INPUT";
    }

    @Override
    protected Map<String, Object> doExecute(Map<String, Object> input) {
        // Pass-through：原样返回输入
        return new HashMap<>(input);
    }
}
