package com.xdp.so.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.client.ItemClient;
import com.xdp.scm_inv.sdk.client.SiteClient;
import com.xdp.scm_inv.sdk.client.WarehouseClient;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.SoHeaderService;
import com.xdp.so.utils.ApplicationConstants;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Consume SAP→CRM realtime SO event (Ticket #19).
 * Topic: {@code scm-so-service-sap-so-inbound}, event type {@code sap-so-upsert}.
 *
 * <p>Upsert key: {@code sapSoDoc} → fallback {@code code} → create. Items được wipe + re-insert
 * thay vì merge (SAP là source of truth cho item list).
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
        Map<String, Object> payload = record.getPayload();
        SoHeaderDTO dto;
        try {
            Object soDto = payload.get("soDto") != null ? payload.get("soDto") : payload;
            dto = JsonObject.mapFrom(soDto).mapTo(SoHeaderDTO.class);
        } catch (Exception ex) {
            log.error("sap-so-upsert: payload không hợp lệ {}: {}", payload, ex.getMessage());
            return null;
        }
        if (StringUtils.isEmpty(dto.getCode()) && StringUtils.isEmpty(dto.getSapSoDoc())) {
            log.warn("sap-so-upsert: missing code + sapSoDoc, skip");
            return null;
        }
        // SAP-source defaults — SAP không gửi các field bắt buộc của CRM validator.
        if (StringUtils.isEmpty(dto.getTransCode())) dto.setTransCode("SO");
        if (StringUtils.isEmpty(dto.getSalesStyle())) dto.setSalesStyle("DOMESTIC");
        if (dto.getExchangeRate() == null) dto.setExchangeRate(BigDecimal.ONE);

        String sapSoDoc = dto.getSapSoDoc();
        String soCode = dto.getCode();
        Long soId = null;
        String action = null;
        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
            SoHeaderService service = StaticContextAccessor.getBean(SoHeaderService.class);
            SoHeaderRepo repo = StaticContextAccessor.getBean(SoHeaderRepo.class);
            RequestContext ctx = RequestContext.of(cid, "sap-sync");

            Optional<SoHeader> existing = findExisting(repo, cid, dto);
            SoHeader savedHeader = existing.isPresent()
                    ? service.update(ctx, existing.get().getId(), dto)
                    : service.create(ctx, dto);
            soId = savedHeader.getId();
            soCode = savedHeader.getCode();
            action = existing.isPresent() ? "UPDATE" : "CREATE";
            log.info("sap-so-upsert {} cid={} soId={} code={} sap_so={}",
                    action, cid, soId, soCode, sapSoDoc);

            persistItems(ctx, savedHeader, payload);
            publishAck(cid, soId, sapSoDoc, soCode, "SUCCESS", action);
        } catch (Exception ex) {
            log.error("sap-so-upsert failed: {}", ex.getMessage(), ex);
            publishAck(cid, soId, sapSoDoc, soCode, "FAILED", ex.getMessage());
        }
        return null;
    }

    /** Publish ACK ngược lên topic {@code scm-so-service-sap-so-inbound-acked} cho SI cập nhật sync_log. */
    private void publishAck(Long cid, Long soId, String sapSoDoc, String soCode,
                            String status, String detail) {
        if (cid == null) return;
        try {
            EventRequest<HashMap<String, Object>> req = new EventRequest<>();
            HashMap<String, Object> payload = new HashMap<>();
            payload.put("soId", soId);
            payload.put("sapSoDoc", sapSoDoc);
            payload.put("code", soCode);
            payload.put("status", status);
            payload.put("detail", detail);
            req.setPayload(payload);
            req.setCompanyId(cid);
            req.setEvent("sap-so-inbound-acked");
            StaticContextAccessor.getBean(EventPublish.class)
                    .publish("scm-so-service-sap-so-inbound-acked", cid, req);
        } catch (Exception ex) {
            log.warn("sap-so-upsert publishAck failed cid={} status={}: {}", cid, status, ex.getMessage());
        }
    }

    private Optional<SoHeader> findExisting(SoHeaderRepo repo, Long cid, SoHeaderDTO dto) {
        // TODO: thêm finder findByCompanyIdAndSapSoDoc khi cần phân biệt sapSoDoc và code namespace
        if (StringUtils.isNotEmpty(dto.getSapSoDoc())) {
            Optional<SoHeader> bySap = repo.findByCompanyIdAndCode(cid, dto.getSapSoDoc());
            if (bySap.isPresent()) return bySap;
        }
        if (StringUtils.isNotEmpty(dto.getCode())) {
            return repo.findByCompanyIdAndCode(cid, dto.getCode());
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private void persistItems(RequestContext ctx, SoHeader header, Map<String, Object> payload) {
        Object soDtoObj = payload.get("soDto");
        if (!(soDtoObj instanceof Map<?, ?> soDtoMap)) return;
        Object itemsObj = ((Map<String, Object>) soDtoMap).get("items");
        if (!(itemsObj instanceof List<?> items) || items.isEmpty()) return;

        SoTransactionRepo repo = StaticContextAccessor.getBean(SoTransactionRepo.class);
        ItemClient itemClient = StaticContextAccessor.getBean(ItemClient.class);
        SiteClient siteClient = StaticContextAccessor.getBean(SiteClient.class);
        WarehouseClient warehouseClient = StaticContextAccessor.getBean(WarehouseClient.class);
        TransactionTemplate tx = new TransactionTemplate(
                StaticContextAccessor.getBean(PlatformTransactionManager.class));

        Map<String, ItemDTO> itemMap = lookupByCodes(items, "itemCode",
                codes -> itemClient.getMapByCodes(ctx, codes));
        Map<String, SiteDTO> siteMap = lookupByCodes(items, "plantCode",
                codes -> siteClient.getMapByCodes(ctx, codes));
        Map<String, WarehouseDTO> warehouseMap = lookupByCodes(items, "warehouseCode",
                codes -> warehouseClient.getMapByCodes(ctx, codes));

        // @Transactional trên private method bị Spring AOP proxy bypass → dùng TransactionTemplate.
        int[] persisted = {0};
        tx.executeWithoutResult(status -> {
            try (Stream<SoTransaction> stream = repo.findByCompanyIdAndHeaderId(ctx.getCompanyId(), header.getId())) {
                stream.forEach(t -> {
                    t.setStatus(0);
                    repo.save(t);
                });
            }
            int seq = 0;
            for (Object it : items) {
                if (!(it instanceof Map<?, ?> im)) continue;
                Map<String, Object> i = (Map<String, Object>) im;
                ItemDTO item = itemMap.get(str(i, "itemCode"));
                if (item == null) {
                    log.warn("sap-so-upsert: item code={} không tồn tại MDM, skip", str(i, "itemCode"));
                    continue;
                }
                SiteDTO site = siteMap.get(str(i, "plantCode"));
                WarehouseDTO warehouse = warehouseMap.get(str(i, "warehouseCode"));
                if (site == null || warehouse == null) {
                    log.warn("sap-so-upsert: missing site/warehouse cho item code={} (plant={}, sloc={}), skip",
                            str(i, "itemCode"), str(i, "plantCode"), str(i, "warehouseCode"));
                    continue;
                }
                repo.save(buildTransaction(ctx, header, item, site, warehouse, i, ++seq));
                persisted[0]++;
            }
        });
        log.info("sap-so-upsert persisted {}/{} item(s) for soId={}", persisted[0], items.size(), header.getId());
    }

    @SuppressWarnings("unchecked")
    private <T> Map<String, T> lookupByCodes(List<?> items, String field,
                                             java.util.function.Function<Set<String>, Map<String, T>> fetcher) {
        Set<String> codes = new HashSet<>();
        for (Object it : items) {
            if (it instanceof Map<?, ?> im) {
                String code = str((Map<String, Object>) im, field);
                if (StringUtils.isNotEmpty(code)) codes.add(code);
            }
        }
        return codes.isEmpty() ? Collections.emptyMap() : fetcher.apply(codes);
    }

    private SoTransaction buildTransaction(RequestContext ctx, SoHeader header, ItemDTO item,
                                           SiteDTO site, WarehouseDTO warehouse,
                                           Map<String, Object> i, int seq) {
        Instant now = ctx.getRequestTime();
        String unit = StringUtils.firstNonEmpty(str(i, "unit"), item.getUnit());
        return SoTransaction.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(ctx.getCompanyId())
                .createBy(ctx.getRequester())
                .createDate(now)
                .updateBy(ctx.getRequester())
                .modifiedDate(now)
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .code(header.getCode() + "-" + String.format("%03d", seq))
                .headerId(header.getId())
                .headerCode(header.getCode())
                .itemId(item.getId())
                .itemName(item.getName())
                .siteId(site.getId())
                .warehouseId(warehouse.getId())
                .quantity(asBigDecimal(i.get("quantity")))
                .unit(unit)
                .poItem(str(i, "poItem"))
                .pol(str(i, "pol"))
                .pod(str(i, "pod"))
                .firstDeliveryDate(parseYmd(str(i, "firstDeliveryDate")))
                .lastDeliveryDate(parseYmd(str(i, "lastDeliveryDate")))
                .latestShippingDate(parseYmd(str(i, "latestShippingDate")))
                .build();
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    private static Double asDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal asBigDecimal(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof BigDecimal bd) {
            return bd;
        }
        if (v instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        try {
            return new BigDecimal(v.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Instant parseYmd(String s) {
        if (s == null || s.length() < 8) return null;
        try {
            return LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE)
                    .atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (Exception e) {
            return null;
        }
    }
}
