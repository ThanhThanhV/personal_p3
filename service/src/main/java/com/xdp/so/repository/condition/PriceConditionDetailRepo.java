package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.PriceConditionDetail;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceConditionDetailRepo extends JpaRepository<PriceConditionDetail, Long> {

    @Transactional
    @Modifying
    @Query(value = "delete from PriceConditionDetail " +
            "where companyId = :cid and priceConditionCode = :priceConditionCode")
    void deleteByPriceConditionCode(@Param("cid") Long cid,
                                    @Param("priceConditionCode") String priceConditionCode);

    @Transactional
    @Modifying
    @Query(value = "delete from PriceConditionDetail " +
            "where companyId = :cid " +
            "and priceConditionCode = :priceConditionCode " +
            "and itemPriceId in :itemPriceIds")
    void deleteByPriceConditionCodeAndItemPriceIn(@Param("cid") Long cid,
                                    @Param("priceConditionCode") String priceConditionCode,
                                    @Param("itemPriceIds") List<Long> itemPriceIds);
}
