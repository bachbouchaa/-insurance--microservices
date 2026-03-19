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
 * Flowable delegate for Compensation Calculation step.
 * Calculates approved compensation amount (100% of claimed amount in this simple implementation).
 */
@Slf4j
@Component("compensationCalculationDelegate")
@RequiredArgsConstructor
public class CompensationCalculationDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Compensation calculation for claimId={}, claimedAmount={}", 
                claimId, claimedAmount);
        
        BigDecimal approvedAmount = claimedAmount != null 
                ? claimedAmount.multiply(BigDecimal.ONE) 
                : BigDecimal.ZERO;
        
        execution.setVariable("approvedAmount", approvedAmount);
        
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setApprovedAmount(approvedAmount);
            claim.setCurrentStatus(ClaimStatus.APPROVED);
            claimRepository.save(claim);
        });
        
        log.info("[Flowable] Compensation calculated: approvedAmount={}", approvedAmount);
    }
}
