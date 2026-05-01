package com.videoagent.agent.orchestrator;

import com.videoagent.model.PipelineTask;
import com.videoagent.repository.PipelineTaskRepository;
import com.videoagent.websocket.PipelineWebSocket;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PipelineEngine {

    private final PipelineTaskRepository taskRepository;
    private final PipelineWebSocket webSocket;

    public PipelineEngine(PipelineTaskRepository taskRepository, PipelineWebSocket webSocket) {
        this.taskRepository = taskRepository;
        this.webSocket = webSocket;
    }

    @Async
    public void executePipeline(Long projectId, List<PipelineStep> steps) {
        for (PipelineStep step : steps) {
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
                webSocket.sendProgress(projectId, step.getName(), "SUCCESS", null);
            } catch (Exception e) {
                task.setStatus(PipelineTask.TaskStatus.FAILED);
                task.setErrorMsg(e.getMessage());
                task.setCompletedAt(LocalDateTime.now());
                taskRepository.save(task);
                webSocket.sendProgress(projectId, step.getName(), "FAILED", e.getMessage());
                return;
            }
        }

        webSocket.sendComplete(projectId);
    }
}
