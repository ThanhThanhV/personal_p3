package com.xdp.so.repository;

import com.xdp.so.model.PriceConditionMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionMappingRepo extends JpaRepository<PriceConditionMapping, Long> {

}
