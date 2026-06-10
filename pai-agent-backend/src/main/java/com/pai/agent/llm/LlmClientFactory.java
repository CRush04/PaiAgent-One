package com.pai.agent.llm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * L1 模型调用层 - ChatClient 工厂
 * 当前默认使用 Spring AI 自动配置的 ChatClient（OpenAI 兼容接口 / DeepSeek）
 * 后续可注册多个 provider 对应的 ChatClient
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LlmClientFactory {

    /** Spring AI 自动配置的 ChatClient.Builder */
    private final ChatClient.Builder chatClientBuilder;

    /**
     * 根据 provider 获取 ChatClient
     * 当前 MVP 阶段统一使用 application.yml 中配置的默认客户端
     */
    public ChatClient getClient(String provider) {
        log.debug("Getting LLM client for provider: {}", provider);
        return chatClientBuilder.build();
    }

    /** 获取默认 ChatClient */
    public ChatClient getDefaultClient() {
        return chatClientBuilder.build();
    }
}
