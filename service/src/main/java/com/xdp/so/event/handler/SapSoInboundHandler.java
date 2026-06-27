package com.xdp.so.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.service.SoHeaderService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.lib.utils.SnowflakeId;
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
            SoHeader savedHeader;
            if (existing.isPresent()) {
                savedHeader = service.update(ctx, existing.get().getId(), dto);
                log.info("sap-so-upsert UPDATE cid={} id={} sap_so={}", cid, existing.get().getId(), dto.getSapSoDoc());
            } else {
                savedHeader = service.create(ctx, dto);
                log.info("sap-so-upsert CREATE cid={} code={} sap_so={}", cid, dto.getCode(), dto.getSapSoDoc());
            }
            // Persist items từ SAP — bypass createV2/processor vì SAP-source không qua price/discount rule
            persistItems(ctx, savedHeader, p);
        } catch (Exception ex) {
            log.error("sap-so-upsert failed: {}", ex.getMessage(), ex);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void persistItems(RequestContext ctx, SoHeader header, Map<String, Object> payload) {
        Object soDtoObj = payload.get("soDto");
        if (!(soDtoObj instanceof Map<?, ?> soDtoMap)) return;
        Object itemsObj = ((Map<String, Object>) soDtoMap).get("items");
        if (!(itemsObj instanceof java.util.List<?> items) || items.isEmpty()) return;

        SoTransactionRepo repo = StaticContextAccessor.getBean(SoTransactionRepo.class);
        jakarta.persistence.EntityManager em =
                StaticContextAccessor.getBean(jakarta.persistence.EntityManager.class);
        org.springframework.transaction.PlatformTransactionManager txMgr =
                StaticContextAccessor.getBean(org.springframework.transaction.PlatformTransactionManager.class);
        org.springframework.transaction.support.TransactionTemplate tx =
                new org.springframework.transaction.support.TransactionTemplate(txMgr);
        java.time.Instant now = ctx.getRequestTime();

        // Resolve itemId từ itemCode — query thẳng scm_inv_service.item (cùng nspace DB) thay vì
        // ItemClient REST (URL chỉ set khi có active profile dev/qas/prod, pod default profile thì rỗng).
        java.util.Set<String> codes = new java.util.HashSet<>();
        for (Object it : items) {
            if (it instanceof Map<?, ?> im) {
                String c = str((Map<String, Object>) im, "itemCode");
                if (StringUtils.isNotEmpty(c)) codes.add(c);
            }
        }
        java.util.Map<String, Object[]> itemMap = new java.util.HashMap<>();
        if (!codes.isEmpty()) {
            @SuppressWarnings("unchecked")
            java.util.List<Object[]> rows = em.createNativeQuery(
                    "SELECT id, code, name FROM scm_inv_service.item WHERE company_id = :cid AND code IN (:codes) AND status = 1")
                    .setParameter("cid", ctx.getCompanyId())
                    .setParameter("codes", codes)
                    .getResultList();
            for (Object[] r : rows) itemMap.put(String.valueOf(r[1]), r);
        }

        // @Transactional on private method bị Spring AOP bypass (proxy-based) → dùng TransactionTemplate.
        tx.executeWithoutResult(status -> {
            repo.findByCompanyIdAndHeaderId(ctx.getCompanyId(), header.getId())
                    .forEach(t -> { t.setStatus(0); repo.save(t); });
            for (Object it : items) {
                if (!(it instanceof Map<?, ?> im)) continue;
                Map<String, Object> i = (Map<String, Object>) im;
                String itemCode = str(i, "itemCode");
                Object[] item = itemCode != null ? itemMap.get(itemCode) : null;
                if (item == null) {
                    log.warn("sap-so-upsert: item code={} không tồn tại MDM, skip line", itemCode);
                    continue;
                }
                SoTransaction t = SoTransaction.builder()
                        .id(SnowflakeId.getInstance().nextId())
                        .companyId(ctx.getCompanyId())
                        .createBy(ctx.getRequester())
                        .createDate(now)
                        .updateBy(ctx.getRequester())
                        .modifiedDate(now)
                        .status(ApplicationConstants.ENTITY_ACTIVE)
                        .headerId(header.getId())
                        .headerCode(header.getCode())
                        .itemId(((Number) item[0]).longValue())
                        .itemCode(String.valueOf(item[1]))
                        .itemName(item[2] != null ? String.valueOf(item[2]) : null)
                        .quantity(asDouble(i.get("quantity")))
                        .unit(str(i, "unit"))
                        .poItem(str(i, "poItem"))
                        .pol(str(i, "pol"))
                        .pod(str(i, "pod"))
                        .firstDeliveryDate(parseYmd(str(i, "firstDeliveryDate")))
                        .lastDeliveryDate(parseYmd(str(i, "lastDeliveryDate")))
                        .latestShippingDate(parseYmd(str(i, "latestShippingDate")))
                        .build();
                repo.save(t);
            }
        });
        log.info("sap-so-upsert persisted {} item(s) for soId={}", items.size(), header.getId());
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    private static Double asDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(v.toString()); } catch (NumberFormatException e) { return null; }
    }

    private static java.time.Instant parseYmd(String s) {
        if (s == null || s.length() < 8) return null;
        try {
            return java.time.LocalDate.parse(s, java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                    .atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        } catch (Exception e) { return null; }
    }
}
