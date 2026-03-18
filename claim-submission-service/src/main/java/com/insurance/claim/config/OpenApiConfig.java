package com.insurance.claim.config;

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
    public OpenAPI claimSubmissionOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Insurance Claim Submission API")
                        .description("REST API for submitting and retrieving insurance claims. " +
                                   "This service is the entry point for customers to submit new claims. " +
                                   "Once submitted, claims are processed through a BPMN workflow that includes " +
                                   "identity verification, policy validation (SOAP), fraud detection (gRPC), " +
                                   "and final decision making.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Insurance Claim Processing System")
                                .url("https://github.com/your-repo")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8081")
                                .description("Local development server")
                ));
    }
}
