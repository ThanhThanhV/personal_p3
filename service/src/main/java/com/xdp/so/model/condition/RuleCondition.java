package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.Map;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
public class RuleCondition extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private Long promotionRuleId;
//    @Convert(converter = HashMapConverter.class)
//    @Column(columnDefinition = "text")
//    private Map<String, Object> configs;
    @Column(columnDefinition = "text")
    private String description;
    private Integer score;
    @Column(columnDefinition = "text")
    private String expression;
    @Column(columnDefinition = "TEXT[]")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> conditionRefers;

    public static RuleCondition of(Long companyId, Long promotionRuleId, Integer score, String expression, List<String> conditionRefers, String description) {
        return RuleCondition
                .builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .promotionRuleId(promotionRuleId)
//                .configs(configs)
                .score(score)
                .expression(expression)
                .conditionRefers(conditionRefers)
                .description(description)
                .build();
    }
}
