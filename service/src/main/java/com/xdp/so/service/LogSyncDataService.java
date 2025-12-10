package com.xdp.so.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.LogSyncDataRecord;
import com.xdp.so.model.LogSyncData;
import com.xdp.so.repository.LogSyncDataRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.LogSyncDataStatus;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LogSyncDataService {

    final ApplicationContext applicationContext;
    final LogSyncDataRepo logSyncDataRepo;
    final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveLog(LogSyncData log) {
        logSyncDataRepo.save(log);
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            noRollbackFor = Exception.class
    )
    public <H> LogSyncDataRecord<H> logProcess(RequestContext context,
                                               String code,
                                               String method,
                                               String type,
                                               Supplier<H> supplier,
                                               boolean throwOnError) {

        Date start = new Date();
        LogSyncData logSyncData = LogSyncData.of(context, code, method, type, LogSyncDataStatus.INIT.name());

        H result = null;
        boolean hasError = false;

        try {
            result = supplier.get();

            if (result != null) {
                try {
                    logSyncData.setMessageError(objectMapper.writeValueAsString(result));
                } catch (Exception e) {
                    logSyncData.setMessageError("---> Serialize error: " + e.getMessage());
                }
            }

        } catch (Exception e) {
            hasError = true;
            logSyncData.setStatus(ApplicationConstants.ENTITY_INACTIVE);
            logSyncData.setState(LogSyncDataStatus.ERROR.name());
            logSyncData.setMessageError(e.getMessage());
            logSyncData.setStackTrace(ExceptionUtils.getStackTrace(e));

            if (throwOnError) throw e;
        } finally {
            Date end = new Date();
            logSyncData.setEndDate(end);
            logSyncData.setTimeSync((end.getTime() - start.getTime()) / 1000.0);
            logSyncData.setModifiedDate(end);
            logSyncData.setUpdateBy(context.getRequester());

            if (!hasError) {
                logSyncData.setState(LogSyncDataStatus.SUCCESS.name());
            }

            applicationContext.getBean(LogSyncDataService.class).saveLog(logSyncData);
        }

        return new LogSyncDataRecord<>(result, logSyncData);
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            noRollbackFor = Exception.class
    )
    public LogSyncDataRecord<Void> logProcessVoid(RequestContext context,
                                                  String code,
                                                  String method,
                                                  String type,
                                                  Runnable runnable,
                                                  boolean throwOnError) {
        return logProcess(context, code, method, type, () -> {
            runnable.run();
            return null;
        }, throwOnError);
    }

}
