package com.videoagent.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "pipeline_tasks")
public class PipelineTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long projectId;

    @Enumerated(EnumType.STRING)
    private PipelineStep step;

    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    private String modelUsed;

    @Column(columnDefinition = "TEXT")
    private String errorMsg;

    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = TaskStatus.PENDING;
        }
    }

    public enum PipelineStep {
        SCRIPT, CHARACTER, STORYBOARD, IMAGE
    }

    public enum TaskStatus {
        PENDING, RUNNING, SUCCESS, FAILED
    }
}
