package com.xdp.so.model;

import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderHeader extends BaseEntity<Long> {

    @Id
    private Long id;
    private Long companyId;
    private Long saleOrderId;
    private String headerCode;
    private String headerType;

}
