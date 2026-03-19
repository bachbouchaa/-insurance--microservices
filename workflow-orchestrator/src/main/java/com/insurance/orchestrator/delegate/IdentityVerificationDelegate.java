package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Slf4j
@Component("identityVerificationDelegate")
@RequiredArgsConstructor
public class IdentityVerificationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        
        log.info("[Flowable] Identity verification for claimId={}, customerIdentifier={}", 
                 claimId, customerIdentifier);
        
        // Simulate identity verification (BAD identifiers fail)
        boolean identityVerified = !customerIdentifier.contains("BAD");
        
        // Set variable for XOR gateway decision
        execution.setVariable("identityVerified", identityVerified);
        
        log.info("[Flowable] Identity verification result: {}", identityVerified);
    }
}
