package com.xdp.scm_so.sdk.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.HashSet;
import java.util.Set;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
// Thong tin yeu cau lien quan den SO
public class SoRequest {

    // Danh sach SoHeaderID
    @Builder.Default
    Set<Long> headerIds = new HashSet<>();

    // Danh sach SoTransaction ID
    @Builder.Default
    Set<Long> transactionIds = new HashSet<>();

}
