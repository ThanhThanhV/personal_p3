package com.xdp.condition.sdk.utils;

import com.xdp.condition.sdk.model.PricingFormulaHistory;
import com.xdp.condition.sdk.repository.FormulaHistoryRepo;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;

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
        PricingFormulaHistory history = PricingFormulaHistory.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .formulaId(formulaId)
                .objectType(objectType.name())
                .objectCode(objectCode)
                .action(action.name())
                .detail(detail)
                .createBy(context.getRequester())
                .createDate(Instant.now())
                .build();
        historyRepo.save(history);
    }
}
