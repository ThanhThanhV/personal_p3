package com.xdp.so.event.handler;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.so.service.ItemPriceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Consume {@code sap-item-price-upsert} event từ sap-integration-service trên topic
 * {@code sap-inbound-md.scm-so-service}. Upsert {@code scm_so_service.item_price} qua
 * {@link ItemPriceService#create}/{@link ItemPriceService#update}.
 *
 * <p>Hợp đồng với producer (sap-integration-service): producer chịu trách nhiệm map
 * {@code SapInbound.StockQuotation} → payload AccountDTO-style đã clean (itemCode trim leading 0,
 * type=FIX, price=DOMESTIC_PRICE, currency=DOMESTIC_PRICE_CURRENCY). Listener KHÔNG có business
 * logic SAP-specific — chỉ dispatch create/update.
 *
 * <p>Upsert key: {@code (companyId, itemCode, type=FIX, status=ACTIVE)}.
 * Ticket #35 (Bảng giá tiêu chuẩn / GET_STOCK_QUOTATION) — BA spec v0.1-8.
 */
@Service
@Slf4j
public class SapItemPriceHandler extends AbstractHandler<Map<String, Object>> {

    public static final String TYPE = "sap-item-price-upsert";

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public Object process(EventRequest<Map<String, Object>> record) {
        if (record == null || record.getPayload() == null) {
            log.warn("sap-item-price-upsert: empty payload");
            return null;
        }
        Long cid = record.getCompanyId();
        if (cid == null) {
            log.warn("sap-item-price-upsert: missing companyId");
            return null;
        }

        Map<String, Object> p = record.getPayload();
        String itemCode = str(p, "itemCode");
        String type = str(p, "type");
        String currency = str(p, "currency");
        BigDecimal price = parsePrice(p.get("price"));
        if (StringUtils.isEmpty(itemCode)) {
            log.warn("sap-item-price-upsert: missing itemCode, skip");
            return null;
        }

        ItemPrice result = null;
        String ackStatus = "SUCCESS";
        String ackAction = null;
        String errorMessage = null;
        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
            ItemPriceService service = StaticContextAccessor.getBean(ItemPriceService.class);
            RequestContext ctx = RequestContext.of(cid, "sap-sync");
            // ItemPriceService.upsertFromSap đã handle: skip price<=0, lookup itemId qua sharedItemAPI,
            // lowercase type, find existing → update else create.
            result = service.upsertFromSap(ctx, itemCode, currency, price, type);
            if (result == null) {
                ackAction = "SKIP";
                log.info("sap-item-price-upsert SKIP cid={} itemCode={} (item not found or price<=0)",
                        cid, itemCode);
            } else {
                ackAction = result.getCreateDate() != null && result.getCreateDate().equals(result.getModifiedDate())
                        ? "CREATE" : "UPDATE";
                log.info("sap-item-price-upsert {} cid={} id={} itemCode={} price={}",
                        ackAction, cid, result.getId(), itemCode, price);
            }
        } catch (Exception ex) {
            ackStatus = "FAILED";
            errorMessage = ex.getMessage();
            log.error("sap-item-price-upsert failed itemCode={}: {}", itemCode, ex.getMessage(), ex);
        }
        publishAck(cid, itemCode, result != null ? result.getId() : null, ackStatus, ackAction, errorMessage);
        return null;
    }

    /** Publish ACK ngược lên topic {@code sap-inbound-md.scm-so-service.ACK} cho SI cập nhật kafka_event_log. */
    private void publishAck(Long cid, String itemCode, Long entityId, String status,
                             String action, String errorMessage) {
        try {
            Map<String, Object> ack = new HashMap<>();
            ack.put("originalEvent", TYPE);
            ack.put("originalKey", itemCode);
            ack.put("status", status);
            ack.put("action", action);
            ack.put("entityId", entityId != null ? String.valueOf(entityId) : null);
            ack.put("errorMessage", errorMessage);
            ack.put("processedAt", Instant.now().toString());
            EventRequest<Map<String, Object>> req = new EventRequest<>();
            req.setEvent("sap-item-price-acked");
            req.setCompanyId(cid);
            req.setPayload(ack);
            StaticContextAccessor.getBean(EventPublish.class)
                    .publish("sap-inbound-md.scm-so-service.ACK", cid, req);
        } catch (Exception ex) {
            log.warn("sap-item-price-upsert publishAck failed cid={} itemCode={}: {}", cid, itemCode, ex.getMessage());
        }
    }

    private static BigDecimal parsePrice(Object v) {
        if (v == null) return null;
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? null : String.valueOf(v);
    }
}
