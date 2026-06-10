package com.pai.agent.dto.request;

import lombok.Data;

import java.util.Map;

@Data
public class ExecutionTriggerRequest {
    private String workflowId;
    private Map<String, Object> inputs;
}
