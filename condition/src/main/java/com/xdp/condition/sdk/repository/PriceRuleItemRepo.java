package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceRuleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceRuleItemRepo extends JpaRepository<PriceRuleItem, Long> {

    List<PriceRuleItem> findByCompanyIdAndPriceRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long priceRuleId, Integer status
    );

    void deleteByCompanyIdAndPriceRuleId(Long companyId, Long priceRuleId);

}