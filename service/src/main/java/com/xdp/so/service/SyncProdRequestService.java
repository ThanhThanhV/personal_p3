package com.xdp.so.service;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_so.sdk.dto.ProdRequestDTO;
import com.xdp.so.model.LogSyncData;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.StringUtils;
import com.xdp.so.utils.ValidateUtils;
import io.vertx.core.json.JsonObject;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SyncProdRequestService {

    final SoTransactionRepo soTransactionRepo;

    private LogSyncDataService getLogSyncDataService() {
        return StaticContextAccessor.getBean(LogSyncDataService.class);
    }

    @Transactional
    public Map<String, Object> processSyncWithSO(EventRequest<Map<String, Object>> record) {
        JsonObject payload = parsePayload(record);
        JsonObject data = payload.getJsonObject("data");
        RequestContext context = RequestContext.of(record.getCompanyId(), "system");
        return processSyncWithSO(context, data);
    }

    @Transactional
    public Map<String, Object> processSyncWithSO(RequestContext context, JsonObject object) {
        Instant start = Instant.now();
        Map<String, Object> result = new HashMap<>();

        if (ObjectUtils.isEmpty(object)) {
            ValidateUtils.addMessage(result, ApplicationConstants.ValidationCode.request_invalid.getMsg());
            return result;
        }

        buildRequestContext(context, object);

        ProdRequestDTO prodRequestDTO = object.mapTo(ProdRequestDTO.class);

        String method = String.format(
                "SyncProdRequestService.processSyncWithSO [SO=%s-%s]",
                prodRequestDTO.getSoHeaderCode(),
                prodRequestDTO.getSoTransCode()
        );

        LogSyncData logSyncData = LogSyncData.of(
                context,
                prodRequestDTO.getProdRequestCode(),
                method,
                "PROD_REQUEST_WITH_SO",
                ApplicationConstants.LogSyncDataStatus.INIT.name()
        );

        try {
            // Xu ly nghiep vu
            SoTransaction soTransaction = soTransactionRepo
                    .getSoTransaction(
                            context.getCompanyId(),
                            prodRequestDTO.getSoHeaderCode(),
                            prodRequestDTO.getSoTransCode()
                    )
                    .orElseThrow(() -> new EntityNotFoundException(SoTransaction.class, prodRequestDTO.getSoTransCode()));

            Map<String, Object> soData = soTransaction.getData();
            if (ObjectUtils.isEmpty(soData)) {
                soData = new HashMap<>();
                soTransaction.setData(soData);
            }

            prodRequestDTO.setSync(true);
            soData.put("prodRequest", JsonObject.mapFrom(prodRequestDTO));

            soTransactionRepo.save(soTransaction);

            logSyncData.setState(ApplicationConstants.LogSyncDataStatus.SUCCESS.name());
        } catch (Exception e) {
            log.error("---> SyncProdRequestService.processSyncWithSO() ---> Sync PROD_REQUEST with SO failed: ", e);
            ValidateUtils.addMessage(result, e.getMessage());
            logSyncData.setState(ApplicationConstants.LogSyncDataStatus.ERROR.name());
            logSyncData.setMessageError(e.getMessage());
            logSyncData.setStackTrace(ExceptionUtils.getStackTrace(e));
        } finally {
            completeLog(logSyncData, context, start);
            getLogSyncDataService().saveLog(logSyncData);
        }

        return result;
    }

    private JsonObject parsePayload(EventRequest<?> record) {
        try {
            return new JsonObject(String.valueOf(record.getPayload()));
        } catch (Exception e) {
            throw new BusinessException("4953", "Invalid payload format", e);
        }
    }

    private void buildRequestContext(RequestContext context, JsonObject data) {
        Long companyId = data.getLong("companyId");
        if (companyId != null) {
            context.setCompanyId(companyId);
        }

        String requester = data.getString("updateBy");
        if (StringUtils.isNotBlank(requester)) {
            context.setRequester(requester);
        }
    }

    private void completeLog(LogSyncData log, RequestContext context, Instant start) {
        Instant end = Instant.now();
        log.setEndDate(end);

        // Tinh thoi gian dong bo bang giay (Co phan thap phan)
        double timeSyncSeconds = Duration.between(start, end).toMillis() / 1000.0;
        log.setTimeSync(timeSyncSeconds);

        log.setModifiedDate(end);
        log.setUpdateBy(context.getRequester());
    }

}
