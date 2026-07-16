package com.xdp.so.dto.search;

// import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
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
    public static final String DEFAULT_STRING = "#";
    public static final Long DEFAULT_LONG = -1L;
    public static final Integer DEFAULT_INT = -1;
    public static final Set<String> DEFAULT_STRING_SET = Set.of(DEFAULT_STRING);
    public static final Set<Long> DEFAULT_LONG_SET = Set.of(DEFAULT_LONG);
    public static final Set<Integer> DEFAULT_INT_SET = Set.of(DEFAULT_INT);

    Set<Long> ids;

    @Builder.Default
    String keyword = DEFAULT_STRING;

    @Builder.Default
    String type = DEFAULT_STRING;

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

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    boolean remainingStock = false;

    // ===== Item / Site / Warehouse ID & Code parameters =====
    @Builder.Default
    Long itemId = DEFAULT_LONG;

    @Builder.Default
    String itemCode = DEFAULT_STRING;

    @Builder.Default
    Long siteId = DEFAULT_LONG;

    @Builder.Default
    String siteCode = DEFAULT_STRING;

    @Builder.Default
    Long warehouseId = DEFAULT_LONG;

    @Builder.Default
    String warehouseCode = DEFAULT_STRING;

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

    public void setItemId(Long itemId) {
        this.itemId = itemId == null ? DEFAULT_LONG : itemId;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = ObjectUtils.isEmpty(itemCode) ? DEFAULT_STRING : itemCode;
    }

    public void setSiteId(Long siteId) {
        this.siteId = siteId == null ? DEFAULT_LONG : siteId;
    }

    public void setSiteCode(String siteCode) {
        this.siteCode = ObjectUtils.isEmpty(siteCode) ? DEFAULT_STRING : siteCode;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId == null ? DEFAULT_LONG : warehouseId;
    }

    public void setWarehouseCode(String warehouseCode) {
        this.warehouseCode = ObjectUtils.isEmpty(warehouseCode) ? DEFAULT_STRING : warehouseCode;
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
