package com.xdp.so.dto.projection;

import java.util.List;
import java.util.Set;

public interface SaleGroupResponse {

    Long getId();

    Long getParentId();

    String getCode();

    String getName();

    String getDescription();

    String getType();

    Integer getStatus();

    List<Long> getOrgs();

    String getInvolveId();

    Set<String> getInvolveIds();

}
