/*
package com.xdp.so.repository;

import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.model.SaleOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface SaleOrderRepo extends JpaRepository<SaleOrder, Long> {

    Optional<SaleOrder> findByCompanyIdAndId(Long companyId, Long id);

    @Query("""
            SELECT new com.xdp.scm_so.sdk.dto.SaleOrderDTO(s.id,s.code,s.customerCode,s.customerGroup,s.processInstanceId,s.state,s.status,s.description)
            FROM SaleOrder s
            WHERE s.companyId = :cid
                 AND (LOWER(CONCAT(COALESCE(s.code, ''), COALESCE(s.description, ''))) LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#')
                 AND ('#' IN :soTypes OR s.soType IN :soTypes)
                 AND (s.createDate >= COALESCE(:fromDate, s.createDate))
                 AND (s.createDate <= COALESCE(:toDate, s.createDate))
                 AND (-1 IN :statuses OR s.status IN :statuses)
                 AND (
                    :statusWork = -1
                    OR (:statusWork = 0 AND s.createBy = :uid)
                    OR EXISTS (
                            SELECT 1
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = s.processInstanceId
                                AND wt.responsibleId = :uid
                                AND (
                                    (:statusWork = 1 AND wt.status = 0)
                                    OR (:statusWork = 2 AND wt.status IN (1, 3))
                                )
                    )
                 )
            ORDER BY s.createDate DESC
            """)
    Page<SaleOrderDTO> search(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("soTypes") List<String> soTypes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("statuses") List<Integer> statuses,
            @Param("statusWork") Integer statusWork,
            Pageable pageable
    );
}
*/
