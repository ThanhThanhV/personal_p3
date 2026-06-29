package com.xdp.so.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.SoTransactionRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Consume SAP SO status update event (BA spec mục 21). Topic {@code scm-so-service-sap-so-status}.
 *
 * <p>Payload: {@code {items: [{sapSoDoc, soItem, status, statusText}]}}.
 * Update {@code so_transaction.sap_status} theo cặp (sapSoDoc, soItem). Match item by line code suffix
 * vì so_transaction.code format {@code <headerCode>-<seq>} — so_item từ SAP là number, parse to int seq.
 */
@Service
@Slf4j
public class SapSoStatusHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-so-status-update";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-so-status: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        if (cid == null) {
            log.warn("sap-so-status: missing companyId");
            return null;
        }
        Object itemsObj = record.getPayload().get("items");
        if (!(itemsObj instanceof List<?> items) || items.isEmpty()) {
            log.warn("sap-so-status: empty items");
            return null;
        }

        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
        } catch (Exception ex) {
            log.error("sap-so-status: tenant {} không tồn tại, skip: {}", cid, ex.getMessage());
            return null;
        }
        SoTransactionRepo repo = StaticContextAccessor.getBean(SoTransactionRepo.class);
        TransactionTemplate tx = new TransactionTemplate(
                StaticContextAccessor.getBean(PlatformTransactionManager.class));

        int[] updated = {0};
        tx.executeWithoutResult(status -> {
            Instant now = Instant.now();
            for (Object it : items) {
                if (!(it instanceof Map<?, ?> im)) continue;
                Map<String, Object> i = (Map<String, Object>) im;
                String sapSoDoc = str(i, "sapSoDoc");
                Integer soItem = asInt(i.get("soItem"));
                String stCode = str(i, "status");
                if (sapSoDoc == null || soItem == null) continue;

                // Match qua header.sap_so_doc + line code seq (so_transaction.code = headerCode-NNN)
                List<SoTransaction> matches = repo.findBySapStatusKey(cid, sapSoDoc, soItem);
                for (SoTransaction t : matches) {
                    t.setSapStatus(stCode);
                    t.setSapStatusText(str(i, "statusText"));
                    t.setSapStatusSyncedAt(now);
                    repo.save(t);
                    updated[0]++;
                }
            }
        });
        log.info("sap-so-status: updated {} item(s) cid={}", updated[0], cid);
        return null;
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    private static Integer asInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(v.toString()); } catch (NumberFormatException e) { return null; }
    }
}
