package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/**
 * Flowable delegate for Document Review step.
 * Simulates document validation based on claim description.
 */
@Slf4j
@Component("documentReviewDelegate")
@RequiredArgsConstructor
public class DocumentReviewDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String description = (String) execution.getVariable("description");
        
        log.info("[Flowable] Document review for claimId={}", claimId);
        
        String documentStatus = evaluateDocuments(description);
        
        execution.setVariable("documentStatus", documentStatus);
        
        ClaimStatus claimStatus = switch (documentStatus) {
            case "MISSING" -> ClaimStatus.WAITING_FOR_DOCUMENTS;
            case "INVALID" -> ClaimStatus.DOCUMENTS_REJECTED;
            default -> ClaimStatus.UNDER_EXPERT_REVIEW;
        };
        
        updateClaimStatus(claimId, claimStatus);
        
        log.info("[Flowable] Document review result: documentStatus={}, claimStatus={}", 
                documentStatus, claimStatus);
    }
    
    private String evaluateDocuments(String description) {
        if (description == null) {
            return "VALID";
        }
        
        String lowerDesc = description.toLowerCase();
        if (lowerDesc.contains("missing-doc")) {
            return "MISSING";
        } else if (lowerDesc.contains("invalid-doc")) {
            return "INVALID";
        }
        return "VALID";
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
