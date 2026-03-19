package com.insurance.orchestrator.delegate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Slf4j
@Component("documentReviewDelegate")
@RequiredArgsConstructor
public class DocumentReviewDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String claimId = (String) execution.getVariable("claimId");
        String customerIdentifier = (String) execution.getVariable("customerIdentifier");
        
        log.info("[Flowable] Document review for claimId={}", claimId);
        
        // Simulate document review based on customer identifier markers
        String documentStatus;
        if (customerIdentifier.contains("102")) {
            documentStatus = "MISSING";  // Documents missing
        } else if (customerIdentifier.contains("203")) {
            documentStatus = "INVALID";  // Documents invalid
        } else {
            documentStatus = "VALID";    // Documents OK
        }
        
        // Set variables for XOR gateway decisions
        execution.setVariable("documentStatus", documentStatus);
        execution.setVariable("documentsMissing", "MISSING".equals(documentStatus));
        execution.setVariable("documentsInvalid", "INVALID".equals(documentStatus));
        
        log.info("[Flowable] Document review result: documentStatus={}", documentStatus);
    }
}
