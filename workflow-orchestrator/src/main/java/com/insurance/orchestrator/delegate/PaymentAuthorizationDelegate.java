package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Flowable delegate for Payment Authorization step.
 * Simulates payment authorization (fails if amount > 4000).
 */
@Slf4j
@Component("paymentAuthorizationDelegate")
@RequiredArgsConstructor
public class PaymentAuthorizationDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Payment authorization for claimId={}, claimedAmount={}", 
                claimId, claimedAmount);
        
        boolean paymentAuthorized = claimedAmount != null 
                && claimedAmount.compareTo(BigDecimal.valueOf(4000)) <= 0;
        
        execution.setVariable("paymentAuthorized", paymentAuthorized);
        
        ClaimStatus claimStatus = paymentAuthorized 
                ? ClaimStatus.PAYMENT_AUTHORIZED 
                : ClaimStatus.REJECTED;
        
        updateClaimStatus(claimId, claimStatus);
        
        log.info("[Flowable] Payment authorization result: paymentAuthorized={}", paymentAuthorized);
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
