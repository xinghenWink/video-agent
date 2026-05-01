package com.videoagent.controller;

import com.videoagent.agent.orchestrator.DramaPipeline;
import com.videoagent.model.Project;
import com.videoagent.repository.ProjectRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "*")
public class PipelineController {

    private final DramaPipeline dramaPipeline;
    private final ProjectRepository projectRepository;

    public PipelineController(DramaPipeline dramaPipeline, ProjectRepository projectRepository) {
        this.dramaPipeline = dramaPipeline;
        this.projectRepository = projectRepository;
    }

    @PostMapping("/{id}/run")
    public ResponseEntity<Map<String, String>> runPipeline(@PathVariable Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found: " + id));

        if (project.getStatus() == Project.ProjectStatus.RUNNING) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Pipeline is already running"));
        }

        project.setStatus(Project.ProjectStatus.RUNNING);
        projectRepository.save(project);

        dramaPipeline.run(id);

        return ResponseEntity.ok(Map.of("message", "Pipeline started", "projectId", id.toString()));
    }
}
