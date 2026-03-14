package com.insurance.orchestrator.repository;

import com.insurance.shared.model.Claim;
import com.insurance.shared.enums.ClaimStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Central Claim Repository for Workflow Orchestrator
 * Thread-safe in-memory storage for all claims during processing.
 * Holds single source of truth for claim state and history.
 */
@Slf4j
@Repository
public class ClaimRepository {
    private final Map<String, Claim> claims = new ConcurrentHashMap<>();
    private final Map<String, List<ClaimHistoryEvent>> histories = new ConcurrentHashMap<>();

    public Claim save(Claim claim) {
        log.debug("Saving claim: {}", claim.getClaimId());
        claims.put(claim.getClaimId(), claim);
        recordHistoryEvent(claim, "Claim " + claim.getCurrentStatus().toString());
        return claim;
    }

    public Optional<Claim> findById(String claimId) {
        return Optional.ofNullable(claims.get(claimId));
    }

    public Claim update(Claim claim) {
        log.debug("Updating claim: {}", claim.getClaimId());
        if (!claims.containsKey(claim.getClaimId())) {
            throw new IllegalArgumentException("Claim not found: " + claim.getClaimId());
        }
        claims.put(claim.getClaimId(), claim);
        recordHistoryEvent(claim, "Status changed to " + claim.getCurrentStatus().toString());
        return claim;
    }

    public List<Claim> findAll() {
        return new ArrayList<>(claims.values());
    }

    public boolean existsById(String claimId) {
        return claims.containsKey(claimId);
    }

    public List<ClaimHistoryEvent> getHistory(String claimId) {
        return new ArrayList<>(histories.getOrDefault(claimId, new ArrayList<>()));
    }

    public void recordHistoryEvent(Claim claim, String message) {
        ClaimHistoryEvent event = new ClaimHistoryEvent();
        event.setClaimId(claim.getClaimId());
        event.setStatus(claim.getCurrentStatus());
        event.setMessage(message);
        event.setTimestamp(new Date());
        
        histories.computeIfAbsent(claim.getClaimId(), k -> new ArrayList<>()).add(event);
        log.debug("Recorded history event for claim {}: {}", claim.getClaimId(), message);
    }

    public void deleteAll() {
        claims.clear();
        histories.clear();
    }

    public int count() {
        return claims.size();
    }

    /**
     * Simple history event data class
     */
    public static class ClaimHistoryEvent {
        private String claimId;
        private ClaimStatus status;
        private String message;
        private Date timestamp;

        public String getClaimId() { return claimId; }
        public void setClaimId(String claimId) { this.claimId = claimId; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Date getTimestamp() { return timestamp; }
        public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

        @Override
        public String toString() {
            return String.format("[%s] %s: %s", timestamp, status, message);
        }
    }
}
