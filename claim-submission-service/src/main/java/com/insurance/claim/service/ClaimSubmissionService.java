package com.insurance.claim.service;

import com.insurance.claim.client.WorkflowOrchestratorClient;
import com.insurance.claim.dto.ClaimRequest;
import com.insurance.claim.dto.ClaimResponse;
import com.insurance.claim.model.Claim;
import com.insurance.claim.repository.ClaimRepository;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Claim Submission Service Implementation.
 * Handles business logic for receiving and storing new claims.
 * PROJECT_SPEC.md section 4.1: Claim Submission Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimSubmissionService implements IClaimService {

    private final ClaimRepository claimRepository;
    private final WorkflowOrchestratorClient orchestratorClient;

    /**
     * Submit a new claim.
     * Generates unique claimId, validates input, sets initial status to SUBMITTED.
     * 
     * @param claimRequest Request containing claim submission details
     * @return ClaimResponse with claimId, status, and timestamp
     */
    @Override
    public ClaimResponse submitClaim(ClaimRequest claimRequest) {
        log.info("Processing claim submission for customer: {}", claimRequest.getCustomerName());

        // Generate unique claim ID (UUID-based for simplicity)
        String claimId = "CLAIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Create new claim with initial status
        LocalDateTime now = LocalDateTime.now();
        Claim claim = Claim.builder()
                .claimId(claimId)
                .customerName(claimRequest.getCustomerName())
                .customerIdentifier(claimRequest.getCustomerIdentifier())
                .policyNumber(claimRequest.getPolicyNumber())
                .claimType(claimRequest.getClaimType())
                .claimedAmount(claimRequest.getClaimedAmount())
                .description(claimRequest.getDescription())
                .currentStatus(ClaimStatus.SUBMITTED)
                .fraudRisk(null)
                .approvedAmount(null)
                .createdAt(now)
                .updatedAt(now)
                .build();

        // Save claim to repository
        Claim savedClaim = claimRepository.save(claim);

        // Trigger central workflow orchestration for end-to-end processing.
        ClaimStatus workflowStatus = orchestratorClient.submitToWorkflow(savedClaim);
        log.info("Claim submitted successfully with ID: {}", claimId);

        // Return response
        return ClaimResponse.builder()
                .claimId(savedClaim.getClaimId())
            .currentStatus(workflowStatus)
            .message("Claim submitted and processing started. Your claim ID is: " + claimId)
                .createdAt(savedClaim.getCreatedAt())
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Retrieve a claim by ID.
     * 
     * @param claimId Claim identifier
     * @return ClaimResponse if found
     */
    @Override
    public Optional<ClaimResponse> getClaimById(String claimId) {
        log.info("Retrieving claim: {}", claimId);

        return claimRepository.findById(claimId)
                .map(claim -> ClaimResponse.builder()
                        .claimId(claim.getClaimId())
                        .currentStatus(claim.getCurrentStatus())
                        .message("Claim retrieved successfully")
                        .createdAt(claim.getCreatedAt())
                        .timestamp(LocalDateTime.now())
                        .build());
    }

    /**
     * Update an existing claim.
     * 
     * @param claim Claim to update
     * @return Updated claim
     */
    @Override
    public Claim updateClaim(Claim claim) {
        log.info("Updating claim: {}", claim.getClaimId());
        claim.setUpdatedAt(LocalDateTime.now());
        return claimRepository.update(claim);
    }
}
