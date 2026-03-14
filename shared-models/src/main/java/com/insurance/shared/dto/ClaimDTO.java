package com.insurance.shared.dto;

import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Claim Data Transfer Object as defined in PROJECT_SPEC.md section 10.1.
 * Represents a complete claim with all workflow state.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimDTO {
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
}
