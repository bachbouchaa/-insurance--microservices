package com.insurance.orchestrator.service;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Flowable-based claim orchestration service.
 * Uses Flowable BPMN engine to execute the insurance claim process.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FlowableClaimOrchestrationService {

    private final RuntimeService runtimeService;
    private final ClaimRepository claimRepository;
    
    private static final String PROCESS_KEY = "insuranceClaimProcess";

    /**
     * Start the insurance claim process using Flowable engine.
     * 
     * @param claim The claim to process
     * @return ProcessInstance ID
     */
    public String startClaimProcess(Claim claim) {
        log.info("[Flowable] Starting claim process for claimId={}", claim.getClaimId());
        
        // Prepare process variables (data passed to BPMN workflow)
        Map<String, Object> variables = new HashMap<>();
        variables.put("claimId", claim.getClaimId());
        variables.put("customerName", claim.getCustomerName());
        variables.put("customerIdentifier", claim.getCustomerIdentifier());
        variables.put("policyNumber", claim.getPolicyNumber());
        variables.put("claimType", claim.getClaimType());
        variables.put("claimedAmount", claim.getClaimedAmount());
        variables.put("description", claim.getDescription());
        
        // Start process instance (Flowable executes the BPMN automatically)
        ProcessInstance processInstance = runtimeService.startProcessInstanceByKey(
            PROCESS_KEY,
            claim.getClaimId(), // business key (links process to claim)
            variables
        );
        
        log.info("[Flowable] Process started: processInstanceId={}, businessKey={}", 
                 processInstance.getId(), claim.getClaimId());
        
        return processInstance.getId();
    }

    /**
     * Get the final status of a claim after Flowable processing.
     * 
     * @param claimId Claim identifier
     * @return Final claim status
     */
    public ClaimStatus getClaimStatus(String claimId) {
        return claimRepository.findById(claimId)
            .map(Claim::getCurrentStatus)
            .orElse(ClaimStatus.SUBMITTED);
    }
}
