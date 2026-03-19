package com.insurance.orchestrator.controller;

import com.insurance.orchestrator.service.ClaimOrchestrationService;
import com.insurance.orchestrator.service.ExternalIntegrationClient;
import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.dto.PolicyValidationResultDTO;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * Workflow Orchestrator REST Controller
 * Entry point for triggering and monitoring claim workflows.
 * Internal service (not exposed directly to customers - called by claim-submission-service).
 */
@Slf4j
@RestController
@RequestMapping("/internal/workflow")
@RequiredArgsConstructor
@Tag(name = "Workflow Orchestration", description = "Internal API for BPMN workflow orchestration and claim processing coordination")
public class WorkflowOrchestrationController {

    private final ClaimOrchestrationService orchestrationService;
    private final ClaimRepository claimRepository;
    private final ExternalIntegrationClient externalIntegrationClient;
    private final com.insurance.orchestrator.service.FlowableClaimOrchestrationService flowableOrchestrationService;

    /**
     * Receive a newly submitted claim from claim-submission-service and process it.
     */
    @PostMapping("/claims")
    @Operation(
        summary = "Submit and process claim through workflow",
        description = "Receives a claim from claim-submission-service and immediately triggers the complete " +
                      "BPMN workflow including identity verification, policy validation (SOAP), fraud detection (gRPC), " +
                      "eligibility rules, document review, expert assessment, compensation calculation, and payment authorization."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Workflow executed successfully (check finalStatus in response)",
            content = @Content(schema = @Schema(implementation = Map.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid claim data"
        )
    })
    public ResponseEntity<Map<String, Object>> submitAndProcessClaim(@RequestBody Claim claim) {
        if (claim == null || claim.getClaimId() == null || claim.getClaimId().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "claimId is required"));
        }

        if (claim.getCurrentStatus() == null) {
            claim.setCurrentStatus(ClaimStatus.SUBMITTED);
        }
        if (claim.getCreatedAt() == null) {
            claim.setCreatedAt(LocalDateTime.now());
        }
        claim.setUpdatedAt(LocalDateTime.now());

        claimRepository.save(claim);
        orchestrationService.recordNotification(claim.getClaimId(), "CLAIM_SUBMITTED",
                "Claim received by workflow orchestrator");

        return processClaim(claim.getClaimId());
    }

    /**
     * Trigger workflow for a submitted claim
     * Called by claim-submission-service after claim is stored
     */
    @PostMapping("/process/{claimId}")
    @Operation(
        summary = "Process existing claim through workflow",
        description = "Executes the complete 11-step BPMN workflow for an existing claim. " +
                      "Steps include: identity verification, SOAP policy validation, gRPC fraud detection, " +
                      "eligibility rules (XOR gateway), document review (XOR gateway), expert assessment (XOR gateway), " +
                      "compensation calculation, payment authorization (XOR gateway), and parallel notification (AND gateway). " +
                      "Returns detailed status for each workflow step."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Workflow completed (check finalStatus for result)",
            content = @Content(
                schema = @Schema(implementation = Map.class),
                examples = @ExampleObject(
                    name = "Approved Claim",
                    value = "{\"claimId\":\"CLAIM-123\",\"finalStatus\":\"COMPLETED\",\"step_2_identity\":\"Verified\",\"step_3_policy\":\"Valid and covered\",\"step_4_fraud\":\"MEDIUM\",\"reason\":\"Claim approved and payment authorized\"}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Claim not found"
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Workflow execution error"
        )
    })
    public ResponseEntity<Map<String, Object>> processClaim(
        @Parameter(description = "Unique claim identifier", example = "CLAIM-123")
        @PathVariable("claimId") String claimId
    ) {
        log.info("=== WORKFLOW STARTED for claim: {} ===", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Claim claim = claimOpt.get();
        Map<String, Object> workflowStatus = new HashMap<>();
        workflowStatus.put("claimId", claimId);
        workflowStatus.put("startTime", System.currentTimeMillis());

        try {
            // STEP 2: Identity Verification
            log.info("STEP 2: Identity Verification");
            var identityResult = orchestrationService.verifyIdentity(claimId);
            workflowStatus.put("step_2_identity", identityResult.getMessage());
            
            if (!identityResult.isVerified()) {
                orchestrationService.recordNotification(claimId, "IDENTITY_FAILED", 
                    "Your identity could not be verified. Claim rejected.");
                workflowStatus.put("finalStatus", ClaimStatus.IDENTITY_REJECTED);
                workflowStatus.put("reason", "Identity verification failed");
                log.warn("WORKFLOW STOPPED: Identity verification failed");
                return ResponseEntity.ok(workflowStatus);
            }

            claimRepository.findById(claimId).ifPresent(c -> {
                orchestrationService.recordNotification(c.getClaimId(), "IDENTITY_VERIFIED",
                    "Your identity has been verified. Processing continues.");
            });

            // STEP 3: Policy Validation
            log.info("STEP 3: Policy Validation");
            PolicyValidationOutcome policyOutcome = evaluatePolicy(claim);
            workflowStatus.put("step_3_policy", policyOutcome.message());

            if (!policyOutcome.valid() || !policyOutcome.covered()) {
                claim.setCurrentStatus(ClaimStatus.POLICY_REJECTED);
                claim.setUpdatedAt(LocalDateTime.now());
                claimRepository.update(claim);

                orchestrationService.recordNotification(claimId, "POLICY_REJECTED",
                        "Your policy is invalid or does not cover this claim type.");

                workflowStatus.put("finalStatus", ClaimStatus.POLICY_REJECTED);
                workflowStatus.put("reason", policyOutcome.message());
                log.warn("WORKFLOW STOPPED: Policy validation failed for claim {}", claimId);
                return ResponseEntity.ok(workflowStatus);
            }

            claim.setCurrentStatus(ClaimStatus.POLICY_VALIDATED);
            claim.setUpdatedAt(LocalDateTime.now());
            claimRepository.update(claim);

            // STEP 4: Fraud Detection
            log.info("STEP 4: Fraud Detection");
            var fraudLevel = evaluateFraudRisk(claim);
            workflowStatus.put("step_4_fraud", "Risk level: " + fraudLevel);

            // STEP 5: Eligibility & Rule Evaluation
            log.info("STEP 5: Eligibility & Rule Evaluation");
            var eligibilityResult = orchestrationService.evaluateEligibilityRules(claimId, fraudLevel);
            workflowStatus.put("step_5_eligibility", eligibilityResult.getMessage());
            
            if (!eligibilityResult.isPassed()) {
                orchestrationService.recordNotification(claimId, "AUTO_REJECTED", eligibilityResult.getMessage());
                workflowStatus.put("finalStatus", ClaimStatus.AUTO_REJECTED);
                workflowStatus.put("reason", "Business rule triggered automatic rejection");
                log.warn("WORKFLOW STOPPED: Business rule triggered auto-rejection");
                return ResponseEntity.ok(workflowStatus);
            }

            // STEP 6: Document Review
            log.info("STEP 6: Document Review");
            var docResult = orchestrationService.reviewDocuments(claimId);
            workflowStatus.put("step_6_documents", docResult.getMessage());
            
            if (docResult.getStatus() == ClaimStatus.SUSPENDED) {
                orchestrationService.recordNotification(claimId, "DOCUMENTS_MISSING", 
                    "Your claim is suspended pending document submission.");
                workflowStatus.put("finalStatus", ClaimStatus.SUSPENDED);
                workflowStatus.put("reason", "Documents missing - claim suspended");
                log.warn("WORKFLOW SUSPENDED: Documents missing");
                return ResponseEntity.ok(workflowStatus);
            }
            
            if (docResult.getStatus() == ClaimStatus.DOCUMENTS_REJECTED) {
                orchestrationService.recordNotification(claimId, "DOCUMENTS_INVALID", 
                    "Your submitted documents are invalid. Claim rejected.");
                workflowStatus.put("finalStatus", ClaimStatus.DOCUMENTS_REJECTED);
                workflowStatus.put("reason", "Documents invalid");
                log.warn("WORKFLOW STOPPED: Documents invalid");
                return ResponseEntity.ok(workflowStatus);
            }

            // STEP 7: Expert Assessment
            log.info("STEP 7: Expert Assessment");
            var expertResult = orchestrationService.assessExpert(claimId);
            workflowStatus.put("step_7_expert", expertResult.getMessage());
            
            if (expertResult.getStatus() == ClaimStatus.REJECTED) {
                orchestrationService.recordNotification(claimId, "EXPERT_REJECTED", 
                    "An expert has reviewed your claim and recommends rejection.");
                workflowStatus.put("finalStatus", ClaimStatus.REJECTED);
                workflowStatus.put("reason", "Expert assessment - rejected");
                log.warn("WORKFLOW STOPPED: Expert rejected");
                return ResponseEntity.ok(workflowStatus);
            }

            orchestrationService.recordNotification(claimId, "EXPERT_APPROVED",
                    "An expert has reviewed your claim and approved it. Processing continues.");

            // STEP 8: Compensation Calculation
            log.info("STEP 8: Compensation Calculation");
            var compensationResult = orchestrationService.calculateCompensation(claimId);
            workflowStatus.put("step_8_compensation", compensationResult.getMessage());

            // STEP 9: Payment Authorization
            log.info("STEP 9: Payment Authorization");
            var paymentResult = orchestrationService.authorizePayment(claimId);
            workflowStatus.put("step_9_payment", paymentResult.getMessage());
            
            if (!paymentResult.isAuthorized()) {
                claimRepository.findById(claimId).ifPresent(c -> {
                    c.setCurrentStatus(ClaimStatus.REJECTED);
                    c.setUpdatedAt(LocalDateTime.now());
                    claimRepository.update(c);
                });

                orchestrationService.recordNotification(claimId, "PAYMENT_DENIED", 
                    "Payment authorization could not be completed. Claim rejected.");
                workflowStatus.put("finalStatus", ClaimStatus.REJECTED);
                workflowStatus.put("reason", "Payment authorization failed - claim rejected");
                log.warn("WORKFLOW STOPPED: Payment authorization denied");
                return ResponseEntity.ok(workflowStatus);
            }

            orchestrationService.recordNotification(claimId, "PAYMENT_AUTHORIZED",
                    "Payment authorization completed successfully.");

            // STEP 10 & 11: Final Notification and Tracking Update
            log.info("STEP 10 & 11: Final Notification & Tracking Update");
            claimRepository.findById(claimId).ifPresent(c -> {
                c.setCurrentStatus(ClaimStatus.COMPLETED);
                claimRepository.update(c);
                orchestrationService.recordNotification(c.getClaimId(), "CLAIM_COMPLETED", 
                    "Your claim has been processed and payment has been authorized.");
            });

            workflowStatus.put("finalStatus", ClaimStatus.COMPLETED);
            workflowStatus.put("reason", "Claim approved and payment authorized");

            log.info("=== WORKFLOW COMPLETED SUCCESSFULLY for claim: {} ===", claimId);
            return ResponseEntity.ok(workflowStatus);

        } catch (Exception e) {
            log.error("WORKFLOW ERROR for claim {}: {}", claimId, e.getMessage(), e);
            workflowStatus.put("error", e.getMessage());
            workflowStatus.put("finalStatus", "ERROR");
            return ResponseEntity.internalServerError().body(workflowStatus);
        }
    }

    /**
     * Get workflow status and history for a claim
     */
    @GetMapping("/status/{claimId}")
    @Operation(
        summary = "Get claim workflow status and history",
        description = "Retrieves the current status of a claim along with its complete workflow history. " +
                      "Shows all workflow steps executed, decisions made at each gateway, and current state. " +
                      "Useful for tracking claim progress and debugging workflow issues."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Claim status retrieved successfully",
            content = @Content(
                schema = @Schema(implementation = Map.class),
                examples = @ExampleObject(
                    name = "Completed Claim Status",
                    value = "{\"claimId\":\"CLAIM-123\",\"customerName\":\"John Doe\",\"currentStatus\":\"COMPLETED\",\"fraudRisk\":\"MEDIUM\",\"approvedAmount\":2500.00,\"history\":[{\"status\":\"SUBMITTED\",\"message\":\"Claim submitted\",\"timestamp\":\"2026-03-18T19:00:00Z\"}]}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Claim not found"
        )
    })
    public ResponseEntity<Map<String, Object>> getWorkflowStatus(
        @Parameter(description = "Unique claim identifier", example = "CLAIM-123")
        @PathVariable("claimId") String claimId
    ) {
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Claim claim = claimOpt.get();
        Map<String, Object> response = new HashMap<>();
        response.put("claimId", claimId);
        response.put("customerName", claim.getCustomerName());
        response.put("customerIdentifier", claim.getCustomerIdentifier());
        response.put("policyNumber", claim.getPolicyNumber());
        response.put("claimType", claim.getClaimType());
        response.put("claimedAmount", claim.getClaimedAmount());
        response.put("description", claim.getDescription());
        response.put("currentStatus", claim.getCurrentStatus());
        response.put("fraudRisk", claim.getFraudRisk());
        response.put("approvedAmount", claim.getApprovedAmount());
        response.put("createdAt", claim.getCreatedAt());
        response.put("updatedAt", claim.getUpdatedAt());
        response.put("history", claimRepository.getHistory(claimId));

        return ResponseEntity.ok(response);
    }

    /**
     * Health check
     */
    @GetMapping("/health")
    @Operation(
        summary = "Health check endpoint",
        description = "Verifies that the Workflow Orchestrator service is running and responsive"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Service is healthy and ready to orchestrate workflows"
    )
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Workflow Orchestrator is running");
    }

    private PolicyValidationOutcome evaluatePolicy(Claim claim) {
        PolicyValidationResultDTO externalResult = externalIntegrationClient.validatePolicy(
                claim.getPolicyNumber(),
                claim.getClaimType()
        );

        if (externalResult != null) {
            String message = externalResult.getMessage() == null || externalResult.getMessage().isBlank()
                    ? "SOAP_POLICY_VALIDATION"
                    : externalResult.getMessage();
            return new PolicyValidationOutcome(externalResult.isValid(), externalResult.isCovered(), message);
        }

        log.info("Using fallback policy evaluation rules for claim {}", claim.getClaimId());
        return evaluatePolicyFallback(claim);
    }

    private PolicyValidationOutcome evaluatePolicyFallback(Claim claim) {
        String normalizedPolicy = claim.getPolicyNumber() == null ? "" : claim.getPolicyNumber().trim().toUpperCase();
        String normalizedClaimType = claim.getClaimType() == null ? "" : claim.getClaimType().trim().toLowerCase();

        boolean valid = normalizedPolicy.startsWith("POL-OK") && !normalizedPolicy.startsWith("POL-BAD");
        if (!valid) {
            return new PolicyValidationOutcome(false, false, "INVALID_POLICY");
        }

        boolean covered = normalizedClaimType.contains("accident")
                || normalizedClaimType.contains("vehicle")
                || normalizedClaimType.contains("medical")
                || normalizedClaimType.contains("property")
                || normalizedClaimType.contains("fire");

        return covered
                ? new PolicyValidationOutcome(true, true, "VALID_AND_COVERED")
                : new PolicyValidationOutcome(true, false, "NOT_COVERED");
    }

    private FraudRiskLevel evaluateFraudRisk(Claim claim) {
        FraudRiskLevel externalLevel = externalIntegrationClient.assessFraudRisk(
                claim.getClaimId(),
                claim.getClaimType(),
                claim.getClaimedAmount(),
                claim.getDescription()
        );

        if (externalLevel != null) {
            return externalLevel;
        }

        log.info("Using fallback fraud evaluation rules for claim {}", claim.getClaimId());
        return evaluateFraudRiskFallback(claim);
    }

    private FraudRiskLevel evaluateFraudRiskFallback(Claim claim) {
        BigDecimal amount = claim.getClaimedAmount() == null ? BigDecimal.ZERO : claim.getClaimedAmount();
        String description = claim.getDescription() == null ? "" : claim.getDescription().toLowerCase();

        FraudRiskLevel level;
        if (amount.compareTo(new BigDecimal("1000")) < 0) {
            level = FraudRiskLevel.LOW;
        } else if (amount.compareTo(new BigDecimal("5000")) <= 0) {
            level = FraudRiskLevel.MEDIUM;
        } else {
            level = FraudRiskLevel.HIGH;
        }

        if (description.contains("fraud")
                || description.contains("suspicious")
                || description.contains("fake")
                || description.contains("staged")) {
            if (level == FraudRiskLevel.LOW) {
                return FraudRiskLevel.MEDIUM;
            }
            if (level == FraudRiskLevel.MEDIUM) {
                return FraudRiskLevel.HIGH;
            }
        }

        return level;
    }

    private record PolicyValidationOutcome(boolean valid, boolean covered, String message) {
    }

    /**
     * NEW: Process claim using Flowable BPMN engine (real orchestrator).
     * This replaces the manual Java orchestration above with a BPMN-driven workflow.
     */
    @PostMapping("/flowable/claims")
    @Operation(
        summary = "Submit and process claim via Flowable BPMN engine",
        description = "Uses Flowable BPMN engine to execute insurance-claim-flowable.bpmn20.xml. " +
                      "Flowable automatically runs service tasks, evaluates XOR gateways, and manages process state."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Claim processed by Flowable"),
        @ApiResponse(responseCode = "400", description = "Invalid claim data")
    })
    public ResponseEntity<Map<String, Object>> submitAndProcessClaimFlowable(@RequestBody Claim claim) {
        if (claim == null || claim.getClaimId() == null || claim.getClaimId().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "claimId is required"));
        }

        if (claim.getCurrentStatus() == null) {
            claim.setCurrentStatus(ClaimStatus.SUBMITTED);
        }
        if (claim.getCreatedAt() == null) {
            claim.setCreatedAt(LocalDateTime.now());
        }
        claim.setUpdatedAt(LocalDateTime.now());

        claimRepository.save(claim);
        log.info("[Flowable] Received claim: {}", claim.getClaimId());

        // Start Flowable BPMN process
        String processInstanceId = flowableOrchestrationService.startClaimProcess(claim);
        
        // Wait a bit for synchronous process execution
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Read final status after process completes
        ClaimStatus finalStatus = flowableOrchestrationService.getClaimStatus(claim.getClaimId());
        
        Map<String, Object> response = new HashMap<>();
        response.put("claimId", claim.getClaimId());
        response.put("processInstanceId", processInstanceId);
        response.put("finalStatus", finalStatus.name());
        response.put("orchestrationEngine", "Flowable BPMN");
        
        return ResponseEntity.ok(response);
    }
}
