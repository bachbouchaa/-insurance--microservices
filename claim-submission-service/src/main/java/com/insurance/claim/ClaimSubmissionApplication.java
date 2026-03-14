package com.insurance.claim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Claim Submission Service Application.
 * 
 * REST API entry point for customers to submit insurance claims.
 * PROJECT_SPEC.md section 4.1: Claim Submission Service
 * 
 * Exposes:
 * - POST /claims - Submit a new claim
 * - GET /claims/{claimId} - Retrieve claim by ID
 */
@SpringBootApplication
public class ClaimSubmissionApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClaimSubmissionApplication.class, args);
    }
}
