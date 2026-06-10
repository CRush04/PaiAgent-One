package com.pai.agent.controller;

import com.pai.agent.dto.request.ExecutionTriggerRequest;
import com.pai.agent.dto.response.ExecutionStartResponse;
import com.pai.agent.engine.GraphRunner;
import com.pai.agent.model.WorkflowDefinition;
import com.pai.agent.sse.SseEmitterManager;
import com.pai.agent.store.IWorkflowStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ExecutionController {

    private final IWorkflowStore workflowStore;
    private final GraphRunner graphRunner;
    private final SseEmitterManager sseEmitterManager;

    private final ExecutorService executorService = Executors.newCachedThreadPool();

    /**
     * 触发工作流执行
     * 异步执行，立即返回 executionId 供前端订阅 SSE
     */
    @PostMapping("/executions")
    public ResponseEntity<ExecutionStartResponse> triggerExecution(
            @RequestBody ExecutionTriggerRequest request) {

        String workflowId = request.getWorkflowId();
        log.info("Triggering execution for workflowId={}", workflowId);

        WorkflowDefinition definition = workflowStore.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));

        String executionId = UUID.randomUUID().toString();
        Map<String, Object> inputs = request.getInputs() != null ? request.getInputs() : Map.of();

        // 异步执行工作流
        executorService.submit(() -> {
            try {
                log.info("Async execution started executionId={}", executionId);
                graphRunner.run(definition, inputs, executionId);
                log.info("Async execution finished executionId={}", executionId);
            } catch (Exception e) {
                log.error("Async execution failed executionId={}: {}", executionId, e.getMessage(), e);
                sseEmitterManager.completeWithError(executionId, e);
            }
        });

        return ResponseEntity.ok(ExecutionStartResponse.builder()
                .executionId(executionId)
                .workflowId(workflowId)
                .status("RUNNING")
                .build());
    }

    /**
     * 订阅执行事件流（SSE）
     * 前端先调用 POST /executions 获取 executionId，再订阅此接口
     */
    @GetMapping(value = "/executions/{executionId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeEvents(@PathVariable String executionId) {
        log.info("SSE subscription for executionId={}", executionId);
        return sseEmitterManager.createEmitter(executionId);
    }
}
