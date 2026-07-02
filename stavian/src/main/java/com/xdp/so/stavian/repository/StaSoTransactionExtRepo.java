package com.xdp.so.stavian.repository;

import com.xdp.so.stavian.model.StaSoTransactionExt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaSoTransactionExtRepo extends JpaRepository<StaSoTransactionExt, Long> {
    Optional<StaSoTransactionExt> findBySoTransactionId(Long soTransactionId);
}
