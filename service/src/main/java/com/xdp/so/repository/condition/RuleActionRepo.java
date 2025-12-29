package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.RuleAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RuleActionRepo extends JpaRepository<RuleAction, Long> {

    Optional<RuleAction> findByCompanyIdAndId(Long companyId, Long id);
}
