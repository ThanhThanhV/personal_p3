package com.xdp.so.handler.transaction;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.client.SiteClient;
import com.xdp.scm_inv.sdk.client.WarehouseClient;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.scm_inv.sdk.dto.TransactionTotalDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.scm_inv.sdk.utils.IdCollector;

import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.service.support.EntityReferenceResolver;
import jakarta.annotation.PreDestroy;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;

@Slf4j
public abstract class BaseTransactionHandler<H, Z extends BaseTransactionDTO> {

    @Autowired
    protected MdItemCatalog mdItemCatalog;

    @Autowired
    protected SiteClient siteClient;

    @Autowired
    protected WarehouseClient warehouseClient;

    @Autowired
    protected EntityReferenceResolver entityReferenceResolver;

    @Autowired
    @Qualifier("ioPool")
    protected ExecutorService IO_POOL;

    @Autowired
    @Qualifier("cpuPool")
    protected ExecutorService CPU_POOL;

    public DataSource getDataSource(RequestContext context) {
        try {
            TenantManager tenantManager = StaticContextAccessor.getBean(TenantManager.class);
            tenantManager.setCurrentTenant(context.getCompanyId().toString());
            return tenantManager.getCurrentDataSource();
        } catch (Exception e) {
            log.error("---> BaseTransactionHandler.getDataSource() ---> Error: {}", e.getMessage(), e);
        }
        return null;
    }

    @PreDestroy
    public void shutdownPools() {
        log.info("---> Shutting down common thread pools");
        IO_POOL.shutdown();
        CPU_POOL.shutdown();
    }

    public abstract List<String> getTypes();

    // Entry point xu ly giao dich chung
    @Transactional
    public Map<Long, List<InfoMessageDTO>> processSave(
            RequestContext context,
            H header,
            TransactionRequest<Z> request
    ) {
        List<Z> records = request.getTransactions();
        boolean showError = request.isShowError();
        Set<Long> deleteIds = request.getDeleteIds();

        Map<Long, List<InfoMessageDTO>> infoMessages = new ConcurrentHashMap<>();
        if (ObjectUtils.isEmpty(records) && ObjectUtils.isEmpty(deleteIds)) {
            if (ObjectUtils.isNotEmpty(header)) {
                updateHeader(context, header);
            }
            return infoMessages;
        }

        // 0, Phân giải Code và ID (ưu tiên Code trước) qua resolver dùng chung
        if (records != null) {
            entityReferenceResolver.resolveItemSiteWarehouse(context, records);
        }

        // 1, Gom danh sach ID (itemCode, warehouseCode, siteCode...)
        IdCollector idCollector = collectAllIds(records);

        // 2, Load du lieu tham chieu tu nhieu nguon (Song song)
        RefTransactionResponse<Z> refResponse = loadReferences(context, idCollector, deleteIds);

        // 3.1, Bo sung lay du lieu mo rong (ItemWarehouse,...)
        enrichReferences(context, header, idCollector, refResponse, records);

        // 3.2, Bo sung lay du lieu mo rong (ItemWarehouse, LotTransaction,...)
        enrichReferences(context, showError, header, idCollector, refResponse, records, infoMessages);

        // 4, Goi handler nghiep vu tuong ung
        BusinessHandler<H, Z> handler = getBusinessHandler();

        // 5, Neu có xoa thi xu ly Xoa
        if (ObjectUtils.isNotEmpty(deleteIds)) {
            handler.processDelete(context, deleteIds, refResponse, infoMessages);
        }

        // 6, Xu ly nghiep vu (validate, tinh toan, cap nhap refResponse)
        handler.processBusiness(context, header, request, refResponse, infoMessages);

        if (ObjectUtils.isNotEmpty(infoMessages)) {
            return infoMessages;
        }

        // 7, Luu batch toan bo du lieu
        persistAll(context, header, refResponse, deleteIds);

        return infoMessages;
    }

