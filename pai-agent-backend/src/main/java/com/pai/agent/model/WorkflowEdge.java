package com.pai.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowEdge {

    /** 边唯一 ID */
    private String id;

    /** 源节点 ID */
    private String source;

    /** 目标节点 ID */
    private String target;

    /** 源节点 handle */
    private String sourceHandle;

    /** 目标节点 handle */
    private String targetHandle;
}
