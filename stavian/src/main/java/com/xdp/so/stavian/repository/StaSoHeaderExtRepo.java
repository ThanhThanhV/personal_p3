package com.xdp.so.stavian.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.stavian.model.StaSoHeaderExt;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StaSoHeaderExtRepo extends BaseRepo<StaSoHeaderExt, Long> {

    Optional<StaSoHeaderExt> findByCompanyIdAndId(Long companyId, Long id);

    @Query("SELECT c FROM StaSoHeaderExt c WHERE c.companyId = :companyId AND c.soHeaderId = :soHeaderId")
    Optional<StaSoHeaderExt> findByCompanyIdAndSoHeaderId(@Param("companyId") Long companyId,
                                                           @Param("soHeaderId") Long soHeaderId);
}
