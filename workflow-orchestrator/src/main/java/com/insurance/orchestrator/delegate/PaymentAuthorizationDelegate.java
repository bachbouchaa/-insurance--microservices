package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component("paymentAuthorizationDelegate")
@RequiredArgsConstructor
public class PaymentAuthorizationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        BigDecimal claimedAmount = (BigDecimal) execution.getVariable("claimedAmount");
        
        log.info("[Flowable] Payment authorization for claimId={}, claimedAmount={}", 
                 claimId, claimedAmount);
        
        // Simulate payment authorization (205 identifier triggers failure)
        boolean paymentAuthorized = !customerIdentifier.contains("205");
        
        // Set variable for XOR gateway decision
        execution.setVariable("paymentAuthorized", paymentAuthorized);
        
        log.info("[Flowable] Payment authorization result: paymentAuthorized={}", paymentAuthorized);
    }
}
