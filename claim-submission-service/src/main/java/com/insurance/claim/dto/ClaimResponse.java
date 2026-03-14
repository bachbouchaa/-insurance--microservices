package com.insurance.claim.dto;

import com.insurance.shared.enums.ClaimStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Claim Submission Response DTO.
 * Returned after successful claim submission via REST API.
 * PROJECT_SPEC.md section 4.1: Claim Submission Service
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimResponse {

    private String claimId;

    private ClaimStatus currentStatus;

    private String message;

    private LocalDateTime createdAt;

    private LocalDateTime timestamp;
}
