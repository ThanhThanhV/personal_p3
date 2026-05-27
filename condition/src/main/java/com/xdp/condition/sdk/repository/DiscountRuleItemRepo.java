package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.DiscountRuleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiscountRuleItemRepo extends JpaRepository<DiscountRuleItem, Long> {

    List<DiscountRuleItem> findByCompanyIdAndDiscountRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long discountRuleId, Integer status
    );

    void deleteByCompanyIdAndDiscountRuleId(Long companyId, Long discountRuleId);

}