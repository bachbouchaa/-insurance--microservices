package com.insurance.orchestrator.controller;

import com.insurance.orchestrator.service.FlowableClaimOrchestrationService;
import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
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

import java.util.Map;
import java.util.Optional;
import java.time.LocalDateTime;

/**
 * Workflow Orchestrator REST Controller
 * Entry point for triggering Flowable BPMN workflows.
 * Internal service called by claim-submission-service.
 */
@Slf4j
@RestController
@RequestMapping("/internal/workflow")
@RequiredArgsConstructor
@Tag(name = "Workflow Orchestration", description = "Flowable BPMN workflow orchestration for insurance claim processing")
public class WorkflowOrchestrationController {

    private final FlowableClaimOrchestrationService flowableOrchestrationService;
    private final ClaimRepository claimRepository;

    /**
     * Receive a newly submitted claim and process it through Flowable BPMN workflow.
     */
    @PostMapping("/claims")
    @Operation(
        summary = "Submit and process claim through Flowable BPMN workflow",
        description = "Receives a claim from claim-submission-service and triggers the Flowable BPMN process. " +
                      "The workflow includes: identity verification, SOAP policy validation, gRPC fraud detection, " +
                      "eligibility rules (XOR gateway), document review (XOR gateway), expert assessment (XOR gateway), " +
                      "compensation calculation, and payment authorization (XOR gateway)."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Flowable workflow executed successfully",
            content = @Content(
                schema = @Schema(implementation = FlowableClaimOrchestrationService.ProcessStartResponse.class),
                examples = @ExampleObject(
                    name = "Approved Claim",
                    value = "{\"processInstanceId\":\"abc-123\",\"finalStatus\":\"COMPLETED\",\"orchestrationEngine\":\"Flowable BPMN\",\"claimId\":\"CLAIM-123\"}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid claim data"
        )
    })
    public ResponseEntity<?> submitAndProcessClaim(@RequestBody Claim claim) {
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
        
        log.info("[Flowable] Received claim for BPMN workflow: {}", claim.getClaimId());
        
        FlowableClaimOrchestrationService.ProcessStartResponse response = 
            flowableOrchestrationService.startClaimProcess(claim);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Query current status of a claim in the workflow.
     */
    @GetMapping("/status/{claimId}")
    @Operation(
        summary = "Get workflow status for a claim",
        description = "Returns the current processing status of a claim"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Status retrieved",
            content = @Content(schema = @Schema(implementation = Map.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Claim not found"
        )
    })
    public ResponseEntity<Map<String, Object>> getWorkflowStatus(
        @Parameter(description = "Unique claim identifier") 
        @PathVariable("claimId") String claimId
    ) {
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Claim claim = claimOpt.get();
        Map<String, Object> status = Map.of(
            "claimId", claimId,
            "currentStatus", claim.getCurrentStatus(),
            "approvedAmount", claim.getApprovedAmount() != null ? claim.getApprovedAmount() : 0,
            "orchestrationEngine", "Flowable BPMN"
        );

        return ResponseEntity.ok(status);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Verify orchestrator service is running")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "service", "workflow-orchestrator",
            "engine", "Flowable BPMN 7.0.1"
        ));
    }
}
