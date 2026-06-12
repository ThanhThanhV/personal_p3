package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePolicyRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PricePolicyRuleRepo extends JpaRepository<PricePolicyRule, Long> {

    /**
     * Tìm rule đang active của một policy.
     * Dùng trong getRule và saveRule (upsert logic).
     */
    Optional<PricePolicyRule> findByCompanyIdAndPolicyIdAndStatus(Long companyId, Long policyId, int status);
}
