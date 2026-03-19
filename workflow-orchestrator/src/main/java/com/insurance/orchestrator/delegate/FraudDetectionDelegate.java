package com.insurance.orchestrator.delegate;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.orchestrator.service.ExternalIntegrationClient;
import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Flowable delegate for Fraud Detection step (gRPC call).
 */
@Slf4j
@Component("fraudDetectionDelegate")
@RequiredArgsConstructor
public class FraudDetectionDelegate implements JavaDelegate {

    private final ClaimRepository claimRepository;
    private final ExternalIntegrationClient externalIntegrationClient;

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String claimType = (String) execution.getVariable("claimType");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        String description = (String) execution.getVariable("description");
        
        log.info("[Flowable] Fraud detection for claimId={}, claimType={}, amount={}", 
                claimId, claimType, claimedAmount);
        
        FraudRiskLevel riskLevel = externalIntegrationClient.assessFraudRisk(claimId, claimType, claimedAmount, description);
        
        String fraudRiskLevel = riskLevel != null ? riskLevel.name() : "LOW";
        String fraudReason = getFraudReason(fraudRiskLevel, description);
        
        execution.setVariable("fraudRiskLevel", fraudRiskLevel);
        execution.setVariable("fraudReason", fraudReason);
        
        updateClaimStatus(claimId, ClaimStatus.FRAUD_CHECKED);
        
        log.info("[Flowable] Fraud detection result: riskLevel={}, reason={}", fraudRiskLevel, fraudReason);
    }
    
    private String getFraudReason(String riskLevel, String description) {
        if ("HIGH".equals(riskLevel)) {
            return "High-risk patterns detected in claim data";
        } else if ("MEDIUM".equals(riskLevel)) {
            return "Moderate risk factors identified";
        }
        return "No significant fraud indicators";
    }
    
    private void updateClaimStatus(String claimId, ClaimStatus status) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(status);
            claimRepository.save(claim);
        });
    }
}
