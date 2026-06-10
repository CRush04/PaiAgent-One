package com.pai.agent.node;

import com.pai.agent.llm.LlmClientFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;

import java.util.HashMap;
import java.util.Map;

/**
 * 大模型节点 - 调用 LLM 处理文本
 * config 字段：
 *   - provider: 提供商（openai/deepseek），默认 deepseek
 *   - model: 模型名，默认 deepseek-chat
 *   - systemPrompt: 系统提示词
 *   - temperature: 温度，默认 0.7
 */
@Slf4j
public class LlmNode extends AbstractNode {

    private final LlmClientFactory llmClientFactory;

    public LlmNode(String nodeId, Map<String, Object> config, LlmClientFactory llmClientFactory) {
        super(nodeId, "LLM", config);
        this.llmClientFactory = llmClientFactory;
    }

    @Override
    public String getTypeId() {
        return "LLM";
    }

    @Override
    protected Map<String, Object> doExecute(Map<String, Object> input) {
        String provider = getConfigString("provider", "deepseek");
        String systemPrompt = getConfigString("systemPrompt",
                "你是一个专业的 AI 播客主持人，请用生动、简洁、有趣的语言处理用户的内容，字数控制在 200 字以内。");

        Object textObj = input.get("text");
        String userMessage = textObj != null ? textObj.toString() : "";

        if (userMessage.isBlank()) {
            throw new IllegalArgumentException("LlmNode: input 'text' is empty");
        }

        log.info("[LLM] Calling LLM provider={}, systemPrompt length={}, userMessage length={}",
                provider, systemPrompt.length(), userMessage.length());

        ChatClient chatClient = llmClientFactory.getClient(provider);

        String response = chatClient.prompt()
                .system(systemPrompt)
                .user(userMessage)
                .call()
                .content();

        log.info("[LLM] LLM response length={}", response != null ? response.length() : 0);

        Map<String, Object> output = new HashMap<>();
        output.put("text", response);
        output.put("originalText", userMessage);
        output.put("provider", provider);
        return output;
    }
}
