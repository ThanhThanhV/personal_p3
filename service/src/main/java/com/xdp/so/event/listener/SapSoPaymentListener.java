package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.stavian.event.handler.SapSoPaymentHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Consume SAP Payment batch event (BA spec v0.1-9 mục 23). Topic scm-so-service-sap-so-payment.
// Listener giữ ở service/ vì cần Kafka runtime deps; handler đã move sang stavian/.
@Service
public class SapSoPaymentListener extends BaseListener {

    @Value("${nspace.sap-so-payment.topic:scm-so-service-sap-so-payment}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new SapSoPaymentHandler();
    }
}
