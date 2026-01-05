package com.xdp.so.model.condition;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.MapUtils;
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
@Builder
@Getter
@Setter
public class RuleCondition extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long parentId;
    private Long promotionRuleId;
    private Long companyId;
    private String itemType; // condition or group
    private String sourceApplication;
    private String sourceType;
    private String sourceCode;
    private String fieldKey;
    private String operator;
    private String valueType;
    @Column(columnDefinition = "text")
    private String value; // array to String or String to String
    private boolean includeChildren;
    private boolean isMultiple;
    private String description;
    private Integer score;
    @Column(columnDefinition = "text")
    private String expression;
    private Integer depth;


    public static RuleCondition of(Long companyId,Long promotionRuleId, Long parentId, Map<String,Object> condition) {
        String itemType = MapUtils.getString(condition, "itemType","group");
        RuleConditionBuilder builder = RuleCondition
                .builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .parentId(parentId)
                .promotionRuleId(promotionRuleId)
                .itemType(itemType)
                .depth(MapUtils.getInteger(condition, "depth", 0))
                .expression(MapUtils.getString(condition, "expression"))
                .sourceApplication(MapUtils.getString(condition,"sourceApplication"))
                .sourceType(MapUtils.getString(condition,"sourceType"))
                .sourceCode(MapUtils.getString(condition,"sourceCode"))
                .fieldKey(MapUtils.getString(condition,"fieldKey"))
                .valueType(MapUtils.getString(condition,"valueType"))
                .value(MapUtils.getString(condition,"value"))
                .includeChildren(MapUtils.getBoolean(condition,"includeChildren"))
                .isMultiple(MapUtils.getBoolean(condition,"isMultiple"))
                .description(MapUtils.getString(condition,"description"))
                .score(MapUtils.getInteger(condition,"score"));
        if(itemType.equals("group")){
            builder.operator(MapUtils.getString(condition, "logicalOperator"));
        }else{
            builder.operator(MapUtils.getString(condition, "compareOperator"));
        }
        return builder.build();
    }
}
