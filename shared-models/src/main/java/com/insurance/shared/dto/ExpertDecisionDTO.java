package com.insurance.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Expert Decision Data Transfer Object as defined in PROJECT_SPEC.md section 10.5.
 * Represents an expert's decision on a claim during the expert assessment phase.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpertDecisionDTO {
    private String claimId;
    private String decision; // "APPROVED" or "REJECTED"
    private String comment;
}
