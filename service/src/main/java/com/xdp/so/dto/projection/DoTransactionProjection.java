package com.xdp.so.dto.projection;

import com.xdp.scm_inv.sdk.dto.InfoExchangeDTO;

import java.math.BigDecimal;
import java.util.List;

public interface DoTransactionProjection
        extends BaseTransactionInfo, RefInfo {

    String getTaxCode();

    BigDecimal getAmountBeforeTax();

    BigDecimal getAmountAfterTax();

    BigDecimal getDiscount();

    BigDecimal getTotalTaxAmount();

    void setItemCode(String itemCode);

    void setItemName(String itemName);

    void setItemAccountId(String itemAccountId);

    void setInfoExchanges(List<InfoExchangeDTO> infoExchanges);

    void setRefId(Long refId);

    void setRefCode(String refCode);

    void setRefHeaderCode(String refHeaderCode);

}
