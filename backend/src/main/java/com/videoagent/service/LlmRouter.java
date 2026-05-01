package com.videoagent.service;

import com.videoagent.config.LlmProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LlmRouter {

    private final LlmProperties llmProperties;
    private final ChatClient defaultChatClient;
    private final Map<String, ChatClient> clientCache = new ConcurrentHashMap<>();

    public LlmRouter(LlmProperties llmProperties, ChatClient.Builder chatClientBuilder) {
        this.llmProperties = llmProperties;
        this.defaultChatClient = chatClientBuilder.build();
    }

    public ChatClient route(String scene) {
        String modelName = llmProperties.getRouting() != null
                ? llmProperties.getRouting().get(scene)
                : null;

        if (modelName == null) {
            return defaultChatClient;
        }

        return clientCache.computeIfAbsent(modelName, this::buildClient);
    }

    public ChatClient route(String scene, boolean highQuality) {
        if (highQuality && llmProperties.getHighQualityModel() != null) {
            return clientCache.computeIfAbsent(
                    llmProperties.getHighQualityModel(), this::buildClient);
        }
        return route(scene);
    }

    private ChatClient buildClient(String modelName) {
        LlmProperties.ModelConfig config = llmProperties.getModels().get(modelName);
        if (config == null) {
            return defaultChatClient;
        }

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(config.getApiKey())
                .build();

        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(config.getModelName())
                .temperature(0.8)
                .build();

        OpenAiChatModel model = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(options)
                .build();

        return ChatClient.builder(model).build();
    }
}
