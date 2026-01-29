/*
package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.model.SaleOrderHeader;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SaleOrderHeaderRepo extends JpaRepository<SaleOrderHeader, Long> {

    @Modifying
    @Transactional
    @Query(value = "delete from SaleOrderHeader " +
            "where companyId = :cid " +
            "and saleOrderId = :saleOrderId")
    void deleteBySaleOrderId(@Param("cid") Long companyId,
                             @Param("saleOrderId") Long saleOrderId);
}
*/
