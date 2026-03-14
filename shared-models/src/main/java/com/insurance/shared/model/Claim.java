package com.insurance.shared.model;

import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Claim Domain Model
 * Represents an insurance claim throughout its lifecycle.
 * PROJECT_SPEC.md section 10.1.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Claim {
    private String claimId;
    private String customerName;
    private String customerIdentifier;
    private String policyNumber;
    private String claimType;
    private BigDecimal claimedAmount;
    private String description;
    private ClaimStatus currentStatus;
    private FraudRiskLevel fraudRisk;
    private BigDecimal approvedAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Override
    public String toString() {
        return String.format(
            "Claim{id=%s, customer=%s, status=%s, claimed=%.2f, approved=%s}",
            claimId, customerName, currentStatus, claimedAmount,
            approvedAmount != null ? String.format("%.2f", approvedAmount) : "N/A"
        );
    }
}
