package com.insurance.claim.controller;

import com.insurance.claim.dto.ClaimRequest;
import com.insurance.claim.dto.ClaimResponse;
import com.insurance.claim.service.IClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Claim Submission REST Controller.
 * Exposes REST endpoints for claim submission and retrieval.
 * PROJECT_SPEC.md section 4.1 & 6 (REST API requirement).
 */
@Slf4j
@RestController
@RequestMapping("/claims")
@RequiredArgsConstructor
public class ClaimSubmissionController {

    private final IClaimService claimService;

    /**
     * POST /claims
     * Submit a new insurance claim.
     * 
     * Request body: ClaimRequest (customerName, customerIdentifier, policyNumber, claimType, claimedAmount, description)
     * Response: ClaimResponse (claimId, currentStatus, message, createdAt, timestamp)
     * 
     * @param claimRequest Claim submission request
     * @return 201 CREATED with ClaimResponse
     */
    @PostMapping
    public ResponseEntity<ClaimResponse> submitClaim(@Valid @RequestBody ClaimRequest claimRequest) {
        log.info("Received claim submission request for customer: {}", claimRequest.getCustomerName());
        
        ClaimResponse response = claimService.submitClaim(claimRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /claims/{claimId}
     * Retrieve a claim by ID.
     * 
     * @param claimId Unique claim identifier
     * @return 200 OK with ClaimResponse if found
     *         404 NOT_FOUND if claim does not exist
     */
    @GetMapping("/{claimId}")
    public ResponseEntity<ClaimResponse> getClaim(@PathVariable("claimId") String claimId) {
        log.info("Retrieving claim: {}", claimId);
        
        return claimService.getClaimById(claimId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> {
                    log.warn("Claim not found: {}", claimId);
                    return ResponseEntity.notFound().build();
                });
    }

    /**
     * Health check endpoint.
     * 
     * @return 200 OK with status message
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Claim Submission Service is running");
    }
}
