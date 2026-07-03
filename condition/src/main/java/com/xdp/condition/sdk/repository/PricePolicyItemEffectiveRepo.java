package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePolicyItemEffective;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PricePolicyItemEffectiveRepo extends JpaRepository<PricePolicyItemEffective, Long> {

    List<PricePolicyItemEffective> findByCompanyIdAndPolicyIdAndStatus(Long companyId, Long policyId, int status);

    void deleteByCompanyIdAndPolicyIdAndStatus(Long companyId, Long policyId, int status);

    Optional<PricePolicyItemEffective> findByCompanyIdAndIdAndStatus(Long companyId, Long id, int status);
}
