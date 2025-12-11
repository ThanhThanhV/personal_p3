package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.PriceConditionMapping;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PriceConditionMappingRepo extends JpaRepository<PriceConditionMapping, Long> {


    @Transactional
    @Modifying
    @Query(value = "delete from PriceConditionMapping " +
            "where companyId = :cid and priceConditionCode = :priceConditionCode")
    void deleteByPriceConditionCode(@Param("cid") Long cid,
                                    @Param("priceConditionCode") String priceConditionCode);
}
