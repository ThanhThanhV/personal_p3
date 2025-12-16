package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.PriceConditionCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionCustomerRepo extends JpaRepository<PriceConditionCustomer, Long> {
}
