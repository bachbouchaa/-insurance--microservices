package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Flowable delegate for Identity Verification step.
 */
@Slf4j
@Component("identityVerificationDelegate")
@RequiredArgsConstructor
public class IdentityVerificationDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        
        log.info("[Flowable] Identity verification for claimId={}, customerIdentifier={}", claimId, customerIdentifier);
        
        boolean verified = customerIdentifier != null && !customerIdentifier.startsWith("ID-BAD");
        
        execution.setVariable("identityVerified", verified);
        
        if (!verified) {
            updateClaimStatus(claimId, ClaimStatus.IDENTITY_REJECTED);
        } else {
            updateClaimStatus(claimId, ClaimStatus.IDENTITY_VERIFIED);
        }
        
        log.info("[Flowable] Identity verification result: {}", verified);
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
