package com.xdp.so.stavian.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.stavian.model.StaSoTypeExt;

import java.util.Optional;

public interface StaSoTypeExtRepo extends BaseRepo<StaSoTypeExt, Long> {
    Optional<StaSoTypeExt> findBySoTypeCode(String soTypeCode);
    Optional<StaSoTypeExt> findBySoTypeCodeAndCompanyId(String soTypeCode, Long companyId);
}
