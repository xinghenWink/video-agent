package com.videoagent.dto;

import lombok.Data;
import java.util.Map;

@Data
public class PipelineStatusResponse {
    private Long projectId;
    private String overallStatus;
    private Map<String, StepStatus> steps;

    @Data
    public static class StepStatus {
        private String status;
        private String modelUsed;
        private String errorMsg;
    }
}
