package com.videoagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class KlingClient {

    private static final Logger log = LoggerFactory.getLogger(KlingClient.class);
    private static final String BASE_URL = "https://api-beijing.klingai.com";

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public KlingClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.restTemplate = new RestTemplate();
    }

    public String generateImage(String accessKey, String secretKey, String prompt,
                                 String negativePrompt, String aspectRatio, String modelName) {
        log.info("KlingClient: AK={}, SK length={}", accessKey, secretKey.length());

        String token = generateJwt(accessKey, secretKey);
        log.info("KlingClient: JWT={}", token);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + token);

        Map<String, Object> body = new HashMap<>();
        body.put("model_name", modelName != null ? modelName : "kling-v1");
        body.put("prompt", prompt);
        if (negativePrompt != null && !negativePrompt.isEmpty()) {
            body.put("negative_prompt", negativePrompt);
        }
        body.put("n", 1);
        body.put("aspect_ratio", aspectRatio != null ? aspectRatio : "16:9");
        body.put("cfg_scale", 0.5);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    BASE_URL + "/v1/images/generations", request, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            log.info("Kling image generation response: {}", root);

            if (root.has("code") && root.get("code").asInt() == 0) {
                JsonNode data = root.get("data");
                String taskId = data.get("task_id").asText();
                return pollForResult(accessKey, secretKey, taskId);
            } else {
                String msg = root.has("message") ? root.get("message").asText() : "Unknown error";
                throw new RuntimeException("Kling API error: " + msg);
            }
        } catch (HttpClientErrorException e) {
            log.error("Kling API error: status={}, body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Kling API error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            log.error("Kling image generation failed: {}", e.getMessage());
            throw new RuntimeException("Image generation failed: " + e.getMessage(), e);
        }
    }

    private String pollForResult(String accessKey, String secretKey, String taskId) throws InterruptedException {
        for (int i = 0; i < 60; i++) {
            Thread.sleep(3000);

            String token = generateJwt(accessKey, secretKey);
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + token);

            HttpEntity<Void> request = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    BASE_URL + "/v1/images/generations/" + taskId,
                    HttpMethod.GET, request, String.class);

            try {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode data = root.get("data");
                String status = data.get("task_status").asText();

                if ("succeed".equals(status)) {
                    JsonNode images = data.get("task_result").get("images");
                    if (images.isArray() && !images.isEmpty()) {
                        return images.get(0).get("url").asText();
                    }
                    throw new RuntimeException("No images in result");
                } else if ("failed".equals(status)) {
                    String msg = data.has("task_status_msg") ? data.get("task_status_msg").asText() : "Unknown";
                    throw new RuntimeException("Image generation failed: " + msg);
                }
                log.info("Kling task {} status: {}, waiting...", taskId, status);
            } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                log.warn("Failed to parse response, retrying...");
            }
        }
        throw new RuntimeException("Image generation timed out after 3 minutes");
    }

    private String generateJwt(String accessKey, String secretKey) {
        try {
            // Header
            String header = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

            // Payload
            long now = Instant.now().getEpochSecond();
            String payload = String.format("{\"iss\":\"%s\",\"exp\":%d,\"nbf\":%d}", accessKey, now + 1800, now - 5);
            String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.getBytes(StandardCharsets.UTF_8));

            // Signature
            String content = header + "." + encodedPayload;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            String encodedSignature = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

            return content + "." + encodedSignature;
        } catch (Exception e) {
            throw new RuntimeException("JWT generation failed", e);
        }
    }
}
