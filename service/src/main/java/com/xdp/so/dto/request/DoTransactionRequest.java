package com.xdp.so.dto.request;

import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.util.List;
import java.util.Set;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoTransactionRequest {

    boolean showError;

    @Builder.Default
    Set<Long> deleteIds = Set.of(-1L);

    List<DoTransactionDTO> transactions;

    public Set<Long> getDeleteIds() {
        return ObjectUtils.isEmpty(deleteIds) ? Set.of(-1L) : deleteIds;
    }

}
