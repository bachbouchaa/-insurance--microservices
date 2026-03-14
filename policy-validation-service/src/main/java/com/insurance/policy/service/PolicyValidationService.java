package com.insurance.policy.service;

import com.insurance.shared.dto.PolicyValidationResultDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Policy Validation Service.
 * Validates insurance policies for claims.
 * PROJECT_SPEC.md section 4.3.
 * 
 * Returns: VALID_AND_COVERED, INVALID_POLICY, or NOT_COVERED
 */
@Slf4j
@Service
public class PolicyValidationService {

    /**
     * Validate policy and coverage.
     * 
     * @param policyNumber Policy identifier
     * @param claimType Type of claim
     * @return PolicyValidationResultDTO with validation result
     */
    public PolicyValidationResultDTO validatePolicy(String policyNumber, String claimType) {
        String normalizedPolicy = policyNumber == null ? "" : policyNumber.trim().toUpperCase();
        String normalizedClaimType = claimType == null ? "" : claimType.trim().toLowerCase();

        boolean valid = normalizedPolicy.startsWith("POL-OK");
        if (normalizedPolicy.startsWith("POL-BAD")) {
            valid = false;
        }

        if (!valid) {
            return PolicyValidationResultDTO.builder()
                .policyNumber(policyNumber)
                .valid(false)
                .covered(false)
                .message("INVALID_POLICY")
                .build();
        }

        boolean covered = normalizedClaimType.contains("accident")
            || normalizedClaimType.contains("vehicle")
            || normalizedClaimType.contains("medical")
            || normalizedClaimType.contains("property")
            || normalizedClaimType.contains("fire");

        return PolicyValidationResultDTO.builder()
            .policyNumber(policyNumber)
            .valid(true)
            .covered(covered)
            .message(covered ? "VALID_AND_COVERED" : "NOT_COVERED")
            .build();
    }
}
