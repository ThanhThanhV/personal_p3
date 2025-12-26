package com.xdp.so.repository;

import com.xdp.so.model.Involve;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Set;

@Repository
public interface InvolveRepo extends JpaRepository<Involve, Long> {

    Set<Involve> findByCompanyIdAndEntityId(Long companyId, Long entityId);

}
