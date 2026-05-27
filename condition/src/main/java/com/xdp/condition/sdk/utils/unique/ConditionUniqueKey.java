package com.xdp.condition.sdk.utils.unique;

import com.xdp.condition.sdk.model.BusinessRuleCondition;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConditionUniqueKey {

    String sourceApplication;

    String sourceType;

    String sourceCode;

    String fieldKey;

    public static ConditionUniqueKey of(BusinessRuleCondition c) {
        return ConditionUniqueKey.builder()
                .sourceApplication(c.getSourceApplication())
                .sourceType(c.getSourceType())
                .sourceCode(c.getSourceCode())
                .fieldKey(c.getFieldKey())
                .build();
    }

    public static ConditionUniqueKey of(Map<String, Object> node) {
        return ConditionUniqueKey.builder()
                .sourceApplication(MapConditionUtils.getString(node, "sourceApplication"))
                .sourceType(MapConditionUtils.getString(node, "sourceType"))
                .sourceCode(MapConditionUtils.getString(node, "sourceCode"))
                .fieldKey(MapConditionUtils.getString(node, "fieldKey"))
                .build();
    }

}