package com.xdp.so.dto.projection;

import java.util.List;

public interface SaleOrgResponse {

    Long getId();

    Long getParentId();

    String getCode();

    String getName();

    String getDescription();

    String getType();

    Integer getStatus();

    List<Long> getOrgs();

    Long getSaleGroupId();

}
