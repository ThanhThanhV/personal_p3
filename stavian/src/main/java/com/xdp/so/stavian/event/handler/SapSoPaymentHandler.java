package com.xdp.so.stavian.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.stavian.model.StaSoPaymentExt;
import com.xdp.so.stavian.repository.StaSoPaymentExtRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Consume SAP→CRM Payment batch event (BA spec v0.1-9 mục 23, CCC bán nội địa). Topic
 * {@code scm-so-service-sap-so-payment}. Upsert theo key (companyId, documentNumber).
 */
@Service
@Slf4j
public class SapSoPaymentHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-so-payment-upsert";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-so-payment: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        if (cid == null) {
            log.warn("sap-so-payment: missing companyId");
            return null;
        }
        Object itemsObj = record.getPayload().get("items");
        if (!(itemsObj instanceof List<?> items) || items.isEmpty()) {
            log.warn("sap-so-payment: empty items");
            return null;
        }

        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
        } catch (Exception ex) {
            log.error("sap-so-payment: tenant {}: {}", cid, ex.getMessage());
            publishAck(cid, 0, "FAILED", "TENANT_NOT_FOUND: " + ex.getMessage());
            return null;
        }

        StaSoPaymentExtRepo repo = StaticContextAccessor.getBean(StaSoPaymentExtRepo.class);
        Instant now = Instant.now();
        int upserted = 0;
        try {
            for (Object it : items) {
                if (!(it instanceof Map<?, ?> im)) continue;
                Map<String, Object> i = (Map<String, Object>) im;
                String docNo = str(i.get("documentNumber"));
                if (docNo == null) continue;

                StaSoPaymentExt entity = repo.findByCompanyIdAndDocumentNumberAndStatus(cid, docNo, 1)
                        .orElseGet(() -> StaSoPaymentExt.builder()
                                .id(SnowflakeId.getInstance().nextId())
                                .companyId(cid)
                                .status(1)
                                .createBy("sap-sync")
                                .createDate(now)
                                .documentNumber(docNo)
                                .build());
                apply(entity, i, now);
                repo.save(entity);
                upserted++;
            }
            log.info("sap-so-payment: upserted {} row(s) cid={}", upserted, cid);
            publishAck(cid, upserted, "SUCCESS", null);
        } catch (Exception ex) {
            log.error("sap-so-payment failed cid={}: {}", cid, ex.getMessage(), ex);
            publishAck(cid, upserted, "FAILED", ex.getMessage());
        }
        return null;
    }

    /** Publish ACK ngược lên topic {@code scm-so-service-sap-so-payment-acked} cho SI cập nhật sync_log. */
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
            req.setEvent("sap-so-payment-acked");
            StaticContextAccessor.getBean(EventPublish.class)
                    .publish("scm-so-service-sap-so-payment-acked", cid, req);
        } catch (Exception ex) {
            log.warn("sap-so-payment publishAck failed cid={} status={}: {}", cid, status, ex.getMessage());
        }
    }

    private void apply(StaSoPaymentExt e, Map<String, Object> i, Instant now) {
        e.setUpdateBy("sap-sync");
        e.setModifiedDate(now);
        e.setSapSyncedAt(now);
        e.setDocumentType(str(i.get("documentType")));
        e.setSalesOrder(str(i.get("salesOrder")));
        e.setSapSoItem(asInt(i.get("sapSoItem")));
        e.setProfitCenter(str(i.get("profitCenter")));
        e.setSalesOfficeCode(str(i.get("salesOfficeCode")));
        e.setSalesGroupCode(str(i.get("salesGroupCode")));
        e.setCustomerAccount(str(i.get("customerAccount")));
        e.setAccountNumber(str(i.get("accountNumber")));
        e.setSearchTerm2(str(i.get("searchTerm2")));
        e.setCustomerReference(str(i.get("customerReference")));
        e.setDocumentDate(asInstant(i.get("documentDate")));
        e.setPostingDate(asInstant(i.get("postingDate")));
        e.setBaselineDate(asInstant(i.get("baselineDate")));
        e.setPaymentDate(asInstant(i.get("paymentDate")));
        e.setNetDueDateOriginal(asInstant(i.get("netDueDateOriginal")));
        e.setPaymentTerm(str(i.get("paymentTerm")));
        e.setCurrency(str(i.get("currency")));
        e.setLocalCurrency(str(i.get("localCurrency")));
        e.setNetDueDateSymbol(str(i.get("netDueDateSymbol")));
        e.setDaysOverdue(asInt(i.get("daysOverdue")));
        e.setBaseAmountDocCurrency(asDecimal(i.get("baseAmountDocCurrency")));
        e.setBaseAmountLocalCurrency(asDecimal(i.get("baseAmountLocalCurrency")));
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
        // SAP có thể trả 3 format:
        //   ISO_INSTANT     "2022-08-03T00:00:00Z"       (chuẩn)
        //   ISO_LOCAL_DATE  "2022-08-03"                 (SAP date-only fields VD POSTING_DATE)
        //   ISO_DATE_TIME   "2022-08-03T10:30:00"        (không có Z)
        try { return Instant.parse(s); } catch (Exception ignore) { /* thử format khác */ }
        try {
            return java.time.LocalDate.parse(s).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        } catch (Exception ignore) { /* thử format khác */ }
        try {
            return java.time.LocalDateTime.parse(s).atZone(java.time.ZoneOffset.UTC).toInstant();
        } catch (Exception ignore) {
            return null;
        }
    }
}
