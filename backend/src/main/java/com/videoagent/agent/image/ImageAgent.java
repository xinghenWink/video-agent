package com.videoagent.agent.image;

import com.videoagent.model.Scene;
import com.videoagent.model.Storyboard;
import com.videoagent.model.StoryboardImage;
import com.videoagent.repository.*;
import com.videoagent.service.ImageRouter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ImageAgent {

    private static final Logger log = LoggerFactory.getLogger(ImageAgent.class);

    private final ImageRouter imageRouter;
    private final StoryboardRepository storyboardRepository;
    private final StoryboardImageRepository storyboardImageRepository;
    private final SceneRepository sceneRepository;
    private final ScriptRepository scriptRepository;

    public ImageAgent(ImageRouter imageRouter, StoryboardRepository storyboardRepository,
                      StoryboardImageRepository storyboardImageRepository,
                      SceneRepository sceneRepository, ScriptRepository scriptRepository) {
        this.imageRouter = imageRouter;
        this.storyboardRepository = storyboardRepository;
        this.storyboardImageRepository = storyboardImageRepository;
        this.sceneRepository = sceneRepository;
        this.scriptRepository = scriptRepository;
    }

    @Transactional
    public List<StoryboardImage> generate(Long projectId) {
        log.info("ImageAgent: generating images for project {}", projectId);

        var script = scriptRepository.findTopByProjectIdOrderByVersionDesc(projectId)
                .orElseThrow(() -> new IllegalStateException("No script found"));

        List<Scene> scenes = sceneRepository.findByScriptIdOrderBySceneIndex(script.getId());
        List<StoryboardImage> allImages = new ArrayList<>();

        for (Scene scene : scenes) {
            List<Storyboard> storyboards = storyboardRepository.findBySceneIdOrderByShotIndex(scene.getId());

            for (Storyboard sb : storyboards) {
                if (sb.getPrompt() == null || sb.getPrompt().isBlank()) {
                    log.warn("Storyboard {} has no prompt, skipping", sb.getId());
                    continue;
                }

                log.info("ImageAgent: generating image for storyboard {}", sb.getId());

                try {
                    String imageUrl = imageRouter.generateImage(sb.getPrompt(), null);

                    StoryboardImage image = StoryboardImage.builder()
                            .storyboardId(sb.getId())
                            .imageUrl(imageUrl)
                            .prompt(sb.getPrompt())
                            .build();
                    image = storyboardImageRepository.save(image);
                    allImages.add(image);

                    log.info("ImageAgent: image saved for storyboard {}, url={}", sb.getId(), imageUrl);
                } catch (Exception e) {
                    log.error("ImageAgent: failed for storyboard {}: {}", sb.getId(), e.getMessage());
                }
            }
        }

        log.info("ImageAgent: {} images generated", allImages.size());
        return allImages;
    }
}
