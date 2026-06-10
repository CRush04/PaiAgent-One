package com.pai.agent.controller;

import com.pai.agent.tool.VolcEngineTtsTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/tts")
@RequiredArgsConstructor
public class TtsController {

    private final VolcEngineTtsTool volcEngineTtsTool;

    /**
     * 直接合成音频接口（供调试用）
     */
    @PostMapping("/synthesize")
    public ResponseEntity<Map<String, Object>> synthesize(@RequestBody Map<String, Object> request) {
        String text = (String) request.get("text");
        if (text == null || text.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "text is required"));
        }
        try {
            Map<String, Object> result = volcEngineTtsTool.execute(
                    Map.of("text", text),
                    request
            );
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("TTS synthesis failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * 获取已合成的音频文件
     * 前端通过 audioId 获取 mp3 二进制流
     */
    @GetMapping("/audio/{audioId}")
    public ResponseEntity<byte[]> getAudio(@PathVariable String audioId) {
        byte[] audioBytes = volcEngineTtsTool.getAudio(audioId);
        if (audioBytes == null) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("audio/mpeg"));
        headers.setContentLength(audioBytes.length);
        headers.set("Accept-Ranges", "bytes");
        headers.set("Cache-Control", "no-cache");

        return ResponseEntity.ok()
                .headers(headers)
                .body(audioBytes);
    }
}
