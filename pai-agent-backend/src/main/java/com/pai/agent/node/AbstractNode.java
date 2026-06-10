package com.pai.agent.node;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * L2 节点执行层 - 抽象基类（模板方法模式）
 */
@Slf4j
public abstract class AbstractNode implements INode {

    protected final String nodeId;
    protected final String nodeType;
    protected final Map<String, Object> config;

    protected AbstractNode(String nodeId, String nodeType, Map<String, Object> config) {
        this.nodeId = nodeId;
        this.nodeType = nodeType;
        this.config = config != null ? config : Map.of();
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        log.debug("[{}] Node {} starting execution, input keys: {}", nodeType, nodeId, input.keySet());
        try {
            Map<String, Object> output = doExecute(input);
            log.debug("[{}] Node {} completed, output keys: {}", nodeType, nodeId, output.keySet());
            return output;
        } catch (Exception e) {
            log.error("[{}] Node {} failed: {}", nodeType, nodeId, e.getMessage(), e);
            throw e;
        }
    }

    /** 子类实现具体执行逻辑 */
    protected abstract Map<String, Object> doExecute(Map<String, Object> input);

    /** 从 config 中安全获取字符串值 */
    protected String getConfigString(String key, String defaultValue) {
        Object val = config.get(key);
        return val != null ? val.toString() : defaultValue;
    }

    /** 从 config 中安全获取 Double 值 */
    protected Double getConfigDouble(String key, Double defaultValue) {
        Object val = config.get(key);
        if (val == null) return defaultValue;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
