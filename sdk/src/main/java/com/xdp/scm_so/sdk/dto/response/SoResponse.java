package com.xdp.scm_so.sdk.dto.response;

import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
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
// Thong tin yeu cau lien quan den So
public class SoResponse {

    @Builder.Default
    List<SoTransactionDTO> listByHeaderIds = new ArrayList<>();

    @Builder.Default
    List<SoTransactionDTO> listByTransactionIds = new ArrayList<>();

}
