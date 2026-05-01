package com.videoagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "video-agent.image")
public class ImageProperties {

    private Map<String, ModelConfig> models;
    private String defaultModel;
    private String highQuality;
    private List<String> fallbackChain;

    @Data
    public static class ModelConfig {
        private String provider;
        private String accessKey;
        private String secretKey;
        private String apiKey;
        private String baseUrl;
        private String modelName;
        private String defaultAspectRatio;
    }
}
