package com.insurance.fraud.service;

import com.insurance.shared.dto.FraudResultDTO;
import com.insurance.shared.enums.FraudRiskLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Fraud Detection Engine.
 * Computes fraud risk level for insurance claims.
 * PROJECT_SPEC.md section 4.4.
 * 
 * Returns: LOW, MEDIUM, or HIGH
 */
@Slf4j
@Service
public class FraudDetectionEngine {

    /**
     * Detect fraud risk for a claim.
     * 
     * @param claimId Claim identifier
     * @param claimType Type of claim
     * @param claimedAmount Amount claimed
     * @param description Claim description
     * @return FraudResultDTO with risk level and reason
     */
    public FraudResultDTO detectFraud(String claimId, String claimType, BigDecimal claimedAmount, String description) {
        BigDecimal amount = claimedAmount == null ? BigDecimal.ZERO : claimedAmount;
        String normalizedDescription = description == null ? "" : description.toLowerCase();

        FraudRiskLevel level;
        if (amount.compareTo(new BigDecimal("1000")) < 0) {
            level = FraudRiskLevel.LOW;
        } else if (amount.compareTo(new BigDecimal("5000")) <= 0) {
            level = FraudRiskLevel.MEDIUM;
        } else {
            level = FraudRiskLevel.HIGH;
        }

        // Escalate one level for suspicious keywords.
        if (normalizedDescription.contains("fraud")
                || normalizedDescription.contains("suspicious")
                || normalizedDescription.contains("fake")
                || normalizedDescription.contains("staged")) {
            if (level == FraudRiskLevel.LOW) {
                level = FraudRiskLevel.MEDIUM;
            } else if (level == FraudRiskLevel.MEDIUM) {
                level = FraudRiskLevel.HIGH;
            }
        }

        String reason = switch (level) {
            case LOW -> "LOW risk based on amount and description";
            case MEDIUM -> "MEDIUM risk based on amount/keywords";
            case HIGH -> "HIGH risk due to amount threshold or suspicious indicators";
        };

        return FraudResultDTO.builder()
                .claimId(claimId)
                .riskLevel(level)
                .reason(reason)
                .build();
    }
}
