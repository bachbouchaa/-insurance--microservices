package com.insurance.orchestrator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Workflow Orchestrator Application.
 * Central coordinator for the insurance claim processing workflow using BPMN engine.
 * PROJECT_SPEC.md section 5.
 */
@SpringBootApplication
public class WorkflowOrchestratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkflowOrchestratorApplication.class, args);
    }
}
