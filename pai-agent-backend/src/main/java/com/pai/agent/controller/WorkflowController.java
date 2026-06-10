package com.pai.agent.controller;

import com.pai.agent.dto.request.WorkflowSaveRequest;
import com.pai.agent.dto.response.WorkflowResponse;
import com.pai.agent.model.WorkflowDefinition;
import com.pai.agent.model.WorkflowEdge;
import com.pai.agent.model.WorkflowNode;
import com.pai.agent.store.IWorkflowStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final IWorkflowStore workflowStore;

    /** 创建工作流 */
    @PostMapping
    public ResponseEntity<WorkflowResponse> createWorkflow(@RequestBody WorkflowSaveRequest request) {
        log.info("Creating workflow: {}", request.getName());
        WorkflowDefinition def = buildDefinition(null, request);
        WorkflowDefinition saved = workflowStore.save(def);
        return ResponseEntity.ok(WorkflowResponse.from(saved));
    }

    /** 获取工作流详情 */
    @GetMapping("/{id}")
    public ResponseEntity<WorkflowResponse> getWorkflow(@PathVariable String id) {
        return workflowStore.findById(id)
                .map(def -> ResponseEntity.ok(WorkflowResponse.from(def)))
                .orElse(ResponseEntity.notFound().build());
    }

    /** 列出所有工作流 */
    @GetMapping
    public ResponseEntity<List<WorkflowResponse>> listWorkflows() {
        List<WorkflowResponse> list = workflowStore.findAll().stream()
                .map(WorkflowResponse::from)
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    /** 更新工作流（保存画布） */
    @PutMapping("/{id}")
    public ResponseEntity<WorkflowResponse> updateWorkflow(@PathVariable String id,
                                                            @RequestBody WorkflowSaveRequest request) {
        return workflowStore.findById(id)
                .map(existing -> {
                    WorkflowDefinition updated = buildDefinition(id, request);
                    updated.setCreatedAt(existing.getCreatedAt());
                    WorkflowDefinition saved = workflowStore.save(updated);
                    return ResponseEntity.ok(WorkflowResponse.from(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /** 删除工作流 */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkflow(@PathVariable String id) {
        workflowStore.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private WorkflowDefinition buildDefinition(String id, WorkflowSaveRequest request) {
        List<WorkflowNode> nodes = request.getNodes() == null ? List.of() :
                request.getNodes().stream().map(dto -> WorkflowNode.builder()
                        .id(dto.getId())
                        .type(dto.getType())
                        .label(dto.getLabel())
                        .config(dto.getConfig())
                        .position(dto.getPosition())
                        .build()).collect(Collectors.toList());

        List<WorkflowEdge> edges = request.getEdges() == null ? List.of() :
                request.getEdges().stream().map(dto -> WorkflowEdge.builder()
                        .id(dto.getId())
                        .source(dto.getSource())
                        .target(dto.getTarget())
                        .sourceHandle(dto.getSourceHandle())
                        .targetHandle(dto.getTargetHandle())
                        .build()).collect(Collectors.toList());

        return WorkflowDefinition.builder()
                .id(id != null ? id : UUID.randomUUID().toString())
                .name(request.getName())
                .description(request.getDescription())
                .nodes(nodes)
                .edges(edges)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
