package com.insurance.orchestrator.config;

import org.flowable.spring.SpringProcessEngineConfiguration;
import org.flowable.spring.boot.EngineConfigurationConfigurer;
import org.springframework.context.annotation.Configuration;

/**
 * Flowable engine configuration.
 * Configures embedded Flowable BPMN engine for insurance claim workflow orchestration.
 */
@Configuration
public class FlowableConfig implements EngineConfigurationConfigurer<SpringProcessEngineConfiguration> {

    @Override
    public void configure(SpringProcessEngineConfiguration engineConfiguration) {
        // Use simple in-memory H2 database for demo (Flowable creates tables automatically)
        engineConfiguration.setDatabaseSchemaUpdate("true");
        
        // Enable async executor for service tasks
        engineConfiguration.setAsyncExecutorActivate(true);
        
        // Deployment: auto-deploy BPMN files from classpath:/processes/
        engineConfiguration.setDeploymentName("Insurance Claim Processing");
    }
}
