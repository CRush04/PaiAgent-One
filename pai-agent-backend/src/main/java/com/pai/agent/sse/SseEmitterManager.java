package com.pai.agent.sse;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class SseEmitterManager {

    private final Map<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    /** 创建并注册 SSE 连接，超时 10 分钟 */
    public SseEmitter createEmitter(String executionId) {
        SseEmitter emitter = new SseEmitter(600_000L);

        emitter.onTimeout(() -> {
            log.warn("SSE emitter timeout for executionId={}", executionId);
            emitterMap.remove(executionId);
        });

        emitter.onError(ex -> {
            log.error("SSE emitter error for executionId={}", executionId, ex);
            emitterMap.remove(executionId);
        });

        emitter.onCompletion(() -> {
            log.debug("SSE emitter completed for executionId={}", executionId);
            emitterMap.remove(executionId);
        });

        emitterMap.put(executionId, emitter);
        return emitter;
    }

    /** 发送事件 */
    public void sendEvent(String executionId, SseEventType type, Object data) {
        SseEmitter emitter = emitterMap.get(executionId);
        if (emitter == null) {
            log.warn("No SSE emitter found for executionId={}", executionId);
            return;
        }

        try {
            String json = objectMapper.writeValueAsString(data);
            emitter.send(SseEmitter.event()
                    .name(type.name())
                    .data(json));
        } catch (IOException e) {
            log.error("Failed to send SSE event type={} for executionId={}", type, executionId, e);
            emitterMap.remove(executionId);
        }
    }

    /** 完成并注销连接 */
    public void complete(String executionId) {
        SseEmitter emitter = emitterMap.remove(executionId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception e) {
                log.warn("Error completing SSE emitter for executionId={}", executionId, e);
            }
        }
    }

    /** 以错误完成 */
    public void completeWithError(String executionId, Throwable ex) {
        SseEmitter emitter = emitterMap.remove(executionId);
        if (emitter != null) {
            emitter.completeWithError(ex);
        }
    }
}
