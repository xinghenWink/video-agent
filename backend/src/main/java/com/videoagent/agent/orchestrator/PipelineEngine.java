package com.videoagent.agent.orchestrator;

import com.videoagent.model.PipelineTask;
import com.videoagent.repository.PipelineTaskRepository;
import com.videoagent.websocket.PipelineWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PipelineEngine {

    private static final Logger log = LoggerFactory.getLogger(PipelineEngine.class);

    private final PipelineTaskRepository taskRepository;
    private final PipelineWebSocket webSocket;

    public PipelineEngine(PipelineTaskRepository taskRepository, PipelineWebSocket webSocket) {
        this.taskRepository = taskRepository;
        this.webSocket = webSocket;
    }

    @Async
    public void executePipeline(Long projectId, List<PipelineStep> steps) {
        log.info("Pipeline started for project {}", projectId);
        for (PipelineStep step : steps) {
            log.info("Executing step {} for project {}", step.getName(), projectId);

            PipelineTask task = taskRepository.findByProjectIdAndStep(
                            projectId, PipelineTask.PipelineStep.valueOf(step.getName()))
                    .orElseGet(() -> taskRepository.save(PipelineTask.builder()
                            .projectId(projectId)
                            .step(PipelineTask.PipelineStep.valueOf(step.getName()))
                            .status(PipelineTask.TaskStatus.PENDING)
                            .build()));

            task.setStatus(PipelineTask.TaskStatus.RUNNING);
            taskRepository.save(task);
            webSocket.sendProgress(projectId, step.getName(), "RUNNING", null);

            try {
                step.execute(projectId);
                task.setStatus(PipelineTask.TaskStatus.SUCCESS);
                task.setCompletedAt(LocalDateTime.now());
                taskRepository.save(task);
                log.info("Step {} completed for project {}", step.getName(), projectId);
                webSocket.sendProgress(projectId, step.getName(), "SUCCESS", null);
            } catch (Exception e) {
                log.error("Step {} failed for project {}: {}", step.getName(), projectId, e.getMessage(), e);
                task.setStatus(PipelineTask.TaskStatus.FAILED);
                task.setErrorMsg(e.getMessage());
                task.setCompletedAt(LocalDateTime.now());
                taskRepository.save(task);
                webSocket.sendProgress(projectId, step.getName(), "FAILED", e.getMessage());
                return;
            }
        }

        log.info("Pipeline completed for project {}", projectId);
        webSocket.sendComplete(projectId);
    }
}
