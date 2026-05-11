package com.xdp.so.service.support;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.md.sdk.MdServiceShare;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.intergration.MasterDataService;
import com.xdp.so.utils.ApplicationConstants;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SupportService {

    @Value("${nspace.service.application:scm-so-service}")
    public String application;

    final MdServiceShare mdServiceShare;
    final MasterDataService masterDataService;

    public void checkIsOpenPeriod(RequestContext context, ApplicationConstants.MODULE_ID moduleId, Instant checkDate) {
        masterDataService.checkPeriodIsOpen(context, ApplicationConstants.MODULE_ID.ALL.name(), checkDate, true);
        masterDataService.checkPeriodIsOpen(context, moduleId.name(), checkDate, true);
    }

    public String generateCode(RequestContext context, ApplicationConstants.EntityType entityType) {
        return generateCode(context, entityType, null);
    }

    public String generateCode(RequestContext context, ApplicationConstants.EntityType entityType, Map<String, Object> dataReplace) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("application", this.application);
        payload.put("refType", "autoCode");
        payload.put("refId", entityType.getValue());

        if (MapUtils.isNotEmpty(dataReplace)) {
            payload.put("dataReplace", dataReplace);
        }

        try {
            String code = mdServiceShare.genCodeByRef(context.getCompanyId(), context.getRequester(), payload, true);
            if (StringUtils.isBlank(code)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.not_found_config_generate_code);
            }
            return code;
        } catch (Exception e) {
            log.error("---> SupportService.generateCode() ---> Error generating code for entityType [{}]: {}", entityType, e.getMessage(), e);
            throw new BusinessException(
                    ApplicationConstants.ValidationCode.data_error_when_call_service,
                    "[MD-Service]",
                    e.getMessage()
            );
        }
    }

}
