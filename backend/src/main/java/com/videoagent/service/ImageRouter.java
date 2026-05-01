package com.videoagent.service;

import com.videoagent.config.ImageProperties;
import org.springframework.stereotype.Service;

@Service
public class ImageRouter {

    private final ImageProperties imageProperties;
    private final KlingClient klingClient;

    public ImageRouter(ImageProperties imageProperties, KlingClient klingClient) {
        this.imageProperties = imageProperties;
        this.klingClient = klingClient;
    }

    public String generateImage(String prompt, String negativePrompt) {
        return generateImage(prompt, negativePrompt, null);
    }

    public String generateImage(String prompt, String negativePrompt, String aspectRatio) {
        ImageProperties.ModelConfig config = getDefaultConfig();
        String ar = aspectRatio != null ? aspectRatio : config.getDefaultAspectRatio();

        switch (config.getProvider()) {
            case "kling":
                return klingClient.generateImage(
                        config.getAccessKey(), config.getSecretKey(),
                        prompt, negativePrompt, ar, config.getModelName());
            default:
                throw new UnsupportedOperationException("Unsupported image provider: " + config.getProvider());
        }
    }

    private ImageProperties.ModelConfig getDefaultConfig() {
        String modelName = imageProperties.getDefaultModel();
        if (modelName == null || !imageProperties.getModels().containsKey(modelName)) {
            modelName = imageProperties.getModels().keySet().iterator().next();
        }
        return imageProperties.getModels().get(modelName);
    }
}
