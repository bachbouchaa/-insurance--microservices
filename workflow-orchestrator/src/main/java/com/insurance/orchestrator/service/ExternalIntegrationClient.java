package com.insurance.orchestrator.service;

import com.insurance.fraud.proto.FraudDetectionRequest;
import com.insurance.fraud.proto.FraudDetectionServiceGrpc;
import com.insurance.shared.dto.PolicyValidationResultDTO;
import com.insurance.shared.enums.FraudRiskLevel;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Integrates workflow orchestrator with external partner services.
 */
@Slf4j
@Service
public class ExternalIntegrationClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${integrations.policy-validation.soap-url:http://localhost:8084/ws}")
    private String policySoapUrl;

    @Value("${integrations.fraud.grpc.host:localhost}")
    private String fraudGrpcHost;

    @Value("${integrations.fraud.grpc.port:9091}")
    private int fraudGrpcPort;

    public PolicyValidationResultDTO validatePolicy(String policyNumber, String claimType) {
        String soapRequest = """
                <soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:pol=\"http://insurance.com/policy/validation\">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <pol:ValidatePolicyRequest>
                      <pol:policyNumber>%s</pol:policyNumber>
                      <pol:claimType>%s</pol:claimType>
                    </pol:ValidatePolicyRequest>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(nullSafe(policyNumber), nullSafe(claimType));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_XML);
        headers.setAccept(List.of(MediaType.TEXT_XML, MediaType.APPLICATION_XML));

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    policySoapUrl,
                    new HttpEntity<>(soapRequest, headers),
                    String.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return null;
            }

            String xml = response.getBody();
            boolean valid = Boolean.parseBoolean(extractTagValue(xml, "valid"));
            boolean covered = Boolean.parseBoolean(extractTagValue(xml, "covered"));

            return PolicyValidationResultDTO.builder()
                    .policyNumber(extractTagValue(xml, "policyNumber"))
                    .valid(valid)
                    .covered(covered)
                    .message(extractTagValue(xml, "message"))
                    .build();
        } catch (RestClientException ex) {
            log.warn("SOAP policy validation service unavailable: {}", ex.getMessage());
            return null;
        }
    }

    public FraudRiskLevel assessFraudRisk(String claimId, String claimType, BigDecimal claimedAmount, String description) {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(fraudGrpcHost, fraudGrpcPort)
                .usePlaintext()
                .build();

        try {
            FraudDetectionRequest request = FraudDetectionRequest.newBuilder()
                    .setClaimId(nullSafe(claimId))
                    .setClaimType(nullSafe(claimType))
                    .setClaimedAmount(claimedAmount == null ? 0.0 : claimedAmount.doubleValue())
                    .setDescription(nullSafe(description))
                    .build();

            var response = FraudDetectionServiceGrpc.newBlockingStub(channel).detectFraud(request);
            return FraudRiskLevel.valueOf(response.getRiskLevel());
        } catch (Exception ex) {
            log.warn("gRPC fraud detection service unavailable: {}", ex.getMessage());
            return null;
        } finally {
            channel.shutdownNow();
        }
    }

    private String extractTagValue(String xml, String tag) {
        Pattern pattern = Pattern.compile("<(?:\\w+:)?" + tag + ">([^<]*)</(?:\\w+:)?" + tag + ">", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(xml);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}