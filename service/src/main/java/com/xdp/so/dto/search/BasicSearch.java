package com.xdp.so.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.Optional;
import java.util.Set;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BasicSearch {

    // ===== Default constants =====
    static final String DEFAULT_STRING = "#";
    static final Long DEFAULT_LONG = -1L;
    static final Integer DEFAULT_INT = -1;
    static final Set<String> DEFAULT_STRING_SET = Set.of(DEFAULT_STRING);
    static final Set<Long> DEFAULT_LONG_SET = Set.of(DEFAULT_LONG);
    static final Set<Integer> DEFAULT_INT_SET = Set.of(DEFAULT_INT);

    Set<Long> ids;

    @Builder.Default
    String keyword = DEFAULT_STRING;

    @Builder.Default
    String type=DEFAULT_STRING;

    @Builder.Default
    String transType = DEFAULT_STRING;

    @Builder.Default
    Set<String> transTypes = DEFAULT_STRING_SET;

    @Builder.Default
    Set<String> transCodes = DEFAULT_STRING_SET;

    // 0: Viec toi yeu cau, 1: Viec toi phai lam, 2: Viec toi da hoan thanh
    @Builder.Default
    Integer statusWork = DEFAULT_INT;

    @Builder.Default
    Integer status = DEFAULT_INT;

    @Builder.Default
    Set<Integer> statuses = DEFAULT_INT_SET;

    @Builder.Default
    Set<Integer> taskStatuses = DEFAULT_INT_SET;

    @Builder.Default
    Set<String> creators = DEFAULT_STRING_SET;

    @Builder.Default
    Set<String> refCodes = DEFAULT_STRING_SET;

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
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    boolean remainingStock = false;

    public void setKeyword(String keyword) {
        this.keyword = ObjectUtils.isEmpty(keyword) ? DEFAULT_STRING : keyword;
    }

    public void setTransType(String transType) {
        this.transType = ObjectUtils.isEmpty(transType) ? DEFAULT_STRING : transType;
    }

    public void setTransTypes(Set<String> transTypes) {
        this.transTypes = ObjectUtils.isEmpty(transTypes) ? DEFAULT_STRING_SET : transTypes;
    }

    public void setTransCodes(Set<String> transCodes) {
        this.transCodes = ObjectUtils.isEmpty(transCodes) ? DEFAULT_STRING_SET : transCodes;
    }

    public void setFromTotalAmount(BigDecimal fromTotalAmount) {
        this.fromTotalAmount = fromTotalAmount == null ? BigDecimal.valueOf(-1) : fromTotalAmount;
    }

    public void setToTotalAmount(BigDecimal toTotalAmount) {
        this.toTotalAmount = toTotalAmount == null ? BigDecimal.valueOf(-1) : toTotalAmount;
    }

    public void setStatus(Integer status) {
        this.status = ObjectUtils.isEmpty(status) ? DEFAULT_INT : status;
    }

    public void setStatuses(Set<Integer> statuses) {
        this.statuses = ObjectUtils.isEmpty(statuses) ? DEFAULT_INT_SET : statuses;
    }

    public void setCreators(Set<String> creators) {
        this.creators = ObjectUtils.isEmpty(creators) ? DEFAULT_STRING_SET : creators;
    }

    public void setRefCodes(Set<String> refCodes) {
        this.refCodes = ObjectUtils.isEmpty(refCodes) ? DEFAULT_STRING_SET : refCodes;
    }

    public void setStatusWork(Integer statusWork) {
        this.statusWork = ObjectUtils.isEmpty(statusWork) ? DEFAULT_INT : statusWork;
        this.taskStatuses = Optional.ofNullable(statusWork)
                .map(this::mapTaskStatus)
                .orElseGet(() ->
                        ObjectUtils.isNotEmpty(taskStatuses) ? taskStatuses : DEFAULT_INT_SET
                );
    }

    private Set<Integer> mapTaskStatus(Integer statusWork) {
        return switch (statusWork) {
            case 1 -> Set.of(0);
            case 2 -> Set.of(1, 3);
            case -1 -> Collections.emptySet();
            default -> Collections.emptySet();
        };
    }

}
