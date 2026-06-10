package com.pai.agent.engine;

import com.pai.agent.llm.LlmClientFactory;
import com.pai.agent.model.*;
import com.pai.agent.node.*;
import com.pai.agent.sse.SseEmitterManager;
import com.pai.agent.sse.SseEventType;
import com.pai.agent.tool.ITool;
import com.pai.agent.tool.VolcEngineTtsTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * L3 编排层 - 自定义图执行引擎
 * 基于 Kahn 拓扑排序的工作流图执行器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GraphRunner {

    private final LlmClientFactory llmClientFactory;
    private final VolcEngineTtsTool volcEngineTtsTool;
    private final SseEmitterManager sseEmitterManager;

    /**
     * 执行工作流图
     * @param definition 工作流定义
     * @param inputs     用户输入参数
     * @param executionId 执行 ID（用于 SSE 推送）
     * @return 执行实例
     */
    public ExecutionInstance run(WorkflowDefinition definition, Map<String, Object> inputs,
                                  String executionId) {
        log.info("[GraphRunner] Starting execution executionId={}, workflowId={}",
                executionId, definition.getId());

        // 初始化状态管理器
        StateManager stateManager = new StateManager();
        stateManager.initialize(inputs);

        NodeAdapter nodeAdapter = new NodeAdapter();

        // 构建节点映射
        Map<String, WorkflowNode> nodeMap = new HashMap<>();
        for (WorkflowNode node : definition.getNodes()) {
            nodeMap.put(node.getId(), node);
        }

        // 构建上游节点映射 nodeId -> List<upstreamNodeId>
        Map<String, List<String>> upstreamMap = buildUpstreamMap(definition.getEdges(), nodeMap.keySet());

        // Kahn 拓扑排序
        List<String> sortedNodeIds = topologicalSort(definition.getNodes(), definition.getEdges());
        log.info("[GraphRunner] Execution order: {}", sortedNodeIds);

        // 初始化执行记录
        Map<String, ExecutionInstance.NodeExecutionRecord> nodeRecords = new LinkedHashMap<>();
        for (String nodeId : sortedNodeIds) {
            WorkflowNode node = nodeMap.get(nodeId);
            nodeRecords.put(nodeId, ExecutionInstance.NodeExecutionRecord.builder()
                    .nodeId(nodeId)
                    .nodeType(node.getType())
                    .status(ExecutionStatus.PENDING)
                    .build());
        }

        // 推送执行开始事件
        sendSseEvent(executionId, SseEventType.EXECUTION_STARTED, Map.of(
                "executionId", executionId,
                "workflowId", definition.getId(),
                "timestamp", LocalDateTime.now().toString()
        ));

        String failedNodeId = null;
        String errorMessage = null;

        // 按拓扑顺序逐节点执行
        for (String nodeId : sortedNodeIds) {
            WorkflowNode node = nodeMap.get(nodeId);
            ExecutionInstance.NodeExecutionRecord record = nodeRecords.get(nodeId);

            // 推送节点开始事件
            record.setStatus(ExecutionStatus.RUNNING);
            record.setStartedAt(LocalDateTime.now());

            sendSseEvent(executionId, SseEventType.NODE_STARTED, Map.of(
                    "executionId", executionId,
                    "nodeId", nodeId,
                    "nodeType", node.getType(),
                    "timestamp", LocalDateTime.now().toString()
            ));

            try {
                // 适配输入
                List<String> upstreamIds = upstreamMap.getOrDefault(nodeId, List.of());
                Map<String, Object> nodeInput = nodeAdapter.adaptInput(node, stateManager, upstreamIds);
                record.setInput(nodeInput);

                // 执行节点
                long start = System.currentTimeMillis();
                INode execNode = createNode(node);
                Map<String, Object> nodeOutput = execNode.execute(nodeInput);
                long duration = System.currentTimeMillis() - start;

                // 写回状态
                nodeAdapter.adaptOutput(node, nodeOutput, stateManager);

                // 更新记录
                record.setStatus(ExecutionStatus.SUCCESS);
                record.setOutput(nodeOutput);
                record.setDurationMs(duration);
                record.setCompletedAt(LocalDateTime.now());

                // 推送节点完成事件
                sendSseEvent(executionId, SseEventType.NODE_COMPLETED, Map.of(
                        "executionId", executionId,
                        "nodeId", nodeId,
                        "nodeType", node.getType(),
                        "output", sanitizeOutput(nodeOutput),
                        "durationMs", duration,
                        "timestamp", LocalDateTime.now().toString()
                ));

                log.info("[GraphRunner] Node {} completed in {}ms", nodeId, duration);

            } catch (Exception e) {
                log.error("[GraphRunner] Node {} failed: {}", nodeId, e.getMessage(), e);

                record.setStatus(ExecutionStatus.FAILED);
                record.setErrorMessage(e.getMessage());
                record.setCompletedAt(LocalDateTime.now());
                failedNodeId = nodeId;
                errorMessage = e.getMessage();

                // 推送节点失败事件
                sendSseEvent(executionId, SseEventType.NODE_FAILED, Map.of(
                        "executionId", executionId,
                        "nodeId", nodeId,
                        "nodeType", node.getType(),
                        "error", e.getMessage(),
                        "timestamp", LocalDateTime.now().toString()
                ));

                break; // 节点失败则终止图执行
            }
        }

        // 构建最终执行实例
        boolean success = failedNodeId == null;
        Map<String, Object> finalOutputs = stateManager.getGlobalState();

        ExecutionInstance instance = ExecutionInstance.builder()
                .id(executionId)
                .workflowId(definition.getId())
                .status(success ? ExecutionStatus.SUCCESS : ExecutionStatus.FAILED)
                .inputs(inputs)
                .outputs(new HashMap<>(finalOutputs))
                .nodeRecords(nodeRecords)
                .errorMessage(errorMessage)
                .completedAt(LocalDateTime.now())
                .build();

        // 推送执行完成/失败事件
        if (success) {
            sendSseEvent(executionId, SseEventType.EXECUTION_COMPLETED, Map.of(
                    "executionId", executionId,
                    "status", "SUCCESS",
                    "outputs", sanitizeOutput(finalOutputs),
                    "timestamp", LocalDateTime.now().toString()
            ));
        } else {
            sendSseEvent(executionId, SseEventType.EXECUTION_FAILED, Map.of(
                    "executionId", executionId,
                    "status", "FAILED",
                    "error", Objects.requireNonNullElse(errorMessage, "Unknown error"),
                    "failedNodeId", Objects.requireNonNullElse(failedNodeId, ""),
                    "timestamp", LocalDateTime.now().toString()
            ));
        }

        // 关闭 SSE 连接
        sseEmitterManager.complete(executionId);

        log.info("[GraphRunner] Execution {} finished with status={}", executionId, instance.getStatus());
        return instance;
    }

    /**
     * Kahn 算法拓扑排序
     */
    private List<String> topologicalSort(List<WorkflowNode> nodes, List<WorkflowEdge> edges) {
        // 入度计数
        Map<String, Integer> inDegree = new HashMap<>();
        // 邻接表
        Map<String, List<String>> adjList = new HashMap<>();

        for (WorkflowNode node : nodes) {
            inDegree.put(node.getId(), 0);
            adjList.put(node.getId(), new ArrayList<>());
        }

        for (WorkflowEdge edge : edges) {
            adjList.get(edge.getSource()).add(edge.getTarget());
            inDegree.merge(edge.getTarget(), 1, Integer::sum);
        }

        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        List<String> sorted = new ArrayList<>();
        while (!queue.isEmpty()) {
            String nodeId = queue.poll();
            sorted.add(nodeId);
            for (String neighbor : adjList.get(nodeId)) {
                int newDegree = inDegree.merge(neighbor, -1, Integer::sum);
                if (newDegree == 0) {
                    queue.offer(neighbor);
                }
            }
        }

        if (sorted.size() != nodes.size()) {
            throw new IllegalArgumentException("Workflow graph contains a cycle!");
        }

        return sorted;
    }

    /**
     * 构建上游节点映射
     */
    private Map<String, List<String>> buildUpstreamMap(List<WorkflowEdge> edges, Set<String> allNodeIds) {
        Map<String, List<String>> upstream = new HashMap<>();
        for (String nodeId : allNodeIds) {
            upstream.put(nodeId, new ArrayList<>());
        }
        for (WorkflowEdge edge : edges) {
            upstream.get(edge.getTarget()).add(edge.getSource());
        }
        return upstream;
    }

    /**
     * 根据节点定义创建对应的 INode 实例
     */
    private INode createNode(WorkflowNode node) {
        String type = node.getType();
        Map<String, Object> config = node.getConfig() != null ? node.getConfig() : Map.of();

        return switch (type.toUpperCase()) {
            case "INPUT" -> new InputNode(node.getId(), config);
            case "LLM" -> new LlmNode(node.getId(), config, llmClientFactory);
            case "TOOL" -> {
                Map<String, ITool> toolMap = Map.of(
                        volcEngineTtsTool.getName(), volcEngineTtsTool
                );
                yield new ToolNode(node.getId(), config, toolMap);
            }
            case "END" -> new EndNode(node.getId(), config);
            default -> throw new IllegalArgumentException("Unknown node type: " + type);
        };
    }

    /** 过滤输出中的大型字段（如 base64 音频），避免 SSE 消息过大 */
    private Map<String, Object> sanitizeOutput(Map<String, Object> output) {
        Map<String, Object> sanitized = new HashMap<>();
        for (Map.Entry<String, Object> entry : output.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            // 过滤长字符串（base64 音频等）
            if (val instanceof String str && str.length() > 500) {
                sanitized.put(key, "[LARGE_DATA:" + str.length() + "chars]");
            } else {
                sanitized.put(key, val);
            }
        }
        return sanitized;
    }

    private void sendSseEvent(String executionId, SseEventType type, Map<String, Object> data) {
        try {
            sseEmitterManager.sendEvent(executionId, type, data);
        } catch (Exception e) {
            log.warn("[GraphRunner] Failed to send SSE event {}: {}", type, e.getMessage());
        }
    }
}
