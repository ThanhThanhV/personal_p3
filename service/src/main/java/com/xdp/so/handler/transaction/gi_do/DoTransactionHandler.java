package com.xdp.so.handler.transaction.gi_do;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.scm_inv.sdk.utils.IdCollector;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.handler.transaction.BaseTransactionHandler;
import com.xdp.so.handler.transaction.BusinessHandler;
import com.xdp.so.repository.DoHeaderRepo;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.repository.custom.DoHeaderCustomRepo;
import com.xdp.so.repository.custom.DoTransactionCustomRepo;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@FieldDefaults(level = AccessLevel.PROTECTED)
public class DoTransactionHandler extends BaseTransactionHandler<DoHeaderDTO, DoTransactionDTO> {

    final DoHeaderRepo doHeaderRepo;
    final DoHeaderCustomRepo doHeaderCustomRepo;
    final DoTransactionRepo doTransactionRepo;
    final DoTransactionCustomRepo doTransactionCustomRepo;

    final SoHeaderRepo soHeaderRepo;
    final SoTransactionRepo soTransactionRepo;

    protected DoTransactionBusiness getBusiness() {
        return StaticContextAccessor.getBean(DoTransactionBusiness.class);
    }

    protected DoTransactionHandler(
            DoHeaderRepo doHeaderRepo, DoHeaderCustomRepo doHeaderCustomRepo,
            DoTransactionRepo doTransactionRepo,
            DoTransactionCustomRepo doTransactionCustomRepo,
            SoHeaderRepo soHeaderRepo, SoTransactionRepo soTransactionRepo
    ) {
        this.doHeaderRepo = doHeaderRepo;
        this.doHeaderCustomRepo = doHeaderCustomRepo;
        this.doTransactionRepo = doTransactionRepo;
        this.doTransactionCustomRepo = doTransactionCustomRepo;
        this.soHeaderRepo = soHeaderRepo;
        this.soTransactionRepo = soTransactionRepo;
    }

    @Override
    protected BusinessHandler<DoHeaderDTO, DoTransactionDTO> getBusinessHandler() {
        return getBusiness();
    }

    @Override
    public List<String> getTypes() {
        return List.of(BusinessType.DO.getValue());
    }



    @Override
    protected void enrichReferences(
            RequestContext context,
            boolean showError,
            DoHeaderDTO doHeaderDTO,
            IdCollector idCollector,
            RefTransactionResponse<DoTransactionDTO> refResponse,
            List<DoTransactionDTO> records,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(records)) {
            return;
        }

        Set<String> refHeaderCodes = ConcurrentHashMap.newKeySet();
        Set<Long> refIds = ConcurrentHashMap.newKeySet();

        records.forEach(record -> {
            if (ObjectUtils.isNotEmpty(record.getRefHeaderCode())) {
                refHeaderCodes.add(record.getRefHeaderCode());
            }
            if (ObjectUtils.isNotEmpty(record.getRefId())) {
                refIds.add(record.getRefId());
            }
            if (ObjectUtils.isNotEmpty(record.getSoTransactionId())) {
                refIds.add(record.getSoTransactionId());
            }
        });

        // Lay du lieu cu de cap nhap
        List<DoTransactionDTO> existingList;
        try (Stream<DoTransactionDTO> stream = doTransactionRepo.getDoTransactionDTOsBy(context.getCompanyId(), doHeaderDTO.getId(), refResponse.getDeleteIds())) {
            existingList = stream.toList();
        }
        if (ObjectUtils.isNotEmpty(existingList)) {
            entityReferenceResolver.fillCodesAndNames(context, existingList);
        }
        Map<Long, DoTransactionDTO> poTransactionByMap = existingList.stream()
                .collect(Collectors.toMap(DoTransactionDTO::getId, transaction -> transaction));
        refResponse.setTransactionDTOMap(poTransactionByMap);

        // Lay du lieu SoHeader theo soHeaderCodes
        Map<String, SoHeaderDTO> soHeaderDTOByMap;
        try (Stream<SoHeaderDTO> stream = soHeaderRepo.getByCodes(context.getCompanyId(), refHeaderCodes)) {
            soHeaderDTOByMap = stream.collect(Collectors.toMap(SoHeaderDTO::getCode, header -> header));
        }
        refResponse.setSoHeaderDTOMap(soHeaderDTOByMap);

        // Lay du lieu SoTransaction theo soTransactionIds
        Map<Long, SoTransactionDTO> soTransasctionDTOByMap;
        try (Stream<SoTransactionDTO> stream = soTransactionRepo.getByIds(context.getCompanyId(), refIds)) {
            soTransasctionDTOByMap = stream.collect(Collectors.toMap(SoTransactionDTO::getId, transaction -> transaction));
        }
        refResponse.setSoTransactionDTOMap(soTransasctionDTOByMap);
    }

    @Override
    protected void persistAll(RequestContext context, DoHeaderDTO doHeaderDTO, RefTransactionResponse<DoTransactionDTO> response, Set<Long> deleteIds) {
        List<DoTransactionDTO> transactionDTOs = new ArrayList<>(response.getTransactionDTOMap().values());

        DataSource dataSource = null;
        Connection connection = null;
        try {
            dataSource = getDataSource(context);
            connection = DataSourceUtils.getConnection(dataSource);
            connection.setAutoCommit(false);

            if (ObjectUtils.isNotEmpty(deleteIds)) {
                doTransactionCustomRepo.deleteByIds(connection, context, deleteIds);
            }

            if (ObjectUtils.isNotEmpty(transactionDTOs)) {
                doTransactionCustomRepo.processSaveAll(connection, context, transactionDTOs);
            }

            // Luu DoHeader
            doHeaderCustomRepo.processSaveAll(connection, context, List.of(doHeaderDTO));

            // Xu ly subclass thuc hien them custom save logic
            postPersist(context, connection, response);

            connection.commit();
        } catch (Exception e) {
            log.error("---> {}.persistAll() ---> Catch: {}", this.getClass().getSimpleName(), e.getMessage(), e);
            throw new BusinessException("1997", e.getMessage());
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    /**
     * Cho subclass override neu can xu ly them sau khi batch xong.
     */
    protected void postPersist(RequestContext context, Connection connection, RefTransactionResponse<DoTransactionDTO> response) throws Exception {
        // Default: Khong lam gi
    }

    // Cap nhap Header
    protected void updateHeader(RequestContext context, DoHeaderDTO headerDTO) {
        DataSource dataSource = null;
        Connection connection = null;
        try {
            dataSource = getDataSource(context);
            connection = DataSourceUtils.getConnection(dataSource);
            connection.setAutoCommit(false);

            // Luu PrHeader
            doHeaderCustomRepo.processSaveAll(connection, context, List.of(headerDTO));

            connection.commit();
        } catch (Exception e) {
            log.error("---> {}.updateHeader() ---> Catch: {}", this.getClass().getSimpleName(), e.getMessage(), e);
            throw new BusinessException("1997", e.getMessage());
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

}
