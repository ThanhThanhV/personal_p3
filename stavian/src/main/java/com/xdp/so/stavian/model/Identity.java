package com.xdp.so.stavian.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

// Composite key local cho module stavian — theo README convention không import từ com.xdp.so.model.Identity.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Identity implements Serializable {
    private Long id;
    private Long companyId;
}
