/*
package com.xdp.so.observer.event.listener;

import com.xdp.condition.sdk.model.PromotionRule;
import com.xdp.condition.sdk.observer.PriceConditionEvent;
import com.xdp.condition.sdk.service.RuleConditionService;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.tenant.TenantNotFoundException;
import com.xdp.so.model.SaleOrder;
import com.xdp.so.model.SaleOrderHeader;
import com.xdp.so.observer.event.SaleOrderEvent;
import com.xdp.so.service.SaleOrderHeaderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@Slf4j
public class SaleOrderListener {

    @Autowired
    private TenantManager tenantManager;
    @Autowired
    private SaleOrderHeaderService saleOrderHeaderService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void saveMapping(SaleOrderEvent event) {
        SaleOrder saleOrder = event.getSaleOrder();
        try {
            tenantManager.setCurrentTenant(String.valueOf(saleOrder.getCompanyId()));
            saleOrderHeaderService.saveHeader(saleOrder);
        } catch (TenantNotFoundException e) {
            log.error("saveMapping error", e);
        }
    }
}
*/
