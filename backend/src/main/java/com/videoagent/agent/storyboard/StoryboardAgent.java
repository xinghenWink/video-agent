package com.videoagent.agent.storyboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.videoagent.model.*;
import com.videoagent.model.Character;
import com.videoagent.repository.*;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class StoryboardAgent {

    private static final Logger log = LoggerFactory.getLogger(StoryboardAgent.class);

    private final LlmRouter llmRouter;
    private final SceneRepository sceneRepository;
    private final ScriptRepository scriptRepository;
    private final CharacterRepository characterRepository;
    private final StoryboardRepository storyboardRepository;
    private final ObjectMapper objectMapper;

    public StoryboardAgent(LlmRouter llmRouter, SceneRepository sceneRepository,
                           ScriptRepository scriptRepository, CharacterRepository characterRepository,
                           StoryboardRepository storyboardRepository, ObjectMapper objectMapper) {
        this.llmRouter = llmRouter;
        this.sceneRepository = sceneRepository;
        this.scriptRepository = scriptRepository;
        this.characterRepository = characterRepository;
        this.storyboardRepository = storyboardRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<Storyboard> generate(Long projectId) throws IOException {
        log.info("StoryboardAgent: generating storyboards for project {}", projectId);

        var script = scriptRepository.findTopByProjectIdOrderByVersionDesc(projectId)
                .orElseThrow(() -> new IllegalStateException("No script found for project: " + projectId));

        List<Scene> scenes = sceneRepository.findByScriptIdOrderBySceneIndex(script.getId());
        List<Character> characters = characterRepository.findByProjectId(projectId);

        log.info("StoryboardAgent: found {} scenes, {} characters", scenes.size(), characters.size());

        String characterInfo = characters.stream()
                .map(c -> c.getName() + "：" + c.getAppearance())
                .collect(Collectors.joining("\n"));

        String promptTemplate = loadPrompt("prompts/storyboard-breakdown.txt");

        List<Storyboard> allStoryboards = new ArrayList<>();
        ChatClient client = llmRouter.route("storyboard");

        JsonNode scriptJson = objectMapper.readTree(script.getContent());

        for (Scene scene : scenes) {
            log.info("StoryboardAgent: processing scene {}", scene.getSceneIndex());

            String dialogues = extractDialoguesForScene(scriptJson, scene.getSceneIndex());

            String prompt = promptTemplate
                    .replace("{sceneIndex}", String.valueOf(scene.getSceneIndex()))
                    .replace("{sceneDescription}", scene.getDescription())
                    .replace("{location}", scene.getLocation() != null ? scene.getLocation() : "未指定")
                    .replace("{timeOfDay}", scene.getTimeOfDay() != null ? scene.getTimeOfDay() : "未指定")
                    .replace("{dialogues}", dialogues)
                    .replace("{characterInfo}", characterInfo);

            String response = client.prompt()
                    .user(prompt)
                    .call()
                    .content();

            log.info("StoryboardAgent: scene {} LLM response received", scene.getSceneIndex());

            String jsonContent = JsonUtils.extractJson(response);
            JsonNode root = objectMapper.readTree(jsonContent);

            if (root.has("storyboards") && root.get("storyboards").isArray()) {
                for (JsonNode shotNode : root.get("storyboards")) {
                    Storyboard storyboard = Storyboard.builder()
                            .sceneId(scene.getId())
                            .shotIndex(shotNode.has("shotIndex") ? shotNode.get("shotIndex").asInt() : 0)
                            .cameraAngle(shotNode.has("cameraAngle") ? shotNode.get("cameraAngle").asText() : "")
                            .description(shotNode.has("description") ? shotNode.get("description").asText() : "")
                            .dialogue(shotNode.has("dialogue") ? shotNode.get("dialogue").asText() : "")
                            .prompt(shotNode.has("prompt") ? shotNode.get("prompt").asText() : "")
                            .build();
                    allStoryboards.add(storyboardRepository.save(storyboard));
                }
            }
        }

        log.info("StoryboardAgent: {} storyboards saved", allStoryboards.size());
        return allStoryboards;
    }

    private String extractDialoguesForScene(JsonNode scriptJson, int sceneIndex) {
        if (!scriptJson.has("scenes")) return "";
        for (JsonNode sceneNode : scriptJson.get("scenes")) {
            if (sceneNode.has("sceneIndex") && sceneNode.get("sceneIndex").asInt() == sceneIndex) {
                if (!sceneNode.has("dialogues")) return "";
                StringBuilder sb = new StringBuilder();
                for (JsonNode d : sceneNode.get("dialogues")) {
                    String character = d.has("character") ? d.get("character").asText() : "";
                    String line = d.has("line") ? d.get("line").asText() : "";
                    String emotion = d.has("emotion") ? d.get("emotion").asText() : "";
                    sb.append(character).append("（").append(emotion).append("）：").append(line).append("\n");
                }
                return sb.toString();
            }
        }
        return "";
    }

    private String loadPrompt(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        return resource.getContentAsString(StandardCharsets.UTF_8);
    }

}
