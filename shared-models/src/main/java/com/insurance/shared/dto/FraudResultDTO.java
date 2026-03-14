package com.insurance.shared.dto;

import com.insurance.shared.enums.FraudRiskLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Fraud Result Data Transfer Object as defined in PROJECT_SPEC.md section 10.4.
 * Returned by the gRPC-based Fraud Detection Service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudResultDTO {
    private String claimId;
    private FraudRiskLevel riskLevel;
    private String reason;
}
