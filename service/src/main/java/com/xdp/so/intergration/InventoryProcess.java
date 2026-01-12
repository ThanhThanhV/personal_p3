package com.xdp.so.intergration;

import com.xdp.kafka.dto.EventRequest;
import com.xdp.kafka.service.EventPublish;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.model.DoHeader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class InventoryProcess {

    @Value("${nspace.publish-handler.topic-sync.inventory.so:scm-inv-service-sync-so}")
    String inventoryTopic;

    @Autowired
    EventPublish eventPublish;

    @Transactional(readOnly = true)
    public void syncInventory(RequestContext context, DoHeaderDTO header) {
        syncToInventory(context, header, DoHeader.class.getSimpleName());
    }

    private void syncToInventory(RequestContext context, DoHeaderDTO header, String eventName) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("transactions", header.getTransactions());
            data.put("header", header);

            eventPublish.publish(
                    inventoryTopic,
                    context.getCompanyId(),
                    EventRequest.builder()
                            .companyId(context.getCompanyId())
                            .event(eventName)
                            .payload(data)
                            .build()
            );
        } catch (Exception e) {
            log.error("---> Sync to Inventory error ---> event: {}", eventName, e);
        }
    }

}
