package com.insurance.fraud.controller;

import com.insurance.fraud.service.FraudDetectionEngine;
import com.insurance.shared.dto.FraudResultDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * HTTP demo wrapper for the gRPC operation.
 *
 * The workflow-orchestrator calls this service using gRPC (the real requirement).
 * This controller only exists so students can use Swagger UI to send a request and see the same logic.
 */
@RestController
@RequestMapping("/grpc-demo")
@RequiredArgsConstructor
@Tag(name = "Fraud Detection (gRPC)", description = "Swagger-documented demo wrapper for the gRPC DetectFraud method")
public class FraudHttpDemoController {

    private final FraudDetectionEngine engine;

    @PostMapping("/detect-fraud")
    @Operation(
        summary = "Detect fraud risk (demo wrapper)",
        description = "HTTP wrapper around the gRPC DetectFraud operation so it can be tested from Swagger UI. " +
                      "The real gRPC API is on port 9091 and is used by the workflow-orchestrator."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Fraud risk computed", content = @Content(schema = @Schema(implementation = FraudResultDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<FraudResultDTO> detectFraud(@RequestBody DetectFraudHttpRequest req) {
        if (req == null || isBlank(req.getClaimId())) {
            return ResponseEntity.badRequest().build();
        }
        FraudResultDTO result = engine.detectFraud(
            req.getClaimId(),
            req.getClaimType(),
            req.getClaimedAmount(),
            req.getDescription()
        );
        return ResponseEntity.ok(result);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    @Data
    public static class DetectFraudHttpRequest {
        private String claimId;
        private String claimType;
        private BigDecimal claimedAmount;
        private String description;
    }
}
