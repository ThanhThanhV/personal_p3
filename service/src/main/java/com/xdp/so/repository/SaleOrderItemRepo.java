/*
package com.xdp.so.repository;

import com.xdp.so.model.SaleOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SaleOrderItemRepo extends JpaRepository<SaleOrderItem, Long> {

    boolean existsBySaleOrderId(Long saleOrderId);

    List<SaleOrderItem> findBySaleOrderId(Long saleOrderId);

    Optional<SaleOrderItem> findByCompanyIdAndId(Long companyId, Long id);
}
*/
