package com.xdp.so.stavian.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Composite key (id + companyId) cho entity stavian, mirror đúng convention của
 * com.xdp.so.model.Identity ở module service. KHÔNG import trực tiếp class đó vì
 * stavian không (và không được) phụ thuộc vào module service (tránh circular
 * dependency: service -> stavian -> service).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Identity implements Serializable {
    private Long id;
    private Long companyId;
}
