package com.insurance.claim.model;

import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Claim Model.
 * Central domain entity representing a claim in the system.
 * PROJECT_SPEC.md section 10.1: Main Data Model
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
}
