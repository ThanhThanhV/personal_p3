package com.xdp.so.dto.projection;

import java.math.BigDecimal;

/**
 * Một ref_usage SO → DO còn hiệu lực: soQuantity theo đơn vị dòng SO, doLineQuantity theo đơn vị dòng DO
 * (để quy SL đã xuất GI của dòng DO về đơn vị dòng SO).
 */
public record SoDoUsageLine(Long soTransactionId, Long doTransactionId, String doHeaderCode,
                            BigDecimal soQuantity, BigDecimal doLineQuantity) {
}
