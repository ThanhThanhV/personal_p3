package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.PriceConditionMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionMappingRepo extends JpaRepository<PriceConditionMapping, Long> {
}
