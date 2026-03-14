package com.insurance.shared.dto;

import com.insurance.shared.enums.ClaimStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Claim History Event Data Transfer Object as defined in PROJECT_SPEC.md section 10.2.
 * Represents an immutable event in the claim history.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimHistoryEventDTO {
    private String eventId;
    private String claimId;
    private ClaimStatus status;
    private String message;
    private LocalDateTime timestamp;
}
