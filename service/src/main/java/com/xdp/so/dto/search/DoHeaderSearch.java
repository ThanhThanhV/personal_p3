package com.xdp.so.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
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

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromDocumentDate;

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

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    public void setCustomerCodes(Set<String> customerCodes) {
        this.customerCodes = ObjectUtils.isEmpty(customerCodes) ? Set.of("#") : customerCodes;
    }

    public void setSoHeaderCodes(Set<String> soHeaderCodes) {
        this.soHeaderCodes = ObjectUtils.isEmpty(soHeaderCodes) ? Set.of("#") : soHeaderCodes;
    }

    public void setDoHeaderCodes(Set<String> doHeaderCodes) {
        this.doHeaderCodes = ObjectUtils.isEmpty(doHeaderCodes) ? Set.of("#") : doHeaderCodes;
    }

    public void setFromTotalAmount(BigDecimal fromTotalAmount) {
        this.fromTotalAmount = fromTotalAmount == null ? BigDecimal.valueOf(-1) : fromTotalAmount;
    }

    public void setToTotalAmount(BigDecimal toTotalAmount) {
        this.toTotalAmount = toTotalAmount == null ? BigDecimal.valueOf(-1) : toTotalAmount;
    }

    public static void setDefaultData(DoHeaderSearch search) {
        String defaultValue = ApplicationConstants.Symbol.HASHTAG.getValue();

        if (search == null) {
            search = DoHeaderSearch.builder().build();
        }

        // keyword
        if (ObjectUtils.isEmpty(search.getKeyword())) {
            search.setKeyword(defaultValue);
        } else {
            search.setKeyword(search.getKeyword().toLowerCase());
        }

        // transTypes
        if (ObjectUtils.isEmpty(search.getTransCodes())) {
            search.setTransCodes(Set.of(defaultValue));
        }

        // customers
        if (ObjectUtils.isEmpty(search.getCustomerCodes())) {
            search.setCustomerCodes(Set.of(defaultValue));
        }

        // customers
        if (ObjectUtils.isEmpty(search.getStatuses())) {
            search.setStatuses(Set.of(-1));
        }

        // fromTotalAmount
        if (ObjectUtils.isNotEmpty(search.getFromTotalAmount())) {
            search.setFromTotalAmount(BigDecimal.valueOf(-1));
        }

        // toTotalAmount
        if (ObjectUtils.isNotEmpty(search.getToTotalAmount())) {
            search.setToTotalAmount(BigDecimal.valueOf(-1));
        }
    }

}
