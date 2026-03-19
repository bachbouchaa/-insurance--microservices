package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.orchestrator.service.ExternalIntegrationClient;
import com.insurance.shared.dto.PolicyValidationResultDTO;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Flowable delegate for Policy Validation step (SOAP call).
 */
@Slf4j
@Component("policyValidationDelegate")
@RequiredArgsConstructor
public class PolicyValidationDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;
    private final ExternalIntegrationClient externalIntegrationClient;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String policyNumber = (String) execution.getVariable("policyNumber");
        String claimType = (String) execution.getVariable("claimType");
        
        log.info("[Flowable] Policy validation for claimId={}, policyNumber={}, claimType={}", 
                claimId, policyNumber, claimType);
        
        PolicyValidationResultDTO result = externalIntegrationClient.validatePolicy(policyNumber, claimType);
        
        boolean policyValid = result != null && result.isValid() && result.isCovered();
        
        execution.setVariable("policyValid", policyValid);
        
        if (!policyValid) {
            updateClaimStatus(claimId, ClaimStatus.POLICY_REJECTED);
        } else {
            updateClaimStatus(claimId, ClaimStatus.POLICY_VALIDATED);
        }
        
        log.info("[Flowable] Policy validation result: {}", policyValid);
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
