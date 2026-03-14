package com.insurance.policy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Policy Validation Service starter application.
 * Provides SOAP endpoints for policy validation.
 */
@SpringBootApplication
public class PolicyValidationApplication {

    public static void main(String[] args) {
        SpringApplication.run(PolicyValidationApplication.class, args);
    }
}
