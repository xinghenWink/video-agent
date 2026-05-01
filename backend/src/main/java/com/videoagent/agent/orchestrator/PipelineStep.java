package com.videoagent.agent.orchestrator;

public interface PipelineStep {

    String getName();

    void execute(Long projectId) throws Exception;
}
