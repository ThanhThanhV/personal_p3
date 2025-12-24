package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Map;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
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
    private String actionType;
    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> configs;
}
