package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.Condition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConditionRepo extends JpaRepository<Condition, Long> {
}
