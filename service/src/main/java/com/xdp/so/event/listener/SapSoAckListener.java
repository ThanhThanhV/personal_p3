package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.event.handler.SapSoAckHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Consume ACK event từ sap-integration-service sau khi push SAP CREATE_SALES_ORDER xong (Ticket #19).
 * Topic: {@code scm-so-service-sap-so-acked}.
 */
@Service
public class SapSoAckListener extends BaseListener {

    @Value("${nspace.sap-so-ack.topic:scm-so-service-sap-so-acked}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapSoAckHandler();
    }
}
