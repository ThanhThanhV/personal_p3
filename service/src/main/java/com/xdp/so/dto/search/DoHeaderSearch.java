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
    Set<String> transTypes = Set.of("#");

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date toDate;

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

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    public void setTransTypes(Set<String> transTypes) {
        this.transTypes = ObjectUtils.isEmpty(transTypes) ? Set.of("#") : transTypes;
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

        // transaction
        if (ObjectUtils.isEmpty(search.getTransTypes())) {
            search.setTransTypes(Set.of(defaultValue));
        } else {
            search.setTransTypes(search.getTransTypes());
        }

        // status
        if (ObjectUtils.isEmpty(search.getStatus())) {
            search.setStatus(-1);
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
