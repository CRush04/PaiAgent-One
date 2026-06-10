package com.pai.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowNode {

    /** 节点唯一 ID */
    private String id;

    /** 节点类型：INPUT / LLM / TOOL / END */
    private String type;

    /** 节点标签（显示名称） */
    private String label;

    /** 节点配置（模型名、prompt、音色等） */
    private Map<String, Object> config;

    /** 画布位置 */
    private Map<String, Object> position;
}
