package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public interface CouchDbEntity {
    String getCouchId();

    void setCouchId(String id);

    @JsonProperty("_rev")
    String getRevision();

    @JsonProperty("_rev")
    void setRevision(String revision);

    Long getCompanyId();
}
