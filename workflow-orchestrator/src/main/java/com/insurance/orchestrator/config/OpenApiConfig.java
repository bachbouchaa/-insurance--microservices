package com.insurance.orchestrator.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI workflowOrchestratorOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Workflow Orchestrator API")
                        .description("Internal API for BPMN workflow orchestration and claim processing coordination. " +
                                   "This service is the brain of the insurance claim system. It executes an 11-step BPMN workflow " +
                                   "that includes:\n\n" +
                                   "**Workflow Steps:**\n" +
                                   "1. Identity Verification (internal logic)\n" +
                                   "2. Policy Validation (SOAP call to port 8084)\n" +
                                   "3. Fraud Detection (gRPC call to port 9091)\n" +
                                   "4. Eligibility & Business Rules (XOR gateway decisions)\n" +
                                   "5. Document Review (XOR gateway - valid/missing/invalid)\n" +
                                   "6. Expert Assessment (XOR gateway - approve/reject)\n" +
                                   "7. Compensation Calculation\n" +
                                   "8. Payment Authorization (XOR gateway)\n" +
                                   "9. Customer Notification (AND gateway - parallel)\n" +
                                   "10. Tracking Update (AND gateway - parallel)\n" +
                                   "11. Workflow Completion\n\n" +
                                   "**BPMN Gateways Used:**\n" +
                                   "- **XOR Gateways**: Exclusive decisions (identity pass/fail, policy valid/invalid, etc.)\n" +
                                   "- **AND Gateway**: Parallel execution (notification + tracking update at the end)\n\n" +
                                   "**External Service Integrations:**\n" +
                                   "- SOAP: Policy Validation Service (port 8084)\n" +
                                   "- gRPC: Fraud Detection Service (port 9091)\n\n" +
                                   "This service is called by claim-submission-service and coordinates all workflow execution.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Insurance Claim Processing System")
                                .url("https://github.com/your-repo")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local workflow orchestrator server")
                ));
    }
}
