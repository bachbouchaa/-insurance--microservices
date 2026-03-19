package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component("compensationCalculationDelegate")
@RequiredArgsConstructor
public class CompensationCalculationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Compensation calculation for claimId={}, claimedAmount={}", 
                 claimId, claimedAmount);
        
        // Simple calculation: approve full amount for demonstration
        BigDecimal approvedAmount = claimedAmount != null ? claimedAmount : BigDecimal.ZERO;
        
        // Set variable for tracking and payment
        execution.setVariable("approvedAmount", approvedAmount);
        
        log.info("[Flowable] Compensation calculated: approvedAmount={}", approvedAmount);
    }
}
