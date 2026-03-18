package com.insurance.fraud.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fraudDetectionOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Fraud Detection Service (gRPC)")
                .description("This service exposes a gRPC API on port 9091.\n\n" +
                             "Swagger UI is provided on port 8083 only for documentation and a small HTTP demo wrapper " +
                             "(POST /grpc-demo/detect-fraud) that uses the same fraud engine logic.")
                .version("1.0.0"));
    }
}
