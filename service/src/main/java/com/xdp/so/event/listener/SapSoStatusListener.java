package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.event.handler.SapSoStatusHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Consume SAP SO status update event (BA spec mục 21). Topic {@code scm-so-service-sap-so-status}.
 */
@Service
public class SapSoStatusListener extends BaseListener {

    @Value("${nspace.sap-so-status.topic:scm-so-service-sap-so-status}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapSoStatusHandler();
    }
}
