package com.xdp.so.dto.search;

// import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.time.Instant;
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
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "UTC"
    )*/
    Instant fromDocumentDate = Instant.EPOCH;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "UTC"
    )*/
    Instant toDocumentDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "UTC"
    )*/
    Instant fromTransDate;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "UTC"
    )*/
    Instant toTransDate;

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
