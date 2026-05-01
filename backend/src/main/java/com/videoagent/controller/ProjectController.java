package com.videoagent.controller;

import com.videoagent.dto.CreateProjectRequest;
import com.videoagent.dto.PipelineStatusResponse;
import com.videoagent.dto.ProjectResponse;
import com.videoagent.model.*;
import com.videoagent.model.Character;
import com.videoagent.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectRepository projectRepository;
    private final ScriptRepository scriptRepository;
    private final SceneRepository sceneRepository;
    private final CharacterRepository characterRepository;
    private final StoryboardRepository storyboardRepository;
    private final StoryboardImageRepository storyboardImageRepository;
    private final PipelineTaskRepository taskRepository;

    public ProjectController(ProjectRepository projectRepository, ScriptRepository scriptRepository,
                             SceneRepository sceneRepository, CharacterRepository characterRepository,
                             StoryboardRepository storyboardRepository, StoryboardImageRepository storyboardImageRepository,
                             PipelineTaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.scriptRepository = scriptRepository;
        this.sceneRepository = sceneRepository;
        this.characterRepository = characterRepository;
        this.storyboardRepository = storyboardRepository;
        this.storyboardImageRepository = storyboardImageRepository;
        this.taskRepository = taskRepository;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@RequestBody CreateProjectRequest request) {
        Project project = Project.builder()
                .title(request.getTitle())
                .intent(request.getIntent())
                .status(Project.ProjectStatus.CREATED)
                .build();
        project = projectRepository.save(project);
        return ResponseEntity.ok(toResponse(project));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> listProjects() {
        List<ProjectResponse> responses = projectRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProject(@PathVariable Long id) {
        return projectRepository.findById(id)
                .map(this::toFullResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<PipelineStatusResponse> getPipelineStatus(@PathVariable Long id) {
        List<PipelineTask> tasks = taskRepository.findByProjectId(id);

        PipelineStatusResponse response = new PipelineStatusResponse();
        response.setProjectId(id);

        Map<String, PipelineStatusResponse.StepStatus> steps = new LinkedHashMap<>();
        for (PipelineTask.PipelineStep step : PipelineTask.PipelineStep.values()) {
            tasks.stream()
                    .filter(t -> t.getStep() == step)
                    .findFirst()
                    .ifPresentOrElse(task -> {
                        PipelineStatusResponse.StepStatus stepStatus = new PipelineStatusResponse.StepStatus();
                        stepStatus.setStatus(task.getStatus().name());
                        stepStatus.setModelUsed(task.getModelUsed());
                        stepStatus.setErrorMsg(task.getErrorMsg());
                        steps.put(step.name(), stepStatus);
                    }, () -> {
                        PipelineStatusResponse.StepStatus stepStatus = new PipelineStatusResponse.StepStatus();
                        stepStatus.setStatus("PENDING");
                        steps.put(step.name(), stepStatus);
                    });
        }
        response.setSteps(steps);

        boolean anyRunning = tasks.stream().anyMatch(t -> t.getStatus() == PipelineTask.TaskStatus.RUNNING);
        boolean allSuccess = tasks.stream().allMatch(t -> t.getStatus() == PipelineTask.TaskStatus.SUCCESS);
        boolean anyFailed = tasks.stream().anyMatch(t -> t.getStatus() == PipelineTask.TaskStatus.FAILED);

        if (anyRunning) response.setOverallStatus("RUNNING");
        else if (anyFailed) response.setOverallStatus("FAILED");
        else if (allSuccess && !tasks.isEmpty()) response.setOverallStatus("COMPLETED");
        else response.setOverallStatus("CREATED");

        return ResponseEntity.ok(response);
    }

    private ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setId(project.getId());
        response.setTitle(project.getTitle());
        response.setIntent(project.getIntent());
        response.setStatus(project.getStatus().name());
        response.setCreatedAt(project.getCreatedAt());
        return response;
    }

    private ProjectResponse toFullResponse(Project project) {
        ProjectResponse response = toResponse(project);

        scriptRepository.findTopByProjectIdOrderByVersionDesc(project.getId())
                .ifPresent(script -> {
                    ProjectResponse.ScriptData scriptData = new ProjectResponse.ScriptData();
                    scriptData.setId(script.getId());
                    scriptData.setContent(script.getContent());
                    scriptData.setSynopsis(script.getSynopsis());
                    scriptData.setVersion(script.getVersion());
                    response.setScript(scriptData);
                });

        List<Character> characters = characterRepository.findByProjectId(project.getId());
        response.setCharacters(characters.stream().map(c -> {
            ProjectResponse.CharacterData cd = new ProjectResponse.CharacterData();
            cd.setId(c.getId());
            cd.setName(c.getName());
            cd.setAppearance(c.getAppearance());
            cd.setPersonality(c.getPersonality());
            cd.setBackground(c.getBackground());
            return cd;
        }).collect(Collectors.toList()));

        Optional<Script> script = scriptRepository.findTopByProjectIdOrderByVersionDesc(project.getId());
        if (script.isPresent()) {
            List<Scene> scenes = sceneRepository.findByScriptIdOrderBySceneIndex(script.get().getId());
            response.setScenes(scenes.stream().map(scene -> {
                ProjectResponse.SceneData sd = new ProjectResponse.SceneData();
                sd.setId(scene.getId());
                sd.setSceneIndex(scene.getSceneIndex());
                sd.setDescription(scene.getDescription());
                sd.setLocation(scene.getLocation());
                sd.setTimeOfDay(scene.getTimeOfDay());

                List<Storyboard> storyboards = storyboardRepository.findBySceneIdOrderByShotIndex(scene.getId());
                sd.setStoryboards(storyboards.stream().map(sb -> {
                    ProjectResponse.StoryboardData sbd = new ProjectResponse.StoryboardData();
                    sbd.setId(sb.getId());
                    sbd.setShotIndex(sb.getShotIndex());
                    sbd.setCameraAngle(sb.getCameraAngle());
                    sbd.setDescription(sb.getDescription());
                    sbd.setDialogue(sb.getDialogue());
                    sbd.setPrompt(sb.getPrompt());
                    storyboardImageRepository.findByStoryboardId(sb.getId())
                            .ifPresent(img -> sbd.setImageUrl(img.getImageUrl()));
                    return sbd;
                }).collect(Collectors.toList()));

                return sd;
            }).collect(Collectors.toList()));
        }

        Map<String, String> pipelineStatus = new LinkedHashMap<>();
        taskRepository.findByProjectId(project.getId())
                .forEach(t -> pipelineStatus.put(t.getStep().name(), t.getStatus().name()));
        response.setPipelineStatus(pipelineStatus);

        return response;
    }
}
