package com.insurance.claim.client;

import com.insurance.claim.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client for forwarding newly submitted claims to the workflow orchestrator.
 */
@Slf4j
@Component
public class WorkflowOrchestratorClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String claimIntakeUrl;

    public WorkflowOrchestratorClient(
            @Value("${orchestrator.base-url:http://localhost:8080}") String orchestratorBaseUrl) {
        this.claimIntakeUrl = orchestratorBaseUrl + "/internal/workflow/claims";
    }

    public ClaimStatus submitToWorkflow(Claim claim) {
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(claimIntakeUrl, claim, Map.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return ClaimStatus.SUBMITTED;
            }

            Object finalStatus = response.getBody().get("finalStatus");
            if (finalStatus == null) {
                return ClaimStatus.SUBMITTED;
            }

            return ClaimStatus.valueOf(String.valueOf(finalStatus));
        } catch (IllegalArgumentException ex) {
            log.warn("Workflow returned an unknown status for claim {}: {}", claim.getClaimId(), ex.getMessage());
            return ClaimStatus.SUBMITTED;
        } catch (RestClientException ex) {
            log.warn("Failed to forward claim {} to orchestrator: {}", claim.getClaimId(), ex.getMessage());
            return ClaimStatus.SUBMITTED;
        }
    }
}