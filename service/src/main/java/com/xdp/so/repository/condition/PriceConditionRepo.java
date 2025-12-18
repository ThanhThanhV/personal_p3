package com.xdp.so.repository.condition;

import com.xdp.scm_so.sdk.dto.PriceConditionDTO;
import com.xdp.so.model.condition.PriceCondition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PriceConditionRepo extends JpaRepository<PriceCondition, Long> {

    Optional<PriceCondition> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PriceCondition> findByCompanyIdAndCode(Long companyId, String code);

    @Query(name = "PriceCondition.search",nativeQuery = true)
    Page<PriceConditionDTO> search(@Param("cid") Long cid,
                                   @Param("keyword") String keyword,
                                   @Param("status") Integer status,
                                   @Param("discountType") String discountType,
                                   Pageable pageable);
}
