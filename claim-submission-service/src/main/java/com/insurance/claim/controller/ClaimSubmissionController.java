package com.insurance.claim.controller;

import com.insurance.claim.dto.ClaimRequest;
import com.insurance.claim.dto.ClaimResponse;
import com.insurance.claim.service.IClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Claim Submission", description = "REST API for submitting and retrieving insurance claims")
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
    @Operation(
        summary = "Submit a new insurance claim",
        description = "Creates a new insurance claim and triggers the workflow orchestration process. " +
                      "The claim will go through identity verification, policy validation, fraud detection, " +
                      "and other steps as defined in the BPMN workflow."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Claim successfully created and workflow started",
            content = @Content(schema = @Schema(implementation = ClaimResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request body or validation failure"
        )
    })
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
    @Operation(
        summary = "Get claim by ID",
        description = "Retrieves a specific claim by its unique identifier"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Claim found",
            content = @Content(schema = @Schema(implementation = ClaimResponse.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Claim not found"
        )
    })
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
    @Operation(
        summary = "Health check",
        description = "Verifies that the Claim Submission Service is running"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Service is healthy"
    )
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Claim Submission Service is running");
    }
}
