package com.videoagent.dto;

import com.videoagent.model.Project;
import com.videoagent.model.Script;
import com.videoagent.model.Character;
import com.videoagent.model.Scene;
import com.videoagent.model.Storyboard;
import com.videoagent.model.PipelineTask;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class ProjectResponse {
    private Long id;
    private String title;
    private String intent;
    private String status;
    private LocalDateTime createdAt;
    private ScriptData script;
    private List<CharacterData> characters;
    private List<SceneData> scenes;
    private Map<String, String> pipelineStatus;

    @Data
    public static class ScriptData {
        private Long id;
        private String content;
        private String synopsis;
        private Integer version;
    }

    @Data
    public static class CharacterData {
        private Long id;
        private String name;
        private String appearance;
        private String personality;
        private String background;
    }

    @Data
    public static class SceneData {
        private Long id;
        private Integer sceneIndex;
        private String description;
        private String location;
        private String timeOfDay;
        private List<StoryboardData> storyboards;
    }

    @Data
    public static class StoryboardData {
        private Long id;
        private Integer shotIndex;
        private String cameraAngle;
        private String description;
        private String dialogue;
        private String prompt;
        private String imageUrl;
    }
}
