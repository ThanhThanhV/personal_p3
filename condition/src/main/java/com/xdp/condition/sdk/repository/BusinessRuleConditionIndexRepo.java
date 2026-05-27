package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.BusinessRuleConditionIndex;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BusinessRuleConditionIndexRepo extends JpaRepository<BusinessRuleConditionIndex, Long> {

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

}