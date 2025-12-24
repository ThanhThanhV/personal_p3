package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.RuleAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RuleActionRepo extends JpaRepository<RuleAction, Long> {
}
