package com.insurance.tracking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI configuration for GraphQL.
 *
 * GraphQL is not REST, so we manually add a documented POST /graphql operation
 * with a JSON query example so it appears in Swagger UI for demo purposes.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI claimTrackingOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Claim Tracking Service (GraphQL)")
                .description("GraphQL claim tracking service. Endpoint: POST /graphql.\n\n" +
                             "Swagger UI here is used to DOCUMENT and TEST the GraphQL HTTP endpoint using JSON payloads.")
                .version("1.0.0"));
    }

    @Bean
    public OpenApiCustomizer graphqlEndpointCustomizer() {
        return openApi -> {
            String gqlExample = """
                {
                  \"query\": \"query($id:String!){ claim(claimId:$id){ claimId currentStatus approvedAmount } claimHistory(claimId:$id){ eventId status message timestamp } }\",
                  \"variables\": { \"id\": \"CLAIM-REPLACE-ME\" }
                }
                """;

            Operation postOp = new Operation()
                .summary("Execute GraphQL query")
                .description("Send a GraphQL query as JSON to retrieve claim status and history.\n\n" +
                             "This service queries the workflow-orchestrator internally to build the response.")
                .requestBody(new RequestBody()
                    .required(true)
                    .content(new Content().addMediaType("application/json",
                        new MediaType().example(gqlExample))))
                .responses(new ApiResponses().addApiResponse("200",
                    new ApiResponse().description("GraphQL response")));

            openApi.path("/graphql", new PathItem().post(postOp));
        };
    }
}
