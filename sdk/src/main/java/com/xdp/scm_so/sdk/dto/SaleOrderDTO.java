package com.xdp.scm_so.sdk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.converter.HashMapConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.Date;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderDTO extends XDPBaseDTO {
    private String soType;
    private String code;
    private String customerCode;
    private String customerGroup;
    private String currency;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> data;
    Long processInstanceId;
    String state;
    private String description;

    public SaleOrderDTO(Long id, String code, String customerCode, String customerGroup, Long processInstanceId, String state, Integer status, String description) {
        this.id = id;
        this.code = code;
        this.customerCode = customerCode;
        this.customerGroup = customerGroup;
        this.processInstanceId = processInstanceId;
        this.state = state;
        this.status = status;
        this.description = description;
    }
}
