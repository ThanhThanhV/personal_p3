package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePolicyActionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PricePolicyActionLogRepo extends JpaRepository<PricePolicyActionLog, Long> {
}
