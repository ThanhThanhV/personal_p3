package com.xdp.condition.sdk.dto.projection;

import java.time.Instant;

public interface BaseTreeProjection {

    Long getId();

    Long getCompanyId();

    Long getParentId();

    String getParentCode();

    String getParentName();

    String getParentDisplayName();

    Long getRootId();

    String getCode();

    String getName();

    String getDescription();

    String getPath();

    Integer getLevel();

    Instant getFromDate();

    Instant getToDate();

    Integer getPriority();

    String getInheritMode();

    Integer getStatus();

    String getCreateBy();

    Instant getCreateDate();

    String getUpdateBy();

    Instant getModifiedDate();

    Boolean getMatched();

}
