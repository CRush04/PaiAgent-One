package com.pai.agent.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 火山引擎 TTS 工具
 * 文档：https://www.volcengine.com/docs/6561/79823
 * 注意：Authorization Header 格式为 "Bearer;{token}"（分号分隔，非冒号）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VolcEngineTtsTool implements ITool {

    @Value("${volcengine.tts.app-id}")
    private String appId;

    @Value("${volcengine.tts.access-token}")
    private String accessToken;

    @Value("${volcengine.tts.cluster:volcano_tts}")
    private String cluster;

    @Value("${volcengine.tts.api-url:https://openspeech.bytedance.com/api/v1/tts}")
    private String apiUrl;

    @Value("${volcengine.tts.default-voice-type:zh_female_cancan_mars_bigtts}")
    private String defaultVoiceType;

    @Value("${volcengine.tts.default-encoding:mp3}")
    private String defaultEncoding;

    @Value("${volcengine.tts.default-speed-ratio:1.0}")
    private double defaultSpeedRatio;

    /** 内存缓存音频数据 audioId -> byte[] */
    private final Map<String, byte[]> audioCache = new ConcurrentHashMap<>();

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public String getName() {
        return "volcengine_tts";
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config) {
        Object textObj = input.get("text");
        if (textObj == null || textObj.toString().isBlank()) {
            throw new IllegalArgumentException("VolcEngineTtsTool: input 'text' is required");
        }

        String text = textObj.toString();
        // 截断文本，避免超过 TTS 限制（2048 字节）
        if (text.length() > 400) {
            text = text.substring(0, 400);
            log.warn("TTS text truncated to 400 chars");
        }

        String voiceType = config != null && config.containsKey("voiceType")
                ? config.get("voiceType").toString() : defaultVoiceType;
        String encoding = config != null && config.containsKey("encoding")
                ? config.get("encoding").toString() : defaultEncoding;
        double speedRatio = config != null && config.containsKey("speedRatio")
                ? Double.parseDouble(config.get("speedRatio").toString()) : defaultSpeedRatio;

        log.info("[TTS] Synthesizing text length={}, voiceType={}, encoding={}", text.length(), voiceType, encoding);

        String reqId = UUID.randomUUID().toString();

        // 构建请求体
        Map<String, Object> requestBody = buildRequestBody(text, voiceType, encoding, speedRatio, reqId);

        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // 注意：火山引擎使用分号分隔 Bearer;token
        headers.set("Authorization", "Bearer;" + accessToken);

        try {
            String bodyJson = objectMapper.writeValueAsString(requestBody);
            log.debug("[TTS] Request body: {}", bodyJson);

            HttpEntity<String> entity = new HttpEntity<>(bodyJson, headers);
            Map<String, Object> response = restTemplate.postForObject(apiUrl, entity, Map.class);

            if (response == null) {
                throw new RuntimeException("TTS API returned null response");
            }

            Object codeObj = response.get("code");
            int code = codeObj instanceof Number ? ((Number) codeObj).intValue() : -1;
            log.info("[TTS] API response code={}, message={}", code, response.get("message"));

            if (code != 3000) {
                throw new RuntimeException("TTS API error code=" + code + ", message=" + response.get("message"));
            }

            String audioBase64 = (String) response.get("data");
            if (audioBase64 == null || audioBase64.isBlank()) {
                throw new RuntimeException("TTS API returned empty audio data");
            }

            byte[] audioBytes = Base64.getDecoder().decode(audioBase64);
            String audioId = UUID.randomUUID().toString();
            audioCache.put(audioId, audioBytes);

            // 获取时长
            Object addition = response.get("addition");
            long durationMs = 0;
            if (addition instanceof Map) {
                Object dur = ((Map<?, ?>) addition).get("duration");
                if (dur != null) {
                    durationMs = Long.parseLong(dur.toString());
                }
            }

            log.info("[TTS] Synthesis complete audioId={}, size={}bytes, duration={}ms",
                    audioId, audioBytes.length, durationMs);

            Map<String, Object> output = new HashMap<>();
            output.put("audioId", audioId);
            output.put("audioSize", audioBytes.length);
            output.put("durationMs", durationMs);
            output.put("encoding", encoding);
            output.put("text", text);
            return output;

        } catch (Exception e) {
            log.error("[TTS] Synthesis failed: {}", e.getMessage(), e);
            throw new RuntimeException("TTS synthesis failed: " + e.getMessage(), e);
        }
    }

    /** 获取缓存的音频数据 */
    public byte[] getAudio(String audioId) {
        return audioCache.get(audioId);
    }

    private Map<String, Object> buildRequestBody(String text, String voiceType, String encoding,
                                                   double speedRatio, String reqId) {
        Map<String, Object> app = new HashMap<>();
        app.put("appid", appId);
        app.put("token", accessToken);
        app.put("cluster", cluster);

        Map<String, Object> user = new HashMap<>();
        user.put("uid", "pai-agent-user");

        Map<String, Object> audio = new HashMap<>();
        audio.put("voice_type", voiceType);
        audio.put("encoding", encoding);
        audio.put("speed_ratio", speedRatio);
        audio.put("rate", 24000);

        Map<String, Object> request = new HashMap<>();
        request.put("reqid", reqId);
        request.put("text", text);
        request.put("operation", "query");

        Map<String, Object> body = new HashMap<>();
        body.put("app", app);
        body.put("user", user);
        body.put("audio", audio);
        body.put("request", request);
        return body;
    }
}
