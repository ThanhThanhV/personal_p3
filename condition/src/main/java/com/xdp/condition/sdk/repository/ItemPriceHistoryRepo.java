package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.ItemPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemPriceHistoryRepo extends JpaRepository<ItemPriceHistory, Long> {
}
