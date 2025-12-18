package com.xdp.so.observer.event.listener;

import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.tenant.TenantNotFoundException;
import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.observer.event.PriceConditionEvent;
import com.xdp.so.service.condition.PriceConditionMappingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@Slf4j
public class PriceConditionListener {

    @Autowired
    private TenantManager tenantManager;
    @Autowired
    private PriceConditionMappingService masterIndexMappingService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void saveMapping(PriceConditionEvent event) {
        PriceCondition index = event.getPriceCondition();
        try {
            tenantManager.setCurrentTenant(String.valueOf(index.getCompanyId()));
            masterIndexMappingService.saveMappingCondition(index);
        } catch (TenantNotFoundException e) {
            log.error("saveMapping error", e);
        }
    }
}
