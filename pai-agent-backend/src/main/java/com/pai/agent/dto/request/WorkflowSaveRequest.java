package com.pai.agent.dto.request;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class WorkflowSaveRequest {
    private String name;
    private String description;
    private List<NodeDTO> nodes;
    private List<EdgeDTO> edges;

    @Data
    public static class NodeDTO {
        private String id;
        private String type;
        private String label;
        private Map<String, Object> config;
        private Map<String, Object> position;
    }

    @Data
    public static class EdgeDTO {
        private String id;
        private String source;
        private String target;
        private String sourceHandle;
        private String targetHandle;
    }
}
