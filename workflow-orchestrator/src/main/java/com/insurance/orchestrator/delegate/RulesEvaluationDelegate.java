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
 * Flowable delegate for Rules Evaluation step.
 * Auto-rejects claims with HIGH fraud risk and amount > 5000.
 */
@Slf4j
@Component("rulesEvaluationDelegate")
@RequiredArgsConstructor
public class RulesEvaluationDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String fraudRiskLevel = (String) execution.getVariable("fraudRiskLevel");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Rules evaluation for claimId={}, fraudRiskLevel={}, amount={}", 
                claimId, fraudRiskLevel, claimedAmount);
        
        boolean autoReject = "HIGH".equals(fraudRiskLevel) 
                && claimedAmount != null 
                && claimedAmount.compareTo(BigDecimal.valueOf(5000)) > 0;
        
        execution.setVariable("autoReject", autoReject);
        
        if (autoReject) {
            updateClaimStatus(claimId, ClaimStatus.AUTO_REJECTED);
            log.info("[Flowable] Claim auto-rejected: HIGH fraud risk with amount > 5000");
        } else {
            log.info("[Flowable] Claim passed rules evaluation, proceeding to manual review");
        }
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
