package com.videoagent.agent.character;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.videoagent.model.Character;
import com.videoagent.repository.CharacterRepository;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class CharacterAgent {

    private static final Logger log = LoggerFactory.getLogger(CharacterAgent.class);

    private final LlmRouter llmRouter;
    private final CharacterRepository characterRepository;
    private final ScriptRepository scriptRepository;
    private final ObjectMapper objectMapper;

    public CharacterAgent(LlmRouter llmRouter, CharacterRepository characterRepository,
                          ScriptRepository scriptRepository, ObjectMapper objectMapper) {
        this.llmRouter = llmRouter;
        this.characterRepository = characterRepository;
        this.scriptRepository = scriptRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<Character> extract(Long projectId) throws IOException {
        log.info("CharacterAgent: extracting characters for project {}", projectId);

        var script = scriptRepository.findTopByProjectIdOrderByVersionDesc(projectId)
                .orElseThrow(() -> new IllegalStateException("No script found for project: " + projectId));

        log.info("CharacterAgent: found script id={}, content length={}", script.getId(), script.getContent().length());

        String promptTemplate = loadPrompt("prompts/character-extraction.txt");
        String prompt = promptTemplate.replace("{scriptContent}", script.getContent());

        ChatClient client = llmRouter.route("character");
        String response = client.prompt()
                .user(prompt)
                .call()
                .content();

        log.info("CharacterAgent: LLM response received, length={}", response.length());

        String jsonContent = JsonUtils.extractJson(response);
        JsonNode root = objectMapper.readTree(jsonContent);

        List<Character> characters = new ArrayList<>();
        if (root.has("characters") && root.get("characters").isArray()) {
            for (JsonNode charNode : root.get("characters")) {
                Character character = Character.builder()
                        .projectId(projectId)
                        .name(charNode.has("name") ? charNode.get("name").asText() : "")
                        .appearance(charNode.has("appearance") ? charNode.get("appearance").asText() : "")
                        .personality(charNode.has("personality") ? charNode.get("personality").asText() : "")
                        .background(charNode.has("background") ? charNode.get("background").asText() : "")
                        .build();
                characters.add(characterRepository.save(character));
            }
        }

        log.info("CharacterAgent: {} characters saved", characters.size());
        return characters;
    }

    private String loadPrompt(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        return resource.getContentAsString(StandardCharsets.UTF_8);
    }

}
