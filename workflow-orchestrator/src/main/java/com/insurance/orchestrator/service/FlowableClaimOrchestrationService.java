package com.insurance.orchestrator.service;

import com.insurance.orchestrator.repository.ClaimRepository;
import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.HistoryService;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;
import java.math.BigDecimal;

/**
 * Flowable-based claim orchestration service.
 * Uses Flowable BPMN engine to execute the insurance claim process.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FlowableClaimOrchestrationService {

    private final RuntimeService runtimeService;
    private final HistoryService historyService;
    private final ClaimRepository claimRepository;
    
    private static final String PROCESS_KEY = "insuranceClaimProcess";

    /**
     * Start the insurance claim process using Flowable engine.
     * 
     * @param claim The claim to process
     * @return Process start response with final status
     */
    public ProcessStartResponse startClaimProcess(Claim claim) {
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

        // Delegates set variables inside Flowable; read the final values back from the engine
        Map<String, Object> finalVariables = fetchFinalProcessVariables(processInstance.getId());

        // Determine final status based on process variables and end state
        ClaimStatus finalStatus = determineFinalStatus(claim.getClaimId(), finalVariables);

        // Update claim with final status
        updateClaimFinalStatus(claim.getClaimId(), finalStatus, finalVariables);
        
        return new ProcessStartResponse(
            processInstance.getId(),
            finalStatus.name(),
            "Flowable BPMN",
            claim.getClaimId()
        );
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

    /**
     * Fetch final variables after process execution.
     * If the process already completed, runtime variables are gone, so we use history.
     */
    private Map<String, Object> fetchFinalProcessVariables(String processInstanceId) {
        try {
            Map<String, Object> runtimeVars = runtimeService.getVariables(processInstanceId);
            if (runtimeVars != null && !runtimeVars.isEmpty()) {
                return runtimeVars;
            }
        } catch (Exception ignored) {
            // Process likely completed; fall back to history.
        }

        List<HistoricVariableInstance> historicVars = historyService.createHistoricVariableInstanceQuery()
            .processInstanceId(processInstanceId)
            .list();

        if (historicVars == null || historicVars.isEmpty()) {
            return Map.of();
        }

        return historicVars.stream().collect(Collectors.toMap(
            HistoricVariableInstance::getVariableName,
            HistoricVariableInstance::getValue,
            (a, b) -> b
        ));
    }

    /**
     * Determine final status based on process variables after Flowable execution.
     */
    private ClaimStatus determineFinalStatus(String claimId, Map<String, Object> variables) {
        // Check each workflow decision point in order
        
        Boolean identityVerified = (Boolean) variables.get("identityVerified");
        if (identityVerified != null && !identityVerified) {
            return ClaimStatus.IDENTITY_REJECTED;
        }
        
        Boolean policyValid = (Boolean) variables.get("policyValid");
        if (policyValid != null && !policyValid) {
            return ClaimStatus.POLICY_REJECTED;
        }
        
        Boolean autoReject = (Boolean) variables.get("autoReject");
        if (autoReject != null && autoReject) {
            return ClaimStatus.AUTO_REJECTED;
        }
        
        String documentStatus = (String) variables.get("documentStatus");
        if ("MISSING".equals(documentStatus)) {
            return ClaimStatus.SUSPENDED;
        }
        if ("INVALID".equals(documentStatus)) {
            return ClaimStatus.DOCUMENTS_REJECTED;
        }
        
        Boolean expertApproved = (Boolean) variables.get("expertApproved");
        if (expertApproved != null && !expertApproved) {
            return ClaimStatus.REJECTED;
        }
        
        Boolean paymentAuthorized = (Boolean) variables.get("paymentAuthorized");
        if (paymentAuthorized != null && !paymentAuthorized) {
            return ClaimStatus.REJECTED;
        }
        
        // If all checks passed, claim is completed
        return ClaimStatus.COMPLETED;
    }

    /**
     * Update claim with final status and approved amount.
     */
    private void updateClaimFinalStatus(String claimId, ClaimStatus finalStatus, Map<String, Object> variables) {
        claimRepository.findById(claimId).ifPresent(claim -> {
            claim.setCurrentStatus(finalStatus);
            
            // Set approved amount if available
            Object approvedAmount = variables.get("approvedAmount");
            if (approvedAmount instanceof BigDecimal) {
                claim.setApprovedAmount((BigDecimal) approvedAmount);
            }
            
            claimRepository.save(claim);
            log.info("[Flowable] Updated claim {} with final status: {}", claimId, finalStatus);
        });
    }

    /**
     * Response object for Flowable process start
     */
    @Data
    public static class ProcessStartResponse {
        private final String processInstanceId;
        private final String finalStatus;
        private final String orchestrationEngine;
        private final String claimId;
        
        public ProcessStartResponse(String processInstanceId, String finalStatus, String orchestrationEngine, String claimId) {
            this.processInstanceId = processInstanceId;
            this.finalStatus = finalStatus;
            this.orchestrationEngine = orchestrationEngine;
            this.claimId = claimId;
        }
    }
}
