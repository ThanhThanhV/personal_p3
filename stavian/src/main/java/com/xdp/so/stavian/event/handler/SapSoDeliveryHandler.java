package com.xdp.so.stavian.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.stavian.model.StaSoDeliveryExt;
import com.xdp.so.stavian.repository.StaSoDeliveryExtRepo;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Consume SAP→CRM Delivery batch event (BA spec v0.1-9 mục 22). Topic
 * {@code scm-so-service-sap-so-delivery}. Payload: {items:[{sapSoDoc, sapSoItem, ...36 fields}]}.
 * Upsert theo key (companyId, sapSoDoc, sapSoItem).
 */
@Service
@Slf4j
public class SapSoDeliveryHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-so-delivery-upsert";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-so-delivery: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        if (cid == null) {
            log.warn("sap-so-delivery: missing companyId");
            return null;
        }
        Object itemsObj = record.getPayload().get("items");
        if (!(itemsObj instanceof List<?> items) || items.isEmpty()) {
            log.warn("sap-so-delivery: empty items");
            return null;
        }

        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
        } catch (Exception ex) {
            log.error("sap-so-delivery: tenant {} không tồn tại: {}", cid, ex.getMessage());
            publishAck(cid, 0, "FAILED", "TENANT_NOT_FOUND: " + ex.getMessage());
            return null;
        }

        StaSoDeliveryExtRepo repo = StaticContextAccessor.getBean(StaSoDeliveryExtRepo.class);
        Instant now = Instant.now();
        int upserted = 0;
        try {
            for (Object it : items) {
                if (!(it instanceof Map<?, ?> im)) continue;
                Map<String, Object> i = (Map<String, Object>) im;
                String sapSoDoc = str(i.get("sapSoDoc"));
                Integer sapSoItem = asInt(i.get("sapSoItem"));
                if (sapSoDoc == null) continue;

                StaSoDeliveryExt entity = repo.findByCompanyIdAndSapSoDocAndSapSoItemAndStatus(cid, sapSoDoc, sapSoItem, 1)
                        .orElseGet(() -> {
                            StaSoDeliveryExt d = StaSoDeliveryExt.builder()
                                    .id(SnowflakeId.getInstance().nextId())
                                    .companyId(cid)
                                    .status(1)
                                    .createBy("sap-sync")
                                    .createDate(now)
                                    .sapSoDoc(sapSoDoc)
                                    .sapSoItem(sapSoItem)
                                    .build();
                            return d;
                        });
                apply(entity, i, now);
                repo.save(entity);
                upserted++;
            }
            log.info("sap-so-delivery: upserted {} row(s) cid={}", upserted, cid);
            publishAck(cid, upserted, "SUCCESS", null);
        } catch (Exception ex) {
            log.error("sap-so-delivery failed cid={}: {}", cid, ex.getMessage(), ex);
            publishAck(cid, upserted, "FAILED", ex.getMessage());
        }
        return null;
    }

    /** Publish ACK ngược lên topic {@code scm-so-service-sap-so-delivery-acked} cho SI cập nhật sync_log. */
    private void publishAck(Long cid, int upsertedCount, String status, String detail) {
        if (cid == null) return;
        try {
            EventRequest<HashMap<String, Object>> req = new EventRequest<>();
            HashMap<String, Object> payload = new HashMap<>();
            payload.put("upsertedCount", upsertedCount);
            payload.put("status", status);
            payload.put("detail", detail);
            req.setPayload(payload);
            req.setCompanyId(cid);
            req.setEvent("sap-so-delivery-acked");
            StaticContextAccessor.getBean(EventPublish.class)
                    .publish("scm-so-service-sap-so-delivery-acked", cid, req);
        } catch (Exception ex) {
            log.warn("sap-so-delivery publishAck failed cid={} status={}: {}", cid, status, ex.getMessage());
        }
    }

    private void apply(StaSoDeliveryExt e, Map<String, Object> i, Instant now) {
        e.setUpdateBy("sap-sync");
        e.setModifiedDate(now);
        e.setSapSyncedAt(now);
        e.setOrderQuantity(asDecimal(i.get("orderQuantity")));
        e.setOpenQuantity(asDecimal(i.get("openQuantity")));
        e.setDoPgiQuantity(asDecimal(i.get("doPgiQuantity")));
        e.setDoNotPgiQuantity(asDecimal(i.get("doNotPgiQuantity")));
        e.setContractDate(asInstant(i.get("contractDate")));
        e.setContractNo(str(i.get("contractNo")));
        e.setPaymentStatus(str(i.get("paymentStatus")));
        e.setDownPaymentAmount(asDecimal(i.get("downPaymentAmount")));
        e.setBalanceAmount(asDecimal(i.get("balanceAmount")));
        e.setDepositAmount(asDecimal(i.get("depositAmount")));
        e.setDepositDueDate(asInstant(i.get("depositDueDate")));
        e.setDepositDate(asInstant(i.get("depositDate")));
        e.setBalanceDueDate(asInstant(i.get("balanceDueDate")));
        e.setBalanceDate(asInstant(i.get("balanceDate")));
        e.setLcDate(asInstant(i.get("lcDate")));
        e.setLcOpenDueDate(asInstant(i.get("lcOpenDueDate")));
        e.setLateOfBalance(asInt(i.get("lateOfBalance")));
        e.setLateOfDeposit(asInt(i.get("lateOfDeposit")));
        e.setLateOfOpeningLc(asInt(i.get("lateOfOpeningLc")));
        e.setBlDate(asInstant(i.get("blDate")));
        e.setAta(asInstant(i.get("ata")));
        e.setAtd(asInstant(i.get("atd")));
        e.setEta(asInstant(i.get("eta")));
        e.setEta01(asInstant(i.get("eta01")));
        e.setEta02(asInstant(i.get("eta02")));
        e.setEta03(asInstant(i.get("eta03")));
        e.setEta04(asInstant(i.get("eta04")));
        e.setEta05(asInstant(i.get("eta05")));
        e.setEtd(asInstant(i.get("etd")));
        e.setEtd01(asInstant(i.get("etd01")));
        e.setEtd02(asInstant(i.get("etd02")));
        e.setEtd03(asInstant(i.get("etd03")));
        e.setEtd04(asInstant(i.get("etd04")));
        e.setEtd05(asInstant(i.get("etd05")));
    }

    private static String str(Object v) { return v == null ? null : String.valueOf(v); }

    private static Integer asInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(v).trim()); } catch (NumberFormatException e) { return null; }
    }

    private static java.math.BigDecimal asDecimal(Object v) {
        if (v == null) return null;
        try { return new java.math.BigDecimal(String.valueOf(v)); } catch (NumberFormatException e) { return null; }
    }

    private static Instant asInstant(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty() || "0000-00-00".equals(s)) return null;
        // SAP có thể trả 3 format: ISO_INSTANT, ISO_LOCAL_DATE (2022-08-03), ISO_LOCAL_DATE_TIME.
        try { return Instant.parse(s); } catch (Exception ignore) { /* try next */ }
        try {
            return java.time.LocalDate.parse(s).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        } catch (Exception ignore) { /* try next */ }
        try {
            return java.time.LocalDateTime.parse(s).atZone(java.time.ZoneOffset.UTC).toInstant();
        } catch (Exception ignore) {
            return null;
        }
    }
}
