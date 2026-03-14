package com.insurance.claim.repository;

import com.insurance.claim.model.Claim;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-Memory Claim Repository.
 * Stores claims in memory for this academic project.
 * In a production system, this would be replaced with a database implementation.
 */
@Repository
public class ClaimRepository {

    // Use ConcurrentHashMap for thread-safe in-memory storage
    private final Map<String, Claim> claims = new ConcurrentHashMap<>();

    /**
     * Save a claim to the in-memory repository.
     * 
     * @param claim Claim to save
     * @return Saved claim
     */
    public Claim save(Claim claim) {
        claims.put(claim.getClaimId(), claim);
        return claim;
    }

    /**
     * Retrieve a claim by ID.
     * 
     * @param claimId Claim identifier
     * @return Optional containing the claim if found, empty otherwise
     */
    public Optional<Claim> findById(String claimId) {
        return Optional.ofNullable(claims.get(claimId));
    }

    /**
     * Retrieve all claims.
     * 
     * @return List of all claims
     */
    public List<Claim> findAll() {
        return new ArrayList<>(claims.values());
    }

    /**
     * Check if a claim exists.
     * 
     * @param claimId Claim identifier
     * @return true if claim exists, false otherwise
     */
    public boolean existsById(String claimId) {
        return claims.containsKey(claimId);
    }

    /**
     * Update an existing claim.
     * 
     * @param claim Claim to update
     * @return Updated claim
     */
    public Claim update(Claim claim) {
        claims.put(claim.getClaimId(), claim);
        return claim;
    }

    /**
     * Clear all claims (useful for testing).
     */
    public void deleteAll() {
        claims.clear();
    }
}
