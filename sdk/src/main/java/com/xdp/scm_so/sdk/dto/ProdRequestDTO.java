package com.xdp.scm_so.sdk.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Yeu cau san xuat
public class ProdRequestDTO {

    // Ma yeu cau san xuat
    String prodRequestCode;

    // So luong san xuat
    BigDecimal prodRequestQty;

    // Ma ban hang
    String soHeaderCode;

    // Ma giao dich ban hang
    String soTransCode;

    @Builder.Default
    Boolean sync = false;

}
