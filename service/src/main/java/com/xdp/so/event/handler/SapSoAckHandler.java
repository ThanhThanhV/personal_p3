package com.xdp.so.event.handler;

import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Consume ACK event từ sap-integration-service sau khi SAP CREATE_SALES_ORDER trả response (Ticket #19).
 * Topic: {@code scm-so-service-sap-so-acked}.
 *
 * <p>Payload: {@code {accountId/soId, sapSoDoc, status, errorMessage?}}.
 *
 * <p>Update {@code so_header.sap_so_doc} chỉ khi status=SUCCESS. Lỗi log + để admin xử lý qua UI tracker.
 */
@Service
@Slf4j
public class SapSoAckHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-so-acked";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-so-acked: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        Map<String, Object> p = record.getPayload();
        Long soId = toLong(p.get("soId"));
        String status = String.valueOf(p.get("status"));
        String sapSoDoc = p.get("sapSoDoc") == null ? null : String.valueOf(p.get("sapSoDoc"));
        if (cid == null || soId == null) {
            log.warn("sap-so-acked: missing cid/soId, skip");
            return null;
        }
        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
            if (!"SUCCESS".equals(status)) {
                log.warn("sap-so-acked FAILED cid={} soId={} error={}", cid, soId, p.get("errorMessage"));
                return null;
            }
            var repo = StaticContextAccessor.getBean(SoHeaderRepo.class);
            Optional<com.xdp.so.model.SoHeader> opt = repo.findByCompanyIdAndId(cid, soId);
            if (opt.isEmpty()) {
                log.warn("sap-so-acked: so_header không tồn tại cid={} soId={}", cid, soId);
                return null;
            }
            var entity = opt.get();
            if (sapSoDoc == null || sapSoDoc.equals(entity.getSapSoDoc())) {
                log.info("sap-so-acked: sapSoDoc unchanged soId={} ({}), skip", soId, sapSoDoc);
                return null;
            }
            entity.setSapSoDoc(sapSoDoc);
            repo.save(entity);
            log.info("sap-so-acked OK cid={} soId={} sap_so_doc={}", cid, soId, sapSoDoc);
        } catch (Exception ex) {
            log.error("sap-so-acked failed: {}", ex.getMessage(), ex);
        }
        return null;
    }

    private static Long toLong(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try { return Long.parseLong(v.toString()); } catch (NumberFormatException e) { return null; }
    }
}
