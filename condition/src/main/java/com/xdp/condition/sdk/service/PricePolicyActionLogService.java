package com.xdp.condition.sdk.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.condition.sdk.dto.PricePolicyActionLogRecord;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.model.PricePolicyActionLog;
import com.xdp.condition.sdk.repository.PricePolicyActionLogRepo;
import com.xdp.lib.dto.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

@Slf4j
@Service
public class PricePolicyActionLogService {

    @Autowired
    private PricePolicyActionLogRepo repo;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Self-inject qua @Lazy để Spring proxy kích hoạt @Transactional(REQUIRES_NEW).
     * Nếu gọi this.saveLog() trực tiếp, AOP bị bypass và REQUIRES_NEW không có hiệu lực.
     */
    @Autowired
    @Lazy
    private PricePolicyActionLogService self;

    /** Lưu log trong transaction riêng — không bị rollback dù main transaction fail. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveLog(PricePolicyActionLog actionLog) {
        try {
            repo.save(actionLog);
        } catch (Exception e) {
            log.error("---> PricePolicyActionLogService.saveLog() failed: {}", e.getMessage(), e);
        }
    }

    /**
     * Wrap một Supplier, tự đo thời gian và ghi log SUCCESS hoặc ERROR.
     * Không có @Transactional — main transaction do caller quản lý.
     */
    public <H> PricePolicyActionLogRecord<H> logAction(
            RequestContext ctx,
            Long policyId,
            String policyCode,
            String actionType,
            String method,
            Supplier<H> supplier,
            boolean throwOnError
    ) {
        PricePolicyActionLog actionLog = PricePolicyActionLog.of(ctx, policyId, policyCode, actionType, method);
        Instant start = actionLog.getStartDate();

        H result = null;
        boolean success = false;

        try {
            result = supplier.get();
            success = true;
            actionLog.setMessageError(toJson(result));
            return new PricePolicyActionLogRecord<>(result, actionLog);

        } catch (Exception e) {
            actionLog.setState(ConditionConstants.LOG_STATE_ERROR);
            actionLog.setStatus(0);
            actionLog.setMessageError(e.getMessage());
            actionLog.setStackTrace(ExceptionUtils.getStackTrace(e));

            if (throwOnError) {
                if (e instanceof RuntimeException re) throw re;
                throw new RuntimeException(e);
            }

            return new PricePolicyActionLogRecord<>(null, actionLog);

        } finally {
            Instant end = Instant.now();
            actionLog.setEndDate(end);
            actionLog.setTimeSync((double) Duration.between(start, end).toMillis());
            actionLog.setModifiedDate(end);
            actionLog.setUpdateBy(ctx.getRequester() != null ? ctx.getRequester() : "system");

            if (success) {
                actionLog.setState(ConditionConstants.LOG_STATE_SUCCESS);
                actionLog.setStatus(1);
            }

            // Gọi qua self (Spring proxy) để REQUIRES_NEW thực sự tạo transaction mới
            self.saveLog(actionLog);
        }
    }

    /** Overload cho void action (Runnable). */
    public PricePolicyActionLogRecord<Void> logActionVoid(
            RequestContext ctx,
            Long policyId,
            String policyCode,
            String actionType,
            String method,
            Runnable runnable,
            boolean throwOnError
    ) {
        return logAction(ctx, policyId, policyCode, actionType, method,
                () -> { runnable.run(); return null; },
                throwOnError);
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "---> serialize error: " + e.getMessage();
        }
    }
}
