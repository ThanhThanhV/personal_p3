package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.event.handler.SapItemPriceHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Consume topic {@code sap-inbound-md.scm-so-service} → dispatch {@link SapItemPriceHandler}
 * (event {@code sap-item-price-upsert}) — Ticket #35 Bảng giá tiêu chuẩn.
 */
@Service
public class SapItemPriceListener extends BaseListener {

    @Value("${nspace.sap-inbound.topic:sap-inbound-md.scm-so-service}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapItemPriceHandler();
    }
}
