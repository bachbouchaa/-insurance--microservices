package com.insurance.orchestrator.service;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import com.insurance.shared.enums.FraudRiskLevel;
import com.insurance.shared.enums.DocumentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Claim Orchestration Service
 * Implements all internal business logic tasks for claim processing.
 * Corresponds to PROJECT_SPEC.md Steps 2, 5-10 (internal tasks).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimOrchestrationService {

    private final ClaimRepository claimRepository;

    // Business rule: fraud threshold for auto-rejection
    private static final BigDecimal FRAUD_REJECTION_THRESHOLD = new BigDecimal("5000");

    // ============ STEP 2: IDENTITY VERIFICATION ============

    public IdentityVerificationResult verifyIdentity(String claimId) {
        log.info("Step 2: Verifying identity for claim: {}", claimId);
        
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        
        // Simulated identity verification logic
        // In production: call actual identity provider
        boolean isVerified = simulateIdentityVerification(claim.getCustomerIdentifier());

        IdentityVerificationResult result = new IdentityVerificationResult();
        result.setClaimId(claimId);
        result.setVerified(isVerified);
        
        if (isVerified) {
            result.setStatus(ClaimStatus.IDENTITY_VERIFIED);
            result.setMessage("Customer identity verified successfully");
            log.info("Identity verification PASSED for claim: {}", claimId);
        } else {
            result.setStatus(ClaimStatus.IDENTITY_REJECTED);
            result.setMessage("Customer identity verification FAILED");
            log.warn("Identity verification FAILED for claim: {}", claimId);
        }

        // Update claim status
        claim.setCurrentStatus(result.getStatus());
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        return result;
    }

    private boolean simulateIdentityVerification(String customerId) {
        // Deterministic rule from PROJECT_SPEC suggestions.
        return customerId != null && customerId.startsWith("ID-VALID");
    }

    // ============ STEP 5: ELIGIBILITY & RULE EVALUATION ============

    public EligibilityRuleResult evaluateEligibilityRules(String claimId, FraudRiskLevel fraudLevel) {
        log.info("Step 5: Evaluating eligibility rules for claim: {}", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        EligibilityRuleResult result = new EligibilityRuleResult();
        result.setClaimId(claimId);

        // BUSINESS RULE 3 (PROJECT_SPEC.md Section 12):
        // If fraud risk is HIGH AND claimed amount > threshold → AUTO_REJECT
        if (fraudLevel == FraudRiskLevel.HIGH && 
            claim.getClaimedAmount().compareTo(FRAUD_REJECTION_THRESHOLD) > 0) {
            
            result.setStatus(ClaimStatus.AUTO_REJECTED);
            result.setPassed(false);
            result.setMessage(String.format(
                "AUTO_REJECTED: Fraud risk is HIGH and claimed amount (%.2f) exceeds threshold (%.2f)",
                claim.getClaimedAmount(), FRAUD_REJECTION_THRESHOLD
            ));
            log.warn("Rule evaluation: AUTO_REJECT for claim {} (HIGH fraud + high amount)", claimId);
        } else {
            // All other claims continue
            result.setStatus(ClaimStatus.FRAUD_CHECKED);
            result.setPassed(true);
            result.setMessage("Eligibility rules evaluation PASSED. Continuing to document review.");
            log.info("Rule evaluation: PASSED for claim {}", claimId);
        }

        // Update claim status
        claim.setCurrentStatus(result.getStatus());
        if (fraudLevel != null) {
            claim.setFraudRisk(fraudLevel);
        }
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        return result;
    }

    // ============ STEP 6: DOCUMENT REVIEW ============

    public DocumentReviewResult reviewDocuments(String claimId) {
        log.info("Step 6: Reviewing documents for claim: {}", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        DocumentReviewResult result = new DocumentReviewResult();
        result.setClaimId(claimId);

        // Simulate document review
        DocumentStatus docStatus = simulateDocumentReview(claim);
        result.setDocumentStatus(docStatus);

        switch (docStatus) {
            case DOCUMENTS_VALID:
                result.setStatus(ClaimStatus.UNDER_EXPERT_REVIEW);
                result.setMessage("Documents are valid. Proceeding to expert assessment.");
                log.info("Document review: VALID for claim {}", claimId);
                break;
            case DOCUMENTS_MISSING:
                result.setStatus(ClaimStatus.SUSPENDED);
                result.setMessage("Required documents are missing. Claim suspended.");
                log.warn("Document review: MISSING for claim {}", claimId);
                break;
            case DOCUMENTS_INVALID:
                result.setStatus(ClaimStatus.DOCUMENTS_REJECTED);
                result.setMessage("Submitted documents are invalid. Claim rejected.");
                log.warn("Document review: INVALID for claim {}", claimId);
                break;
        }

        claim.setCurrentStatus(result.getStatus());
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        return result;
    }

    private DocumentStatus simulateDocumentReview(Claim claim) {
        String description = claim.getDescription() == null ? "" : claim.getDescription().toLowerCase();

        if (description.contains("missing-doc")) {
            return DocumentStatus.DOCUMENTS_MISSING;
        }
        if (description.contains("invalid-doc")) {
            return DocumentStatus.DOCUMENTS_INVALID;
        }
        return DocumentStatus.DOCUMENTS_VALID;
    }

    // ============ STEP 7: EXPERT ASSESSMENT ============

    public ExpertAssessmentResult assessExpert(String claimId) {
        log.info("Step 7: Expert assessment for claim: {}", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        ExpertAssessmentResult result = new ExpertAssessmentResult();
        result.setClaimId(claimId);

        // Simulate expert decision
        boolean approved = simulateExpertDecision(claim);
        
        if (approved) {
            result.setDesision("APPROVED");
            result.setStatus(ClaimStatus.APPROVED);
            result.setMessage("Expert approved the claim for further processing.");
            log.info("Expert assessment: APPROVED for claim {}", claimId);
        } else {
            result.setDesision("REJECTED");
            result.setStatus(ClaimStatus.REJECTED);
            result.setMessage("Expert rejected the claim based on review.");
            log.warn("Expert assessment: REJECTED for claim {}", claimId);
        }

        claim.setCurrentStatus(result.getStatus());
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        return result;
    }

    private boolean simulateExpertDecision(Claim claim) {
        BigDecimal claimedAmount = claim.getClaimedAmount() == null ? BigDecimal.ZERO : claim.getClaimedAmount();
        String claimType = claim.getClaimType() == null ? "" : claim.getClaimType().toLowerCase();
        String description = claim.getDescription() == null ? "" : claim.getDescription().toLowerCase();

        if (description.contains("suspicious") || description.contains("unclear")) {
            return false;
        }
        if (claimedAmount.compareTo(new BigDecimal("20000")) > 0) {
            return false;
        }

        return claimType.contains("accident")
                || claimType.contains("vehicle")
                || claimType.contains("medical")
                || claimType.contains("property")
                || claimType.isBlank();
    }

    // ============ STEP 8: COMPENSATION CALCULATION ============

    public CompensationCalculationResult calculateCompensation(String claimId) {
        log.info("Step 8: Calculating compensation for claim: {}", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        CompensationCalculationResult result = new CompensationCalculationResult();
        result.setClaimId(claimId);

        if (claim.getCurrentStatus() != ClaimStatus.APPROVED) {
            result.setMessage("Claim is not approved. No compensation to calculate.");
            result.setApprovedAmount(BigDecimal.ZERO);
            log.info("Compensation calculation: Skipped (claim not approved) for {}", claimId);
            return result;
        }

        // Simple compensation logic: approve full claimed amount or apply cap
        BigDecimal approvedAmount = claim.getClaimedAmount();
        BigDecimal cap = new BigDecimal("100000");

        if (approvedAmount.compareTo(cap) > 0) {
            approvedAmount = cap;
            result.setMessage(String.format(
                "Compensation capped at %.2f (claimed: %.2f)",
                cap, claim.getClaimedAmount()
            ));
        } else {
            result.setMessage(String.format(
                "Compensation approved at full amount: %.2f",
                approvedAmount
            ));
        }

        result.setApprovedAmount(approvedAmount);
        
        claim.setApprovedAmount(approvedAmount);
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        log.info("Compensation calculation: {} for claim {}", result.getMessage(), claimId);
        return result;
    }

    // ============ STEP 9: PAYMENT AUTHORIZATION ============

    public PaymentAuthorizationResult authorizePayment(String claimId) {
        log.info("Step 9: Authorizing payment for claim: {}", claimId);

        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isEmpty()) {
            throw new IllegalArgumentException("Claim not found: " + claimId);
        }

        Claim claim = claimOpt.get();
        PaymentAuthorizationResult result = new PaymentAuthorizationResult();
        result.setClaimId(claimId);

        // Simulate payment authorization
        boolean authorized = simulatePaymentAuthorization(claim.getApprovedAmount());

        if (authorized) {
            result.setAuthorized(true);
            result.setStatus(ClaimStatus.PAYMENT_AUTHORIZED);
            result.setMessage("Payment authorized successfully");
            log.info("Payment authorization: AUTHORIZED for claim {}", claimId);
        } else {
            result.setAuthorized(false);
            result.setStatus(ClaimStatus.PAYMENT_DENIED);
            result.setMessage("Payment authorization denied");
            log.warn("Payment authorization: DENIED for claim {}", claimId);
        }

        claim.setCurrentStatus(result.getStatus());
        claim.setUpdatedAt(LocalDateTime.now());
        claimRepository.update(claim);

        return result;
    }

    private boolean simulatePaymentAuthorization(BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        // Keep payment authorization simple and deterministic for demo scenarios.
        return amount.compareTo(new BigDecimal("4000")) <= 0;
    }

    // ============ STEP 10: NOTIFICATIONS (integrated throughout) ============

    public void recordNotification(String claimId, String eventType, String message) {
        log.info("Notification for claim {} [{}]: {}", claimId, eventType, message);
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isPresent()) {
            claimRepository.recordHistoryEvent(claimOpt.get(), "[NOTIFICATION] " + eventType + ": " + message);
        }
    }

    // ============ RESULT CLASSES ============

    public static class IdentityVerificationResult {
        private String claimId;
        private boolean verified;
        private ClaimStatus status;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public boolean isVerified() { return verified; }
        public void setVerified(boolean verified) { this.verified = verified; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class EligibilityRuleResult {
        private String claimId;
        private boolean passed;
        private ClaimStatus status;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class DocumentReviewResult {
        private String claimId;
        private DocumentStatus documentStatus;
        private ClaimStatus status;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public DocumentStatus getDocumentStatus() { return documentStatus; }
        public void setDocumentStatus(DocumentStatus documentStatus) { this.documentStatus = documentStatus; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class ExpertAssessmentResult {
        private String claimId;
        private String desision;
        private ClaimStatus status;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public String getDesision() { return desision; }
        public void setDesision(String desision) { this.desision = desision; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class CompensationCalculationResult {
        private String claimId;
        private BigDecimal approvedAmount;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public BigDecimal getApprovedAmount() { return approvedAmount; }
        public void setApprovedAmount(BigDecimal approvedAmount) { this.approvedAmount = approvedAmount; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class PaymentAuthorizationResult {
        private String claimId;
        private boolean authorized;
        private ClaimStatus status;
        private String message;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public boolean isAuthorized() { return authorized; }
        public void setAuthorized(boolean authorized) { this.authorized = authorized; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
