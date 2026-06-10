package com.pai.agent.dto.response;

import com.pai.agent.model.WorkflowDefinition;
import com.pai.agent.model.WorkflowEdge;
import com.pai.agent.model.WorkflowNode;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class WorkflowResponse {
    private String id;
    private String name;
    private String description;
    private List<WorkflowNode> nodes;
    private List<WorkflowEdge> edges;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static WorkflowResponse from(WorkflowDefinition def) {
        return WorkflowResponse.builder()
                .id(def.getId())
                .name(def.getName())
                .description(def.getDescription())
                .nodes(def.getNodes())
                .edges(def.getEdges())
                .createdAt(def.getCreatedAt())
                .updatedAt(def.getUpdatedAt())
                .build();
    }
}
