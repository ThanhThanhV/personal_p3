package com.xdp.so.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreditUsageDTO {
    private String customerCode;
    private BigDecimal approvedTotal;
    private BigDecimal paidTotal;
    private BigDecimal usedCredit;
}
