package com.pai.agent.store;

import com.pai.agent.model.WorkflowDefinition;

import java.util.List;
import java.util.Optional;

public interface IWorkflowStore {

    WorkflowDefinition save(WorkflowDefinition definition);

    Optional<WorkflowDefinition> findById(String id);

    List<WorkflowDefinition> findAll();

    void deleteById(String id);
}
