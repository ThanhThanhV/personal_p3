package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.stavian.event.handler.SapSoDeliveryHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Consume SAP Delivery batch event (BA spec v0.1-9 mục 22). Topic scm-so-service-sap-so-delivery.
// Listener giữ ở service/ vì cần Kafka runtime deps; handler đã move sang stavian/.
@Service
public class SapSoDeliveryListener extends BaseListener {

    @Value("${nspace.sap-so-delivery.topic:scm-so-service-sap-so-delivery}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapSoDeliveryHandler();
    }
}
