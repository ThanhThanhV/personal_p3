package com.xdp.so.event.listener;

import com.xdp.kafka.handler.Handler;
import com.xdp.so.event.handler.ProdRequestHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ProdRequestListener extends BaseListener {

    @Value("${nspace.sync-handler.topic-sync.listen:scm-so-service-sync}")
    private String topic;

    @Override
    protected String getTopic() {
        return topic;
    }

    @Override
    protected Handler<?> createHandler() {
        return new ProdRequestHandler();
    }

}
