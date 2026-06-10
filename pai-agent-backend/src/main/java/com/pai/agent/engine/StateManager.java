package com.pai.agent.engine;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * L3 编排层 - 共享状态管理器
 * 负责节点间数据传递和全局状态维护
 */
@Slf4j
public class StateManager {

    /** 全局状态（所有节点共享） */
    private final Map<String, Object> globalState = new ConcurrentHashMap<>();

    /** 各节点的输出快照 nodeId -> output */
    private final Map<String, Map<String, Object>> nodeOutputs = new ConcurrentHashMap<>();

    /** 初始化全局状态 */
    public void initialize(Map<String, Object> inputs) {
        if (inputs != null) {
            globalState.putAll(inputs);
        }
        log.debug("[StateManager] Initialized with keys: {}", globalState.keySet());
    }

    /** 写入节点输出 */
    public void setNodeOutput(String nodeId, Map<String, Object> output) {
        nodeOutputs.put(nodeId, new HashMap<>(output));
        // 同步更新全局状态
        globalState.putAll(output);
        log.debug("[StateManager] Node {} output saved, keys: {}", nodeId, output.keySet());
    }

    /** 获取指定节点的输出 */
    public Map<String, Object> getNodeOutput(String nodeId) {
        return nodeOutputs.getOrDefault(nodeId, Map.of());
    }

    /** 获取当前全局状态快照 */
    public Map<String, Object> getGlobalState() {
        return Collections.unmodifiableMap(globalState);
    }

    /** 从全局状态中获取值 */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        Object val = globalState.get(key);
        if (val == null) return null;
        return type.isInstance(val) ? (T) val : null;
    }

    /** 获取所有节点输出（用于 EndNode 收集最终结果） */
    public Map<String, Map<String, Object>> getAllNodeOutputs() {
        return Collections.unmodifiableMap(nodeOutputs);
    }
}
