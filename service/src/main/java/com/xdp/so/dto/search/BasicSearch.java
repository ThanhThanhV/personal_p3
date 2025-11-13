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
public class BasicSearch {

    @Builder.Default
    String keyword = "#";

    String type;

    @Builder.Default
    String transType = "#";

    @Builder.Default
    Set<String> transTypes = Set.of("#");

    @Builder.Default
    Set<String> transCodes = Set.of("#");

    @Builder.Default
    Integer status = -1;

    @Builder.Default
    Set<Integer> statuses = Set.of(-1);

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

    @Builder.Default
    boolean remainingStock = false;

    public void setKeyword(String keyword) {
        this.keyword = keyword == null ? "#" : keyword;
    }

    public void setTransType(String transType) {
        this.transType = transType == null ? "#" : transType;
    }

    public void setTransTypes(Set<String> transTypes) {
        this.transTypes = ObjectUtils.isEmpty(transTypes) ? Set.of("#") : transTypes;
    }

    public void setTransCodes(Set<String> transCodes) {
        this.transCodes = ObjectUtils.isEmpty(transCodes) ? Set.of("#") : transCodes;
    }

    public void setStatus(Integer status) {
        this.status = status == null ? -1 : status;
    }

    public void setStatuses(Set<Integer> statuses) {
        this.statuses = ObjectUtils.isEmpty(statuses) ? Set.of(-1) : statuses;
    }

}
