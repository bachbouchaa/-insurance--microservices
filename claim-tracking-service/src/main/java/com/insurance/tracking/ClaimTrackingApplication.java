package com.insurance.tracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Claim Tracking Service starter application.
 * Provides GraphQL queries for claim tracking and history.
 */
@SpringBootApplication
public class ClaimTrackingApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClaimTrackingApplication.class, args);
    }
}
