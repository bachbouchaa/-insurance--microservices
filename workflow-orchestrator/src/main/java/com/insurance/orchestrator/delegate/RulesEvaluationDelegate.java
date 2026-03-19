package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component("rulesEvaluationDelegate")
@RequiredArgsConstructor
public class RulesEvaluationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String fraudRiskLevel = (String) execution.getVariable("fraudRiskLevel");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Rules evaluation for claimId={}, fraudRiskLevel={}, amount={}", 
                 claimId, fraudRiskLevel, claimedAmount);
        
        // Business rule: Auto-reject HIGH fraud claims above $5000
        boolean autoReject = "HIGH".equals(fraudRiskLevel) && 
                            claimedAmount != null && 
                            claimedAmount.compareTo(BigDecimal.valueOf(5000)) > 0;
        
        // Set variable for XOR gateway decision
        execution.setVariable("autoReject", autoReject);
        
        if (autoReject) {
            log.info("[Flowable] Claim auto-rejected: HIGH fraud risk with amount > $5000");
        } else {
            log.info("[Flowable] Claim passed rules evaluation, proceeding to manual review");
        }
    }
}
