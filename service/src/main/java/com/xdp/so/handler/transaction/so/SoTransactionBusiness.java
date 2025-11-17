package com.xdp.so.handler.transaction.so;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.scm_inv.sdk.dto.ItemDTO;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.scm_so.sdk.dto.response.RefTransactionResponse;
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
public class SoTransactionBusiness extends AbstractBusinessHandler<SoHeaderDTO, SoTransactionDTO> {

    private final SoTransactionHandler handler;

    @Autowired
    public SoTransactionBusiness(SoTransactionHandler handler) {
        this.handler = handler;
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
        Long itemId = record.getItemId();

        ItemDTO itemDTO = refResponse.getItemDTOMap().getOrDefault(itemId, new ItemDTO());
        if (ObjectUtils.isEmpty(itemDTO.getId())) {
            handleInfoMessages(showError, infoMessages, record.getCheckId(), "item",
                    ApplicationConstants.ValidationCode.so_transaction_not_found_item_id);
        }
        record.setItemCode(itemDTO.getCode());
        record.setItemName(itemDTO.getName());

        SoTransactionDTO transaction = refResponse.getTransactionDTOMap().get(record.getId());
        if (ObjectUtils.isEmpty(transaction)) {
            record.setCode("SO_TRANS_" + record.getId());
            transaction = SoTransactionDTO.create(context, prHeaderDTO, record);
        } else {
            transaction.update(context, record);
        }

        // Cap nhap du lieu giao dich
        refResponse.getTransactionDTOMap().put(transaction.getId(), transaction);
    }

}
