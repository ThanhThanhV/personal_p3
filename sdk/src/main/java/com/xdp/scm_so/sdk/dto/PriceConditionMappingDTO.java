package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PriceConditionMappingDTO {
    private Long companyId;
    private Long priceConditionId;
    private String scope; // customer or item
    private String referType; // nếu scope là customer thì là customer hoặc group customer, nếu là item thì là item
    private String referCode; // customer or group customer or itemCode
    private Long referId; //
    private Date fromDate;
    private Date toDate;
    private String hash;

    public static String createHash(Long cid, Long priceConditionId, String scope, String referType, String referCode, Long referId) {
        return cid + "|" + priceConditionId + "|" + scope + "|" + referType + "|" + referCode + "|" + referId;
    }
}
