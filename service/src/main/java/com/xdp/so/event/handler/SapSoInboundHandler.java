package com.xdp.so.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.model.SoHeader;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.service.SoHeaderService;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Consume SAP→CRM realtime SO event (Ticket #19 chiều ngược).
 * Topic: {@code scm-so-service-sap-so-inbound}.
 *
 * <p>Hợp đồng với producer (sap-integration-service): publish event "sap-so-upsert" với payload
 * {@link SoHeaderDTO} (đã clean code→id qua REST CORE MDM). Listener KHÔNG có business SAP-specific —
 * chỉ dispatch sang {@link SoHeaderService#create}/{@link SoHeaderService#update}.
 *
 * <p>Upsert key: tìm theo {@code sapSoDoc} trước → fallback {@code code} → create nếu không có.
 */
@Service
@Slf4j
public class SapSoInboundHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-so-upsert";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-so-upsert: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        if (cid == null) {
            log.warn("sap-so-upsert: missing companyId");
            return null;
        }
        Map<String, Object> p = record.getPayload();
        SoHeaderDTO dto;
        try {
            dto = JsonObject.mapFrom(p.get("soDto") != null ? p.get("soDto") : p).mapTo(SoHeaderDTO.class);
        } catch (Exception ex) {
            log.error("sap-so-upsert: payload không hợp lệ {}: {}", p, ex.getMessage());
            return null;
        }
        if (StringUtils.isEmpty(dto.getCode()) && StringUtils.isEmpty(dto.getSapSoDoc())) {
            log.warn("sap-so-upsert: missing code + sapSoDoc, skip");
            return null;
        }
        // SAP-source defaults — SAP không gửi các field require của CRM validator.
        if (StringUtils.isEmpty(dto.getTransCode())) dto.setTransCode("SO");
        if (StringUtils.isEmpty(dto.getSalesStyle())) dto.setSalesStyle("DOMESTIC");
        if (dto.getExchangeRate() == null) dto.setExchangeRate(1.0);
        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
            SoHeaderService service = StaticContextAccessor.getBean(SoHeaderService.class);
            SoHeaderRepo repo = StaticContextAccessor.getBean(SoHeaderRepo.class);
            RequestContext ctx = RequestContext.of(cid, "sap-sync");
            Optional<SoHeader> existing = Optional.empty();
            if (StringUtils.isNotEmpty(dto.getSapSoDoc())) {
                // TODO: thêm finder findByCompanyIdAndSapSoDoc nếu cần
                existing = repo.findByCompanyIdAndCode(cid, dto.getSapSoDoc());
            }
            if (existing.isEmpty() && StringUtils.isNotEmpty(dto.getCode())) {
                existing = repo.findByCompanyIdAndCode(cid, dto.getCode());
            }
            if (existing.isPresent()) {
                service.update(ctx, existing.get().getId(), dto);
                log.info("sap-so-upsert UPDATE cid={} id={} sap_so={}", cid, existing.get().getId(), dto.getSapSoDoc());
            } else {
                service.create(ctx, dto);
                log.info("sap-so-upsert CREATE cid={} code={} sap_so={}", cid, dto.getCode(), dto.getSapSoDoc());
            }
        } catch (Exception ex) {
            log.error("sap-so-upsert failed: {}", ex.getMessage(), ex);
        }
        return null;
    }
}
