package com.insurance.shared.enums;

/**
 * Represents all possible claim statuses throughout the claim processing workflow.
 * Aligned with PROJECT_SPEC.md section 11.
 */
public enum ClaimStatus {
    SUBMITTED,
    IDENTITY_VERIFIED,
    IDENTITY_REJECTED,
    POLICY_VALIDATED,
    POLICY_REJECTED,
    FRAUD_CHECKED,
    AUTO_REJECTED,
    WAITING_FOR_DOCUMENTS,
    DOCUMENTS_REJECTED,
    UNDER_EXPERT_REVIEW,
    APPROVED,
    REJECTED,
    PAYMENT_AUTHORIZED,
    PAYMENT_DENIED,
    COMPLETED,
    SUSPENDED
}
