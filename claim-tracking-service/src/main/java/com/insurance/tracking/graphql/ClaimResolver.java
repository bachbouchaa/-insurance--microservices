package com.insurance.tracking.graphql;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Claim GraphQL resolver.
 * Reads the latest claim state from workflow-orchestrator.
 */
@Slf4j
@Controller
public class ClaimResolver {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String workflowStatusBaseUrl;

    public ClaimResolver(@Value("${orchestrator.base-url:http://localhost:8080}") String orchestratorBaseUrl) {
        this.workflowStatusBaseUrl = orchestratorBaseUrl + "/internal/workflow/status/";
    }

    @QueryMapping
    public ClaimView getClaim(@Argument("claimId") String claimId) {
        return fetchClaim(claimId);
    }

    @QueryMapping
    public List<ClaimHistoryEventView> getClaimHistory(@Argument("claimId") String claimId) {
        return fetchHistory(claimId);
    }

    @QueryMapping
    public ClaimView claim(@Argument("claimId") String claimId) {
        return fetchClaim(claimId);
    }

    @QueryMapping
    public List<ClaimHistoryEventView> claimHistory(@Argument("claimId") String claimId) {
        return fetchHistory(claimId);
    }

    private ClaimView fetchClaim(String claimId) {
        try {
            Map<String, Object> response = restTemplate.getForObject(workflowStatusBaseUrl + claimId, Map.class);
            if (response == null || response.get("claimId") == null) {
                return null;
            }

            return ClaimView.builder()
                    .claimId(String.valueOf(response.get("claimId")))
                    .customerName(stringValue(response.get("customerName"), null))
                    .customerIdentifier(stringValue(response.get("customerIdentifier"), null))
                    .policyNumber(stringValue(response.get("policyNumber"), null))
                    .claimType(stringValue(response.get("claimType"), null))
                    .claimedAmount(decimalValue(response.get("claimedAmount")))
                    .description(stringValue(response.get("description"), null))
                    .currentStatus(stringValue(response.get("currentStatus"), "UNKNOWN"))
                    .fraudRisk(stringValue(response.get("fraudRisk"), null))
                    .approvedAmount(decimalValue(response.get("approvedAmount")))
                    .createdAt(stringValue(response.get("createdAt"), null))
                    .updatedAt(stringValue(response.get("updatedAt"), null))
                    .build();
        } catch (RestClientException ex) {
            log.warn("Unable to fetch claim {} from orchestrator: {}", claimId, ex.getMessage());
            return null;
        }
    }

    private List<ClaimHistoryEventView> fetchHistory(String claimId) {
        try {
            Map<String, Object> response = restTemplate.getForObject(workflowStatusBaseUrl + claimId, Map.class);
            if (response == null) {
                return Collections.emptyList();
            }

            Object rawHistory = response.get("history");
            if (!(rawHistory instanceof List<?> historyList)) {
                return Collections.emptyList();
            }

            List<ClaimHistoryEventView> result = new ArrayList<>();
            for (Object eventObj : historyList) {
                if (!(eventObj instanceof Map<?, ?> eventMap)) {
                    continue;
                }
                result.add(ClaimHistoryEventView.builder()
                        .eventId(claimId + "-" + result.size())
                        .claimId(claimId)
                        .status(stringValue(eventMap.get("status"), "UNKNOWN"))
                        .message(stringValue(eventMap.get("message"), ""))
                        .timestamp(stringValue(eventMap.get("timestamp"), null))
                        .build());
            }
            return result;
        } catch (RestClientException ex) {
            log.warn("Unable to fetch history for {} from orchestrator: {}", claimId, ex.getMessage());
            return Collections.emptyList();
        }
    }

    private String stringValue(Object value, String defaultValue) {
        return value == null ? defaultValue : String.valueOf(value);
    }

    private BigDecimal decimalValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @Data
    @Builder
    public static class ClaimView {
        private String claimId;
        private String customerName;
        private String customerIdentifier;
        private String policyNumber;
        private String claimType;
        private BigDecimal claimedAmount;
        private String description;
        private String currentStatus;
        private String fraudRisk;
        private BigDecimal approvedAmount;
        private String createdAt;
        private String updatedAt;
    }

    @Data
    @Builder
    public static class ClaimHistoryEventView {
        private String eventId;
        private String claimId;
        private String status;
        private String message;
        private String timestamp;
    }
}
