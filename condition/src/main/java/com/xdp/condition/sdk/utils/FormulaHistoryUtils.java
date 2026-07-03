package com.xdp.condition.sdk.utils;

import com.xdp.condition.sdk.model.PricingFormulaHistory;
import com.xdp.condition.sdk.repository.FormulaHistoryRepo;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Shared utility để ghi audit log cho Formula, Variable, và Version.
 * Dùng chung bởi FormulaService, FormulaVariableService, FormulaVersionService.
 */
@Component
public class FormulaHistoryUtils {

    @Autowired
    private FormulaHistoryRepo historyRepo;

    public void write(RequestContext context,
                      Long formulaId,
                      String objectCode,
                      ConditionConstants.FormulaHistoryObjectType objectType,
                      ConditionConstants.FormulaHistoryAction action,
                      String detail) {
        write(context, formulaId, objectCode, objectType, action, detail, null);
    }

    public void write(RequestContext context,
                      Long formulaId,
                      String objectCode,
                      ConditionConstants.FormulaHistoryObjectType objectType,
                      ConditionConstants.FormulaHistoryAction action,
                      String detail,
                      Map<String, Object> details) {
        PricingFormulaHistory history = PricingFormulaHistory.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaId(formulaId)
                .objectType(objectType.name())
                .objectCode(objectCode)
                .action(action.name())
                .detail(detail)
                .details(details)
                .createBy(context.getRequester())
                .createDate(Instant.now())
                .build();
        historyRepo.save(history);
    }

    /**
     * Tính phần thay đổi giữa hai snapshot, trả về {field: {oldValue, newValue}}
     * cho mọi field (hợp của 2 tập key) có giá trị khác nhau.
     * CREATE → truyền {@code before} rỗng (oldValue null);
     * DELETE → truyền {@code after} rỗng (newValue null);
     * UPDATE → chỉ field thực sự đổi.
     */
    public static Map<String, Object> diff(Map<String, Object> before, Map<String, Object> after) {
        Map<String, Object> out = new LinkedHashMap<>();
        Set<String> keys = new LinkedHashSet<>(before.keySet());
        keys.addAll(after.keySet());
        for (String key : keys) {
            Object oldValue = before.get(key);
            Object newValue = after.get(key);
            if (!Objects.equals(oldValue, newValue)) {
                Map<String, Object> change = new LinkedHashMap<>();
                change.put("oldValue", oldValue);
                change.put("newValue", newValue);
                out.put(key, change);
            }
        }
        return out;
    }
}
