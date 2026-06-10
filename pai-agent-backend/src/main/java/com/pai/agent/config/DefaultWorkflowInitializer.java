package com.pai.agent.config;

import com.pai.agent.model.WorkflowDefinition;
import com.pai.agent.model.WorkflowEdge;
import com.pai.agent.model.WorkflowNode;
import com.pai.agent.store.IWorkflowStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用启动时预置默认工作流
 * 包含完整的 InputNode → LlmNode → TtsToolNode → EndNode 四节点流水线
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DefaultWorkflowInitializer {

    public static final String DEFAULT_WORKFLOW_ID = "default-podcast-workflow";

    @Bean
    public ApplicationRunner initDefaultWorkflow(IWorkflowStore workflowStore) {
        return args -> {
            if (workflowStore.findById(DEFAULT_WORKFLOW_ID).isPresent()) {
                log.info("Default workflow already exists, skipping initialization");
                return;
            }

            // 节点位置
            Map<String, Object> pos1 = Map.of("x", 100.0, "y", 200.0);
            Map<String, Object> pos2 = Map.of("x", 350.0, "y", 200.0);
            Map<String, Object> pos3 = Map.of("x", 600.0, "y", 200.0);
            Map<String, Object> pos4 = Map.of("x", 850.0, "y", 200.0);

            // LLM 节点配置
            Map<String, Object> llmConfig = new HashMap<>();
            llmConfig.put("provider", "deepseek");
            llmConfig.put("model", "deepseek-chat");
            llmConfig.put("systemPrompt", "你是一个专业的 AI 播客主持人，请把用户输入的内容改写成适合播客播出的脚本，语言生动有趣，字数控制在 150 字以内。");
            llmConfig.put("temperature", 0.7);

            // TTS 节点配置
            Map<String, Object> ttsConfig = new HashMap<>();
            ttsConfig.put("toolName", "volcengine_tts");
            ttsConfig.put("voiceType", "zh_female_cancan_mars_bigtts");
            ttsConfig.put("encoding", "mp3");
            ttsConfig.put("speedRatio", 1.0);

            List<WorkflowNode> nodes = List.of(
                    WorkflowNode.builder()
                            .id("node-input")
                            .type("INPUT")
                            .label("用户输入")
                            .config(Map.of())
                            .position(pos1)
                            .build(),
                    WorkflowNode.builder()
                            .id("node-llm")
                            .type("LLM")
                            .label("AI 播客脚本生成")
                            .config(llmConfig)
                            .position(pos2)
                            .build(),
                    WorkflowNode.builder()
                            .id("node-tts")
                            .type("TOOL")
                            .label("超拟人语音合成")
                            .config(ttsConfig)
                            .position(pos3)
                            .build(),
                    WorkflowNode.builder()
                            .id("node-end")
                            .type("END")
                            .label("结束")
                            .config(Map.of())
                            .position(pos4)
                            .build()
            );

            List<WorkflowEdge> edges = List.of(
                    WorkflowEdge.builder()
                            .id("edge-1")
                            .source("node-input")
                            .target("node-llm")
                            .build(),
                    WorkflowEdge.builder()
                            .id("edge-2")
                            .source("node-llm")
                            .target("node-tts")
                            .build(),
                    WorkflowEdge.builder()
                            .id("edge-3")
                            .source("node-tts")
                            .target("node-end")
                            .build()
            );

            WorkflowDefinition defaultWorkflow = WorkflowDefinition.builder()
                    .id(DEFAULT_WORKFLOW_ID)
                    .name("AI 播客工作流")
                    .description("输入任意文本，经 AI 改写后生成播客音频")
                    .nodes(nodes)
                    .edges(edges)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            workflowStore.save(defaultWorkflow);
            log.info("Default workflow '{}' initialized successfully", DEFAULT_WORKFLOW_ID);
        };
    }
}
