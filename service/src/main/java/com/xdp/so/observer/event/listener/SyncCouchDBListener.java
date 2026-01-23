//package com.xdp.so.observer.event.listener;
//
//import com.xdp.lib.tenant.TenantManager;
//import com.xdp.lib.tenant.TenantNotFoundException;
//import com.xdp.so.dto.CouchDbEntity;
//import com.xdp.so.observer.event.SyncCouchDBEvent;
//import com.xdp.so.service.SyncCouchDB;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.scheduling.annotation.Async;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.event.TransactionPhase;
//import org.springframework.transaction.event.TransactionalEventListener;
//
//@Service
//@Slf4j
//public class SyncCouchDBListener<E extends CouchDbEntity> {
//
//    @Autowired
//    private TenantManager tenantManager;
//
//    @Autowired
//    private SyncCouchDB<E> syncCouchDB;
//
//    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
//    @Async
//    public void SyncCouchDB(SyncCouchDBEvent<E> event) {
//        E entity = event.getEntity();
//        try {
//            tenantManager.setCurrentTenant(String.valueOf(entity.getCompanyId()));
//            syncCouchDB.save(entity);
//        } catch (TenantNotFoundException e) {
//            log.error("saveMapping error", e);
//        }
//    }
//}
