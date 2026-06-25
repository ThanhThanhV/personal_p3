package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.ItemPriceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemPriceHistoryRepo extends JpaRepository<ItemPriceHistory, Long> {
    @Query( "SELECT iph " +
            "FROM ItemPriceHistory iph " +
            "WHERE iph.status = 1 " +
            "AND iph.companyId = :companyId " +
            "AND iph.itemPriceId = :itemPriceId " +
            "ORDER BY iph.modifiedDate DESC ")
    Page<ItemPriceHistory> getHistory(
            @Param("itemPriceId") Long itemPriceId,
            @Param("companyId") Long companyId,
            Pageable pageable
    );
}
