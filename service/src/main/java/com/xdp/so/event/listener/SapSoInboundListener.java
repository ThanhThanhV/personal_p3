package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.event.handler.SapSoInboundHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Consume SAP→CRM realtime SO event (Ticket #19 chiều ngược).
 * Topic: {@code scm-so-service-sap-so-inbound}.
 */
@Service
public class SapSoInboundListener extends BaseListener {

    @Value("${nspace.sap-so-inbound.topic:scm-so-service-sap-so-inbound}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapSoInboundHandler();
    }
}
