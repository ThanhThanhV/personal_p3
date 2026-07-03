package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePublishRunLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PricePublishRunLineRepo extends JpaRepository<PricePublishRunLine, Long> {

    List<PricePublishRunLine> findByCompanyIdAndRunCodeOrderByIdAsc(Long companyId, String runCode);
}
