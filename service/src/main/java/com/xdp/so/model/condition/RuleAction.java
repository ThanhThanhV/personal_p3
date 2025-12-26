package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.BaseEntity;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Map;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
public class RuleAction extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private Long promotionRuleId;
    private String type;
    @Column(columnDefinition = "text")
    @Convert(converter = HashMapConverter.class)
    private Map<String,Object> configs;
    @Column(columnDefinition = "text")
    private String description;
}
