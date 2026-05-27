package com.xdp.condition.sdk.utils;

import com.xdp.condition.sdk.model.BaseRule;
import com.xdp.lib.exceptions.BusinessException;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RuleTimeValidator {

    public void validateRange(Instant fromDate, Instant toDate) {
        if (fromDate == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_from_date);
        }

        if (toDate != null && toDate.isBefore(fromDate)) {
            throw new BusinessException(ConditionConstants.ValidationCode.invalid_to_date_must_after_or_equal_from_date);
        }
    }

    public void validateInsideParent(BaseRule child, BaseRule parent) {
        validateRange(child.getFromDate(), child.getToDate());
        validateRange(parent.getFromDate(), parent.getToDate());

        if (child.getFromDate().isBefore(parent.getFromDate())) {
            throw new BusinessException(ConditionConstants.ValidationCode.invalid_child_from_date_must_inside_parent_date);
        }

        // Cha vô thời hạn => con có hạn hoặc vô thời hạn đều được
        if (parent.getToDate() == null) {
            return;
        }

        // Cha có hạn mà con vô thời hạn => sai
        if (child.getToDate() == null) {
            throw new BusinessException(ConditionConstants.ValidationCode.invalid_child_to_date_must_inside_parent_date);
        }

        if (child.getToDate().isAfter(parent.getToDate())) {
            throw new BusinessException(ConditionConstants.ValidationCode.invalid_child_to_date_must_inside_parent_date);
        }
    }

}