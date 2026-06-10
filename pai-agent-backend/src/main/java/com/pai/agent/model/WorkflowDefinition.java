package com.pai.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowDefinition {

    private String id;
    private String name;
    private String description;
    private List<WorkflowNode> nodes;
    private List<WorkflowEdge> edges;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
