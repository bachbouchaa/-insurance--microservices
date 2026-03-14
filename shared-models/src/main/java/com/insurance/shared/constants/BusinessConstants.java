package com.insurance.shared.constants;

import java.math.BigDecimal;

/**
 * Business constants as defined in PROJECT_SPEC.md.
 * Used across all services for consistent decision-making.
 */
public class BusinessConstants {
    /**
     * Fraud threshold: High fraud claims above this amount are auto-rejected.
     * As per PROJECT_SPEC.md section 4.5, recommended threshold is 5000.
     */
    public static final BigDecimal FRAUD_REJECTION_THRESHOLD = new BigDecimal("5000");

    /**
     * Default coverage percentage: used in compensation calculation if not specified by policy.
     */
    public static final BigDecimal DEFAULT_COVERAGE_PERCENTAGE = new BigDecimal("100");

    /**
     * Maximum compensation cap: no compensation should exceed this amount.
     */
    public static final BigDecimal MAXIMUM_COMPENSATION_CAP = new BigDecimal("100000");

    private BusinessConstants() {
        // Utility class
    }
}
