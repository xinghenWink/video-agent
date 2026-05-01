package com.videoagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "video-agent.llm")
public class LlmProperties {

    private Map<String, ModelConfig> models;
    private Map<String, String> routing;
    private String highQualityModel;
    private List<String> fallbackChain;

    @Data
    public static class ModelConfig {
        private String provider;
        private String baseUrl;
        private String apiKey;
        private String modelName;
        private double inputPrice;
        private double outputPrice;
    }
}
