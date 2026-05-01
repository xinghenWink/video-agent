package com.videoagent.agent.orchestrator;

import com.videoagent.agent.character.CharacterAgent;
import com.videoagent.agent.script.ScriptAgent;
import com.videoagent.agent.storyboard.StoryboardAgent;
import com.videoagent.repository.ProjectRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DramaPipeline {

    private final ScriptAgent scriptAgent;
    private final CharacterAgent characterAgent;
    private final StoryboardAgent storyboardAgent;
    private final PipelineEngine pipelineEngine;
    private final ProjectRepository projectRepository;

    public DramaPipeline(ScriptAgent scriptAgent, CharacterAgent characterAgent,
                         StoryboardAgent storyboardAgent, PipelineEngine pipelineEngine,
                         ProjectRepository projectRepository) {
        this.scriptAgent = scriptAgent;
        this.characterAgent = characterAgent;
        this.storyboardAgent = storyboardAgent;
        this.pipelineEngine = pipelineEngine;
        this.projectRepository = projectRepository;
    }

    public void run(Long projectId) {
        String intent = projectRepository.findById(projectId)
                .map(p -> p.getIntent())
                .orElseThrow(() -> new IllegalStateException("Project not found: " + projectId));

        List<PipelineStep> steps = List.of(
                new PipelineStep() {
                    @Override
                    public String getName() { return "SCRIPT"; }

                    @Override
                    public void execute(Long pid) throws Exception {
                        scriptAgent.generate(pid, intent);
                    }
                },
                new PipelineStep() {
                    @Override
                    public String getName() { return "CHARACTER"; }

                    @Override
                    public void execute(Long pid) throws Exception {
                        characterAgent.extract(pid);
                    }
                },
                new PipelineStep() {
                    @Override
                    public String getName() { return "STORYBOARD"; }

                    @Override
                    public void execute(Long pid) throws Exception {
                        storyboardAgent.generate(pid);
                    }
                }
        );

        pipelineEngine.executePipeline(projectId, steps);
    }
}
