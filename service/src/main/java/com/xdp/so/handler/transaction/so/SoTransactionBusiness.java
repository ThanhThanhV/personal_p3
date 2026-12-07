package com.xdp.so.handler.transaction.so;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_inv.sdk.dto.request.TransactionRequest;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.response.RefTransactionResponse;
import com.xdp.so.factory.SoTransactionExtensionFactory;
import com.xdp.so.factory.SoTypeExtensionFactory;
import com.xdp.so.handler.transaction.AbstractBusinessHandler;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.stavian.dto.StaSoTransactionExtData;
import com.xdp.so.utils.ApplicationConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;


@Slf4j
@Component
public class SoTransactionBusiness extends AbstractBusinessHandler<SoHeaderDTO, SoTransactionDTO> {

    private final SoTransactionHandler handler;
    private final SoTransactionExtensionFactory soTransactionExtensionFactory;
    private final SoTypeExtensionFactory soTypeExtFactory;
    private final ObjectMapper objectMapper;

    @Autowired
    public SoTransactionBusiness(
            SoTransactionHandler handler,
            SoTransactionExtensionFactory soTransactionExtensionFactory,
            SoTypeExtensionFactory soTypeExtFactory,
            ObjectMapper objectMapper
    ) {
        this.handler = handler;
        this.soTransactionExtensionFactory = soTransactionExtensionFactory;
        this.soTypeExtFactory = soTypeExtFactory;
        this.objectMapper = objectMapper;
    }

    @Override
    public void processBusiness(
            RequestContext context,
            SoHeaderDTO header,
            TransactionRequest<SoTransactionDTO> request,
            RefTransactionResponse<SoTransactionDTO> refResponse,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        ISoTransactionExtension ext = soTransactionExtensionFactory.get(context.getCompanyId());
        ext.validateAll(context, header, request.getTransactions(), request.isShowError(), infoMessages);
        ext.checkWarehouseStock(context, header, request.getTransactions(), request.isShowError(), infoMessages);
        ext.validateAll(context, request.getTransactions(), request.isShowError(), infoMessages);
        super.processBusiness(context, header, request, refResponse, infoMessages);

        // Kiem tra ton kho tren TOAN BO danh sach giao dich hien tai cua SO (ca cu va moi sau khi merge)
        List<SoTransactionDTO> allTransactions = new ArrayList<>(refResponse.getTransactionDTOMap().values());
        ext.checkWarehouseStock(context, header, allTransactions, request.isShowError(), infoMessages);
    }

    @Override
    protected void validateCommon(
            SoHeaderDTO header,
            SoTransactionDTO record,
            boolean showError,
            RefTransactionResponse<SoTransactionDTO> refResponse,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Long checkId = record.getCheckId();
        if (ObjectUtils.isEmpty(checkId)) {
            checkId = record.getId();
        }

        if (ObjectUtils.isEmpty(record.getItemCode())) {
            handleInfoMessages(
                    showError, infoMessages, checkId, "item",
                    ApplicationConstants.ValidationCode.do_transaction_not_blank_item_code
            );
        }
        if (ObjectUtils.isEmpty(record.getUnit())) {
            handleInfoMessages(
                    showError, infoMessages, checkId, "unit",
                    ApplicationConstants.ValidationCode.do_transaction_not_blank_unit
            );
        }
        if (ObjectUtils.isEmpty(record.getQuantity())) {
            handleInfoMessages(
                    showError, infoMessages, checkId, "quantity",
                    ApplicationConstants.ValidationCode.do_transaction_not_blank_quantity
            );
        } else if (record.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            if (header == null || !header.isTrustedCrmSource()) {
                handleInfoMessages(
                        showError, infoMessages, checkId, "quantity",
                        ApplicationConstants.ValidationCode.do_transaction_not_blank_quantity
                );
            }
        }
    }

    @Override
    protected void processRecord(
            RequestContext context,
            SoHeaderDTO prHeaderDTO,
            SoTransactionDTO record,
            RefTransactionResponse<SoTransactionDTO> refResponse,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        Long newId = SnowflakeId.getInstance().nextId();
        Long id = Optional.ofNullable(record.getId()).orElse(newId);
        record.setCheckId(id);
        if (id < 0) {
            record.setId(newId);
        }
        String itemCode = record.getItemCode();

        if (ObjectUtils.isEmpty(record.getSellingPrice()) && (prHeaderDTO == null || !prHeaderDTO.isTrustedCrmSource())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "sellingPrice",
                    ApplicationConstants.ValidationCode.so_transaction_not_blank_selling_price);
        }

        ItemDTO itemDTO = refResponse.getItemDTOMap().getOrDefault(itemCode, new ItemDTO());
        if (ObjectUtils.isEmpty(itemDTO.getId())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "item",
                    ApplicationConstants.ValidationCode.so_transaction_not_found_item_code);
        }
        if (ObjectUtils.isNotEmpty(itemDTO.getCode())) {
            record.setItemCode(itemDTO.getCode());
        }
        if (ObjectUtils.isNotEmpty(itemDTO.getName())) {
            record.setItemName(itemDTO.getName());
        }

        // validate itemCategoryId theo cấu hình itemCategoryIds của SoType.
        // Lấy itemCategoryId do user tự nhập ở dòng SO (extData.itemCategoryId)
        String soTypeCode = prHeaderDTO.getType();
        StaSoTransactionExtData extData = objectMapper.convertValue(record.getExtData(), StaSoTransactionExtData.class);
        Long itemCategoryId = extData.getItemCategoryId();
        soTypeExtFactory.get(context.getCompanyId())
                .validateItemCategory(context, soTypeCode, itemCategoryId == null ? List.of() : List.of(itemCategoryId));

        SoTransactionDTO transaction = refResponse.getTransactionDTOMap().get(record.getId());
        if (ObjectUtils.isEmpty(transaction)) {
            transaction = SoTransactionDTO.create(context, prHeaderDTO, record);
        } else {
            transaction.update(context, record);
        }

        // Cap nhap du lieu giao dich
        refResponse.getTransactionDTOMap().put(transaction.getId(), transaction);
    }

}
