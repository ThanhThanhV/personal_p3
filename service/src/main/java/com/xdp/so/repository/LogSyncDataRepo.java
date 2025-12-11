package com.xdp.so.repository;

import com.xdp.so.model.LogSyncData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LogSyncDataRepo extends JpaRepository<LogSyncData, Long> {

}
