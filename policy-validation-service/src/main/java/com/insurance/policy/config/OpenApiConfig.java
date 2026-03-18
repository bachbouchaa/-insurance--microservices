package com.insurance.policy.config;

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
 * OpenAPI configuration for the SOAP service.
 *
 * Spring-WS endpoints are not Spring MVC controllers, so we manually add a documented /ws operation
 * so you can demo the SOAP request inside Swagger UI (Try it out with text/xml).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI policyValidationOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Policy Validation Service (SOAP)")
                .description("SOAP policy validation service. WSDL is available at /ws?wsdl.\n\n" +
                             "Swagger UI here is used to DOCUMENT and TEST the SOAP HTTP endpoint (/ws) using XML payloads.")
                .version("1.0.0"));
    }

    @Bean
    public OpenApiCustomizer soapWsEndpointCustomizer() {
        return openApi -> {
            String soapExample = """
                <soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:pol=\"http://insurance.com/policy/validation\">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <pol:ValidatePolicyRequest>
                      <pol:policyNumber>POL-OK-301</pol:policyNumber>
                      <pol:claimType>Medical</pol:claimType>
                    </pol:ValidatePolicyRequest>
                  </soapenv:Body>
                </soapenv:Envelope>
                """;

            Operation postOp = new Operation()
                .summary("Validate policy (SOAP)")
                .description("Send a SOAP XML envelope to validate a policy for a given claimType.\n\n" +
                             "Note: This is a SOAP endpoint served by Spring-WS (not a REST controller).")
                .requestBody(new RequestBody()
                    .required(true)
                    .content(new Content().addMediaType("text/xml",
                        new MediaType().example(soapExample))))
                .responses(new ApiResponses().addApiResponse("200",
                    new ApiResponse().description("SOAP response (ValidatePolicyResponse envelope)")));

            openApi.path("/ws", new PathItem().post(postOp));
        };
    }
}
