package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Slf4j
@Component("expertAssessmentDelegate")
@RequiredArgsConstructor
public class ExpertAssessmentDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        
        log.info("[Flowable] Expert assessment for claimId={}", claimId);
        
        // Simulate expert assessment (204 identifier triggers rejection)
        boolean expertApproved = !customerIdentifier.contains("204");
        
        // Set variable for XOR gateway decision
        execution.setVariable("expertApproved", expertApproved);
        
        log.info("[Flowable] Expert assessment result: expertApproved={}", expertApproved);
    }
}
