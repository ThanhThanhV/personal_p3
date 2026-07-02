package com.xdp.so.stavian.repository;

import com.xdp.so.stavian.model.StaSoTransactionExt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StaSoTransactionExtRepo extends JpaRepository<StaSoTransactionExt, Long> {
    Optional<StaSoTransactionExt> findBySoTransactionId(Long soTransactionId);

    List<StaSoTransactionExt> findBySoTransactionIdIn(Collection<Long> soTransactionIds);

    @Modifying
    @Query("DELETE FROM StaSoTransactionExt e WHERE e.soTransactionId IN :soTransactionIds")
    void deleteAllBySoTransactionIdIn(Collection<Long> soTransactionIds);
}
