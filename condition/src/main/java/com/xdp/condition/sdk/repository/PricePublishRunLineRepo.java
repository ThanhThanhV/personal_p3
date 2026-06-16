package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePublishRunLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PricePublishRunLineRepo extends JpaRepository<PricePublishRunLine, Long> {
}
