package com.xdp.so.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.util.Date;
import java.util.Set;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoHeaderSearch extends BasicSearch {

    @Builder.Default
    Set<String> customerCodes = Set.of("#");

    @Builder.Default
    Set<String> soHeaderCodes = Set.of("#");

    @Builder.Default
    Set<String> doHeaderCodes = Set.of("#");

    @Builder.Default
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromDocumentDate = new Date(0);

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date toDocumentDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromTransDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date toTransDate;

    public void setCustomerCodes(Set<String> customerCodes) {
        this.customerCodes = ObjectUtils.isEmpty(customerCodes) ? Set.of("#") : customerCodes;
    }

    public void setSoHeaderCodes(Set<String> soHeaderCodes) {
        this.soHeaderCodes = ObjectUtils.isEmpty(soHeaderCodes) ? Set.of("#") : soHeaderCodes;
    }

    public void setDoHeaderCodes(Set<String> doHeaderCodes) {
        this.doHeaderCodes = ObjectUtils.isEmpty(doHeaderCodes) ? Set.of("#") : doHeaderCodes;
    }

}
