package com.xdp.scm_so.sdk.dto.response;

import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Thong tin Xuat kho tu SO
public class DoResponse {

    @Builder.Default
    List<DoTransactionDTO> listByHeaderIds = new ArrayList<>();

    @Builder.Default
    List<DoTransactionDTO> listByTransactionIds = new ArrayList<>();

}
