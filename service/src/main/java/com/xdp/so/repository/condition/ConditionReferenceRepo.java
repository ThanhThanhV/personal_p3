package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.ConditionReference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConditionReferenceRepo extends JpaRepository<ConditionReference, Long> {
}
