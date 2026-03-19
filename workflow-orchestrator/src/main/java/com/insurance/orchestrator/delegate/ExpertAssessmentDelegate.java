package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Flowable delegate for Expert Assessment step.
 * Simulates expert decision based on claim description.
 */
@Slf4j
@Component("expertAssessmentDelegate")
@RequiredArgsConstructor
public class ExpertAssessmentDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String description = (String) execution.getVariable("description");
        
        log.info("[Flowable] Expert assessment for claimId={}", claimId);
        
        boolean expertApproved = evaluateExpertDecision(description);
        
        execution.setVariable("expertApproved", expertApproved);
        
        ClaimStatus claimStatus = expertApproved ? ClaimStatus.APPROVED : ClaimStatus.REJECTED;
        updateClaimStatus(claimId, claimStatus);
        
        log.info("[Flowable] Expert assessment result: expertApproved={}", expertApproved);
    }
    
    private boolean evaluateExpertDecision(String description) {
        if (description == null) {
            return true;
        }
        
        String lowerDesc = description.toLowerCase();
        return !lowerDesc.contains("expert rejection");
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
