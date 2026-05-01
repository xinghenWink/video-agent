package com.videoagent.agent.script;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.videoagent.model.Scene;
import com.videoagent.model.Script;
import com.videoagent.repository.SceneRepository;
import com.videoagent.repository.ScriptRepository;
import com.videoagent.service.LlmRouter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.videoagent.util.JsonUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class ScriptAgent {

    private static final Logger log = LoggerFactory.getLogger(ScriptAgent.class);

    private final LlmRouter llmRouter;
    private final ScriptRepository scriptRepository;
    private final SceneRepository sceneRepository;
    private final ObjectMapper objectMapper;

    public ScriptAgent(LlmRouter llmRouter, ScriptRepository scriptRepository,
                       SceneRepository sceneRepository, ObjectMapper objectMapper) {
        this.llmRouter = llmRouter;
        this.scriptRepository = scriptRepository;
        this.sceneRepository = sceneRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Script generate(Long projectId, String intent) throws IOException {
        log.info("ScriptAgent: generating script for project {}", projectId);

        String promptTemplate = loadPrompt("prompts/script-generation.txt");
        String prompt = promptTemplate.replace("{intent}", intent);

        ChatClient client = llmRouter.route("script");
        String response = client.prompt()
                .user(prompt)
                .call()
                .content();

        log.info("ScriptAgent: LLM response received, length={}", response.length());

        String jsonContent = JsonUtils.extractJson(response);
        JsonNode root = objectMapper.readTree(jsonContent);

        Script script = Script.builder()
                .projectId(projectId)
                .content(jsonContent)
                .synopsis(root.has("synopsis") ? root.get("synopsis").asText() : "")
                .version(1)
                .build();
        script = scriptRepository.save(script);
        log.info("ScriptAgent: script saved, id={}", script.getId());

        if (root.has("scenes") && root.get("scenes").isArray()) {
            for (JsonNode sceneNode : root.get("scenes")) {
                Scene scene = Scene.builder()
                        .scriptId(script.getId())
                        .sceneIndex(sceneNode.get("sceneIndex").asInt())
                        .description(sceneNode.has("description") ? sceneNode.get("description").asText() : "")
                        .location(sceneNode.has("location") ? sceneNode.get("location").asText() : "")
                        .timeOfDay(sceneNode.has("timeOfDay") ? sceneNode.get("timeOfDay").asText() : "")
                        .build();
                sceneRepository.save(scene);
            }
            log.info("ScriptAgent: {} scenes saved", root.get("scenes").size());
        }

        return script;
    }

    private String loadPrompt(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        return resource.getContentAsString(StandardCharsets.UTF_8);
    }

}