    // Preflight chỉ đọc references và chạy validation; không xử lý delete hoặc ghi header/transactions.
    @Transactional
    public Map<Long, List<InfoMessageDTO>> processValidate(
            RequestContext context,
            H header,
            TransactionRequest<Z> request
    ) {
        List<Z> records = request.getTransactions();
        Map<Long, List<InfoMessageDTO>> infoMessages = new ConcurrentHashMap<>();
        if (ObjectUtils.isEmpty(records)) {
            return infoMessages;
        }

        entityReferenceResolver.resolveItemSiteWarehouse(context, records);
        IdCollector idCollector = collectAllIds(records);
        RefTransactionResponse<Z> refResponse = loadReferences(context, idCollector, Set.of());
        enrichReferences(context, header, idCollector, refResponse, records);
        enrichReferences(context, request.isShowError(), header, idCollector, refResponse, records, infoMessages);
        getBusinessHandler().processBusiness(context, header, request, refResponse, infoMessages);
        return infoMessages;
    }

    // Gom du lieu IDs (Dùng stream thường để đảm bảo Thread-safe cho IdCollector)
    protected IdCollector collectAllIds(List<Z> records) {
        if (ObjectUtils.isEmpty(records)) {
            return new IdCollector();
        }

        IdCollector idCollector = new IdCollector();
        records.forEach(record -> {
            idCollector.addRecordId(record.getId());
            idCollector.addItemCode(record.getItemCode());
            idCollector.addWarehouseCode(record.getWarehouseCode());
            idCollector.addSiteCode(record.getSiteCode());
            idCollector.addRefCode(record.getRefCode());
        });
        return idCollector;
    }

    // Lay du lieu dung chung trong DB song song
    protected RefTransactionResponse<Z> loadReferences(RequestContext context, IdCollector idCollector, Set<Long> deleteIds) {
        try {
            CompletableFuture<Map<String, ItemDTO>> itemF =
                    CompletableFuture.supplyAsync(() -> mdItemCatalog.itemsWithDetailsByCodes(context, idCollector.getItemCodes()), IO_POOL);

            CompletableFuture.allOf(itemF)
                    .orTimeout(30, TimeUnit.SECONDS)
                    .exceptionally(e -> {
                        log.error("---> Timeout loading reference data: {}", e.getMessage());
                        return null;
                    })
                    .join();

            RefTransactionResponse<Z> response = new RefTransactionResponse<>();
            response.setItemDTOMap(itemF.join());
            response.setDeleteIds(deleteIds);

            return response;
        } catch (CompletionException e) {
            throw new BusinessException("---> Failed to load reference data: " + e.getCause().getMessage());
        }
    }

    // Cho phep handler con override them ref (VD: GI can load itemWarehouse, itemSite...)
    protected void enrichReferences(
            RequestContext context,
            H header,
            IdCollector idCollector,
            RefTransactionResponse<Z> refResponse,
            List<Z> records
    ) {
        // Mac dinh trong, child override khi can
    }

    // Cho phep handler con override them ref (VD: GI can load itemWarehouse, itemSite...)
    protected void enrichReferences(
            RequestContext context,
            boolean showError,
            H header,
            IdCollector idCollector,
            RefTransactionResponse<Z> refResponse,
            List<Z> records,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        // Mac dinh trong, child override khi can
    }

    // Child provides BusinessHandler implementation
    protected abstract BusinessHandler<H, Z> getBusinessHandler();

    // Luu du lieu theo batch
    protected void persistAll(RequestContext context, H header, RefTransactionResponse<Z> refResponse, Set<Long> deleteIds) {
        System.out.println("---> BaseTransactionHandler.persistAll()");
    }

    // Cap nhap Header
    protected void updateHeader(RequestContext context, H header) {
        System.out.println("---> BaseTransactionHandler.updateHeader()");
    }

    /**
     * Tinh tong chung cho 1 danh sach transaction.
     * Child handler có thể override để tính thêm các field khác.
     */
    protected TransactionTotalDTO calculateTotals(List<Z> records) {
        TransactionTotalDTO totalDTO = new TransactionTotalDTO();

        for (Z record : records) {
            if (ObjectUtils.isNotEmpty(record.getTotalAmount())) {
                totalDTO.setTotalAmount(totalDTO.getTotalAmount().add(record.getTotalAmount()));
            }
            // Hook cho child override de them logic tinh toan dac thu
            processAdditionalTotals(record, totalDTO);
        }

        return totalDTO;
    }

    /**
     * Child override neu muon tinh toan them bien khac
     */
    protected void processAdditionalTotals(Z record, TransactionTotalDTO totalDTO) {
        // Mac dinh 0 lam gi
    }

}