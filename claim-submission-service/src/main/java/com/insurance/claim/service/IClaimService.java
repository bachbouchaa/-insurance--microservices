package com.insurance.claim.service;

import com.insurance.claim.dto.ClaimRequest;
import com.insurance.claim.dto.ClaimResponse;
import com.insurance.claim.model.Claim;

import java.util.Optional;

/**
 * Claim Service Interface.
 * Defines business operations for claim management.
 */
public interface IClaimService {

    /**
     * Submit a new claim.
     * Generates unique claimId and sets initial status to SUBMITTED.
     * PROJECT_SPEC.md section 4.1
     * 
     * @param claimRequest Request containing claim details
     * @return ClaimResponse with generated claimId and status
     */
    ClaimResponse submitClaim(ClaimRequest claimRequest);

    /**
     * Retrieve a claim by ID.
     * 
     * @param claimId Claim identifier
     * @return ClaimResponse if found
     */
    Optional<ClaimResponse> getClaimById(String claimId);

    /**
     * Update an existing claim.
     * 
     * @param claim Claim to update
     * @return Updated claim
     */
    Claim updateClaim(Claim claim);
}
