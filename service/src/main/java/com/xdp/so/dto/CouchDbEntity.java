package com.xdp.so.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public interface CouchDbEntity {

    @JsonProperty("_id")
    String getCouchId();

    @JsonProperty("_rev")
    String getRevision();

    @JsonProperty("_rev")
    void setRevision(String revision);

    Long getCompanyId();

    default Map<String, Object> toMap() {
        return new ObjectMapper().convertValue(
                this,
                new TypeReference<Map<String, Object>>() {}
        );
    }
}
