package com.xdp.so.repository;

import com.xdp.so.model.PriceCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionRepo extends JpaRepository<PriceCondition, Long> {
}
