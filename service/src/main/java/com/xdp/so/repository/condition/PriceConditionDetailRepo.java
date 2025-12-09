package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.PriceConditionDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionDetailRepo extends JpaRepository<PriceConditionDetail, Long> {
}
