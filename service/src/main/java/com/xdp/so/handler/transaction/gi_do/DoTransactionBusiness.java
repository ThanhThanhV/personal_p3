package com.xdp.so.handler.transaction.gi_do;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.provider.core.DoStockCheckValidator;
import java.util.ArrayList;
import com.xdp.so.handler.transaction.AbstractBusinessHandler;
import com.xdp.so.utils.ApplicationConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;

@Slf4j
@Component
public class DoTransactionBusiness extends AbstractBusinessHandler<DoHeaderDTO, DoTransactionDTO> {

    private final DoTransactionHandler handler;
    private final DoStockCheckValidator doStockCheckValidator;

    @Autowired
    public DoTransactionBusiness(DoTransactionHandler handler, DoStockCheckValidator doStockCheckValidator) {
        this.handler = handler;
        this.doStockCheckValidator = doStockCheckValidator;
    }

    @Override
    public void processBusiness(
            RequestContext context,
            DoHeaderDTO header,
            TransactionRequest<DoTransactionDTO> request,
            RefTransactionResponse<DoTransactionDTO> refResponse,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        super.processBusiness(context, header, request, refResponse, infoMessages);

        List<DoTransactionDTO> allTransactions = new ArrayList<>(refResponse.getTransactionDTOMap().values());
        if (doStockCheckValidator != null) {
            doStockCheckValidator.validate(context, header, allTransactions, request.isShowError(), infoMessages);
        }
    }

    @Override
    protected void processRecord(
            RequestContext context,
            DoHeaderDTO doHeaderDTO,
            DoTransactionDTO record,
            RefTransactionResponse<DoTransactionDTO> refResponse,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Long newId = SnowflakeId.getInstance().nextId();
        Long id = Optional.ofNullable(record.getId()).orElse(newId);
        record.setCheckId(id);
        if (id < 0) {
            record.setId(newId);
        }

        String refHeaderCode = record.getRefHeaderCode();
        if (ObjectUtils.isNotEmpty(refHeaderCode)) {
            SoHeaderDTO soHeaderDTO = refResponse.getSoHeaderDTOMap().get(refHeaderCode);
            if (ObjectUtils.isEmpty(soHeaderDTO)) {
                handleInfoMessages(
                        showError, infoMessages, id, "soHeader",
                        ApplicationConstants.ValidationCode.so_header_not_found
                );
                return;
            }
        }

        Long refId = Optional.ofNullable(record.getRefId()).orElse(record.getSoTransactionId());
        if (ObjectUtils.isNotEmpty(refId)) {
            SoTransactionDTO soTransactionDTO = refResponse.getSoTransactionDTOMap().getOrDefault(refId, new SoTransactionDTO());
            if (ObjectUtils.isEmpty(soTransactionDTO.getId())) {
                handleInfoMessages(
                        showError, infoMessages, id, "soTransaction",
                        ApplicationConstants.ValidationCode.so_transaction_not_found
                );
                return;
            }
            record.setRefId(refId);
            record.setRefCode(soTransactionDTO.getCode());

            if (ObjectUtils.isEmpty(record.getRefHeaderCode())) {
                record.setRefHeaderCode(soTransactionDTO.getHeaderCode());
            }
        }

        if (ObjectUtils.isEmpty(record.getUnitCost())) {
            handleInfoMessages(
                    showError, infoMessages, id, "unitCost",
                    ApplicationConstants.ValidationCode.do_transaction_not_blank_unit_cost
            );
        }

        String itemCode = record.getItemCode() == null ? null : record.getItemCode().trim();
        ItemDTO itemDTO = itemCode == null ? new ItemDTO() : refResponse.getItemDTOMap().getOrDefault(itemCode, new ItemDTO());
        if (ObjectUtils.isEmpty(itemDTO.getId())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "item",
                    ApplicationConstants.ValidationCode.do_transaction_not_found_item_code);
        }
        if (ObjectUtils.isNotEmpty(itemDTO.getCode())) {
            record.setItemCode(itemDTO.getCode());
        }
        if (ObjectUtils.isNotEmpty(itemDTO.getName())) {
            record.setItemName(itemDTO.getName());
        }

        DoTransactionDTO transaction = refResponse.getTransactionDTOMap().get(id);
        if (ObjectUtils.isEmpty(transaction)) {
            transaction = DoTransactionDTO.create(context, doHeaderDTO, record);
        } else {
            transaction.update(context, record);
        }

        if (record.getIsKeepStock() != null) {
            transaction.setIsKeepStock(record.getIsKeepStock());
        }

        // Cap nhap du lieu giao dich
        refResponse.getTransactionDTOMap().put(transaction.getId(), transaction);
    }

}
