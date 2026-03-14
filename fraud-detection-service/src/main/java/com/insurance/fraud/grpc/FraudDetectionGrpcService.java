package com.insurance.fraud.grpc;

import com.insurance.fraud.proto.FraudDetectionRequest;
import com.insurance.fraud.proto.FraudDetectionResponse;
import com.insurance.fraud.proto.FraudDetectionServiceGrpc;
import com.insurance.shared.enums.FraudRiskLevel;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.math.BigDecimal;

/**
 * Fraud Detection gRPC Service Implementation.
 * Exposes gRPC operations for fraud detection.
 * PROJECT_SPEC.md section 4.4 & 6 (gRPC requirement).
 */
@GrpcService
public class FraudDetectionGrpcService extends FraudDetectionServiceGrpc.FraudDetectionServiceImplBase {

    @Override
    public void detectFraud(FraudDetectionRequest request, StreamObserver<FraudDetectionResponse> responseObserver) {
        FraudRiskLevel riskLevel = evaluateFraudRisk(
                BigDecimal.valueOf(request.getClaimedAmount()),
                request.getDescription()
        );

        String reason = switch (riskLevel) {
            case LOW -> "LOW risk based on amount and description";
            case MEDIUM -> "MEDIUM risk based on amount/keywords";
            case HIGH -> "HIGH risk due to amount threshold or suspicious indicators";
        };

        FraudDetectionResponse response = FraudDetectionResponse.newBuilder()
                .setClaimId(request.getClaimId())
                .setRiskLevel(riskLevel.name())
                .setReason(reason)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    private FraudRiskLevel evaluateFraudRisk(BigDecimal claimedAmount, String description) {
        BigDecimal amount = claimedAmount == null ? BigDecimal.ZERO : claimedAmount;
        String normalizedDescription = description == null ? "" : description.toLowerCase();

        FraudRiskLevel level;
        if (amount.compareTo(new BigDecimal("1000")) < 0) {
            level = FraudRiskLevel.LOW;
        } else if (amount.compareTo(new BigDecimal("5000")) <= 0) {
            level = FraudRiskLevel.MEDIUM;
        } else {
            level = FraudRiskLevel.HIGH;
        }

        if (normalizedDescription.contains("fraud")
                || normalizedDescription.contains("suspicious")
                || normalizedDescription.contains("fake")
                || normalizedDescription.contains("staged")) {
            if (level == FraudRiskLevel.LOW) {
                return FraudRiskLevel.MEDIUM;
            }
            if (level == FraudRiskLevel.MEDIUM) {
                return FraudRiskLevel.HIGH;
            }
        }

        return level;
    }
}
