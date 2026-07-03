package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePublishRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PricePublishRunRepo extends JpaRepository<PricePublishRun, Long> {

    List<PricePublishRun> findByCompanyIdAndPolicyIdOrderByCreateDateDesc(Long companyId, Long policyId);
}
