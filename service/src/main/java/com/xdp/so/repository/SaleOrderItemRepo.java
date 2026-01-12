package com.xdp.so.repository;

import com.xdp.so.model.SaleOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleOrderItemRepo extends JpaRepository<SaleOrderItem, Long> {

    boolean existsBySaleOrderId(Long saleOrderId);
}
