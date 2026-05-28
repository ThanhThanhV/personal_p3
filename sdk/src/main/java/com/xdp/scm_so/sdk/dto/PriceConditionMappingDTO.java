package com.xdp.scm_so.sdk.dto;

// import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Deprecated
@Setter
@Getter
@SuperBuilder
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PriceConditionMappingDTO {
    private Long companyId;
    private Long priceConditionId;
    private String scope; // customer or item
    private String referType; // nếu scope là customer thì là customer hoặc group customer, nếu là item thì là item
    private String referCode; // customer or group customer or itemCode
    private Long referId; //

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant fromDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant toDate;

    private String hash;

    public static String createHash(Long cid, Long priceConditionId, String scope, String referType, String referCode, Long referId) {
        return cid + "|" + priceConditionId + "|" + scope + "|" + referType + "|" + referCode + "|" + referId;
    }

}
