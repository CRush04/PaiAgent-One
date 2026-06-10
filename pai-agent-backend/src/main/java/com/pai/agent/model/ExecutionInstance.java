package com.pai.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionInstance {

    private String id;
    private String workflowId;
    private ExecutionStatus status;
    private Map<String, Object> inputs;
    private Map<String, Object> outputs;
    private Map<String, NodeExecutionRecord> nodeRecords;
    private String errorMessage;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NodeExecutionRecord {
        private String nodeId;
        private String nodeType;
        private ExecutionStatus status;
        private Map<String, Object> input;
        private Map<String, Object> output;
        private String errorMessage;
        private long durationMs;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
    }
}
