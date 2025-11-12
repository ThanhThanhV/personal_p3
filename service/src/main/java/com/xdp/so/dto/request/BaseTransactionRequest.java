package com.xdp.so.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BaseTransactionRequest {

    // Loai: HEADER/TRANSACTION
    String type;

    // ID cua HEADER/TRANSACTION
    Long id;

}
