package com.xdp.so.handler.transaction.so;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.scm_inv.sdk.utils.IdCollector;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.handler.transaction.BaseTransactionHandler;
import com.xdp.so.handler.transaction.BusinessHandler;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.repository.custom.SoHeaderCustomRepo;
import com.xdp.so.repository.custom.SoTransactionCustomRepo;
import com.xdp.so.utils.ApplicationConstants.BusinessType;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@FieldDefaults(level = AccessLevel.PROTECTED)
public class SoTransactionHandler extends BaseTransactionHandler<SoHeaderDTO, SoTransactionDTO> {

    final SoHeaderRepo soHeaderRepo;
    final SoHeaderCustomRepo soHeaderCustomRepo;
    final SoTransactionRepo soTransactionRepo;
    final SoTransactionCustomRepo soTransactionCustomRepo;
    final SoTransactionExtensionFactory soTransactionExtensionFactory;

    protected SoTransactionBusiness getBusiness() {
        return StaticContextAccessor.getBean(SoTransactionBusiness.class);
    }

    protected SoTransactionHandler(
            SoHeaderRepo soHeaderRepo, SoHeaderCustomRepo soHeaderCustomRepo,
            SoTransactionRepo soTransactionRepo,
            SoTransactionCustomRepo soTransactionCustomRepo,
            SoTransactionExtensionFactory soTransactionExtensionFactory
    ) {
        this.soHeaderRepo = soHeaderRepo;
        this.soHeaderCustomRepo = soHeaderCustomRepo;
        this.soTransactionRepo = soTransactionRepo;
        this.soTransactionCustomRepo = soTransactionCustomRepo;
        this.soTransactionExtensionFactory = soTransactionExtensionFactory;
    }

    @Override
    protected BusinessHandler<SoHeaderDTO, SoTransactionDTO> getBusinessHandler() {
        return getBusiness();
    }

    @Override
    public List<String> getTypes() {
        return List.of(BusinessType.SO.getValue());
    }

    @Override
    protected void enrichReferences(
            RequestContext context,
            boolean showError,
            SoHeaderDTO soHeaderDTO,
            IdCollector idCollector,
            RefTransactionResponse<SoTransactionDTO> refResponse,
            List<SoTransactionDTO> records,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(records)) {
            return;
        }

        // Lay du lieu cu de cap nhap
        List<SoTransactionDTO> existingList;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getSoTransactionDTOsBy(context.getCompanyId(), soHeaderDTO.getId(), refResponse.getDeleteIds())) {
            existingList = stream.toList();
        }
        if (ObjectUtils.isNotEmpty(existingList)) {
            entityReferenceResolver.fillCodesAndNames(context, existingList);
        }
        Map<Long, SoTransactionDTO> soTransactionByMap = existingList.stream()
                .collect(Collectors.toMap(SoTransactionDTO::getId, transaction -> transaction));
        refResponse.setTransactionDTOMap(soTransactionByMap);
    }

    @Override
    protected void persistAll(RequestContext context, SoHeaderDTO soHeaderDTO, RefTransactionResponse<SoTransactionDTO> response, Set<Long> deleteIds) {
        List<SoTransactionDTO> transactionDTOs = new ArrayList<>(response.getTransactionDTOMap().values());

        ISoTransactionExtension ext = soTransactionExtensionFactory.get(context.getCompanyId());

        DataSource dataSource = null;
        Connection connection = null;
        try {
            dataSource = getDataSource(context);
            connection = DataSourceUtils.getConnection(dataSource);
            connection.setAutoCommit(false);

            if (ObjectUtils.isNotEmpty(deleteIds)) {
                soTransactionCustomRepo.deleteByIds(connection, context, deleteIds);
                ext.afterCancelAll(context, deleteIds);
            }

            if (ObjectUtils.isNotEmpty(transactionDTOs)) {
                soTransactionCustomRepo.processSaveAll(connection, context, transactionDTOs);
                ext.afterSaveAll(context, soHeaderDTO.getId(), transactionDTOs);
            }

            // Luu SoHeader
            soHeaderCustomRepo.processSaveAll(connection, context, List.of(soHeaderDTO));

            // Xu ly subclass thuc hien them custom save logic
            postPersist(context, connection, response);

            connection.commit();
        } catch (Exception e) {
            log.error("---> {}.persistAll() ---> Catch: {}", this.getClass().getSimpleName(), e.getMessage(), e);
            throw new BusinessException("1997", e.getMessage());
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }

        // Cap nhap tien truoc thue
        soHeaderRepo.updateTotalAmountBeforeTax(context.getCompanyId(), Set.of(soHeaderDTO.getId()));
        // Cap nhap tien sau thue
        soHeaderRepo.updateTotalAmountAfterTax(context.getCompanyId(), Set.of(soHeaderDTO.getId()));
    }

    /**
     * Cho subclass override neu can xu ly them sau khi batch xong.
     */
    protected void postPersist(RequestContext context, Connection connection, RefTransactionResponse<SoTransactionDTO> response) throws Exception {
        // Default: Khong lam gi
    }

    // Cap nhap Header
    protected void updateHeader(RequestContext context, SoHeaderDTO headerDTO) {
        DataSource dataSource = null;
        Connection connection = null;
        try {
            dataSource = getDataSource(context);
            connection = DataSourceUtils.getConnection(dataSource);
            connection.setAutoCommit(false);

            // Luu PrHeader
            soHeaderCustomRepo.processSaveAll(connection, context, List.of(headerDTO));

            connection.commit();
        } catch (Exception e) {
            log.error("---> {}.updateHeader() ---> Catch: {}", this.getClass().getSimpleName(), e.getMessage(), e);
            throw new BusinessException("1997", e.getMessage());
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

}
