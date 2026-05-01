package com.videoagent.repository;

import com.videoagent.model.PipelineTask;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PipelineTaskRepository extends JpaRepository<PipelineTask, Long> {
    List<PipelineTask> findByProjectId(Long projectId);
    Optional<PipelineTask> findByProjectIdAndStep(Long projectId, PipelineTask.PipelineStep step);
}
