package com.insurance.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Policy Validation Result Data Transfer Object as defined in PROJECT_SPEC.md section 10.3.
 * Returned by the SOAP-based Policy Validation Service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyValidationResultDTO {
    private String policyNumber;
    private boolean valid;
    private boolean covered;
    private String message;
}
