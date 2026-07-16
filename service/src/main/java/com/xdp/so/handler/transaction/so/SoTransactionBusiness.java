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
        ext.checkWarehouseStock(context, header, request.getTransactions(), request.isShowError(), infoMessages);
        ext.validateAll(context, request.getTransactions(), request.isShowError(), infoMessages);
        super.processBusiness(context, header, request, refResponse, infoMessages);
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

        if (ObjectUtils.isEmpty(record.getPriceRuleId())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "priceRuleId",
                    ApplicationConstants.ValidationCode.so_transaction_not_blank_price_rule_id);
        }

        if (ObjectUtils.isEmpty(record.getSellingPrice())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "sellingPrice",
                    ApplicationConstants.ValidationCode.so_transaction_not_blank_selling_price);
        }

        if (ObjectUtils.isEmpty(record.getDiscountPrice())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "discountPrice",
                    ApplicationConstants.ValidationCode.so_transaction_not_blank_discount_price);
        }

        ItemDTO itemDTO = refResponse.getItemDTOMap().getOrDefault(itemCode, new ItemDTO());
        if (ObjectUtils.isEmpty(itemDTO.getId())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "item",
                    ApplicationConstants.ValidationCode.so_transaction_not_found_item_code);
        }
        record.setItemCode(itemDTO.getCode());
        record.setItemName(itemDTO.getName());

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
