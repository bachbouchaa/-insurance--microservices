package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.service.ExternalIntegrationClient;
import com.insurance.shared.dto.PolicyValidationResultDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Slf4j
@Component("policyValidationDelegate")
@RequiredArgsConstructor
public class PolicyValidationDelegate implements JavaDelegate {

    private final ExternalIntegrationClient externalIntegrationClient;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String policyNumber = (String) execution.getVariable("policyNumber");
        String claimType = (String) execution.getVariable("claimType");
        
        log.info("[Flowable] Policy validation for claimId={}, policyNumber={}, claimType={}", 
                 claimId, policyNumber, claimType);
        
        // Call SOAP policy validation service
        PolicyValidationResultDTO result = externalIntegrationClient.validatePolicy(policyNumber, claimType);
        
        boolean policyValid = result.isValid() && result.isCovered();
        
        // Set variables for XOR gateway decision
        execution.setVariable("policyValid", policyValid);
        execution.setVariable("policyMessage", result.getMessage());
        
        log.info("[Flowable] Policy validation result: {}", policyValid);
    }
}
