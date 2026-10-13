package com.xdp.so.repository;

import com.xdp.so.model.SoDeliveryInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SoDeliveryInfoRepo extends JpaRepository<SoDeliveryInfo, Long> {
    Optional<SoDeliveryInfo> findByCompanyIdAndSoHeaderId(Long companyId, Long soHeaderId);

    /** Trả về [SoDeliveryInfo, soHeader.code] theo danh sách mã SO — dùng cho DO thừa hưởng. */
    @Query("""
            SELECT sdi, soh.code
            FROM SoDeliveryInfo sdi
            JOIN SoHeader soh ON soh.id = sdi.soHeaderId
            WHERE sdi.companyId = :cid
              AND soh.companyId = :cid
              AND soh.code IN :codes
            ORDER BY soh.code
            """)
    List<Object[]> findWithSoCodeBySoCodes(@Param("cid") Long cid, @Param("codes") Collection<String> codes);
}
