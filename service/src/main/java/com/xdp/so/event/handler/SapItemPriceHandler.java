package com.xdp.so.event.handler;

import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.condition.sdk.repository.ItemPriceRepo;
import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.handler.AbstractHandler;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.so.service.ItemPriceService;
import com.xdp.so.utils.ApplicationConstants;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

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
        String type = StringUtils.defaultIfBlank(str(p, "type"), "FIX");
        if (StringUtils.isEmpty(itemCode)) {
            log.warn("sap-item-price-upsert: missing itemCode, skip");
            return null;
        }

        try {
            StaticContextAccessor.getBean(TenantManager.class).setCurrentTenant(String.valueOf(cid));
            ItemPriceService service = StaticContextAccessor.getBean(ItemPriceService.class);
            ItemPriceRepo repo = StaticContextAccessor.getBean(ItemPriceRepo.class);
            RequestContext ctx = RequestContext.of(cid, "sap-sync");

            ItemPrice dto = buildDto(p, itemCode, type);

            Optional<ItemPrice> existing = repo.findFirstByCompanyIdAndItemCodeAndTypeAndStatus(
                    cid, itemCode, type, ApplicationConstants.ENTITY_ACTIVE);
            if (existing.isPresent()) {
                service.update(ctx, existing.get().getId(), dto);
                log.info("sap-item-price-upsert UPDATE cid={} itemCode={} type={} price={}",
                        cid, itemCode, type, dto.getPrice());
            } else {
                service.create(ctx, dto);
                log.info("sap-item-price-upsert CREATE cid={} itemCode={} type={} price={}",
                        cid, itemCode, type, dto.getPrice());
            }
        } catch (Exception ex) {
            log.error("sap-item-price-upsert failed itemCode={}: {}", itemCode, ex.getMessage(), ex);
        }
        return null;
    }

    private ItemPrice buildDto(Map<String, Object> p, String itemCode, String type) {
        ItemPrice dto = JsonObject.mapFrom(p).mapTo(ItemPrice.class);
        dto.setItemCode(itemCode);
        dto.setType(type);
        // Force consistent core fields — overwrite any drift từ Map decode.
        if (p.get("price") != null) dto.setPrice(new BigDecimal(String.valueOf(p.get("price"))));
        if (p.get("currency") != null) dto.setCurrency(String.valueOf(p.get("currency")));
        return dto;
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? null : String.valueOf(v);
    }
}
