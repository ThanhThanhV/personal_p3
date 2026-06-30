package com.xdp.so.stavian.repository;

import com.xdp.so.stavian.model.StaSoHeaderExt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaSoHeaderExtRepo extends JpaRepository<StaSoHeaderExt, Long> {
    Optional<StaSoHeaderExt> findBySoHeaderId(Long soHeaderId);
}