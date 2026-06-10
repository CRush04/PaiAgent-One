package com.pai.agent.store;

import com.pai.agent.model.WorkflowDefinition;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryWorkflowStore implements IWorkflowStore {

    private final Map<String, WorkflowDefinition> store = new ConcurrentHashMap<>();

    @Override
    public WorkflowDefinition save(WorkflowDefinition definition) {
        store.put(definition.getId(), definition);
        return definition;
    }

    @Override
    public Optional<WorkflowDefinition> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<WorkflowDefinition> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteById(String id) {
        store.remove(id);
    }
}
