package com.xdp.so.service.condition;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.so.dto.condition.DiscountDTO;
import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.model.condition.PriceConditionDetail;
import com.xdp.so.repository.condition.ItemPriceRepo;
import com.xdp.so.repository.condition.PriceConditionDetailRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class PriceConditionDetailService {
    @Autowired
    private PriceConditionDetailRepo repo;
    @Autowired
    private ItemPriceRepo itemPriceRepo;

    public void savePrice(PriceCondition priceCondition) {
        Map<String, Object> config = priceCondition.getConfig();
        if (config != null) {
            if (config.get("discount") != null && config.get("discount") instanceof Map<?, ?> mapCondition) {
                String type = MapUtils.getString(mapCondition, "type");
                if (type == null)
                    throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
                Map<String, DiscountDTO> mapItemDiscount = new HashMap<>();
                if (mapCondition.get("items") != null && mapCondition.get("items") instanceof List<?> list) {
                    list.forEach(item -> {
                        Map<String, Object> itemDiscount = (Map<String, Object>) item;
                        String itemCode = MapUtils.getString(itemDiscount, "itemCode");
                        if (itemCode != null) {
                            if (itemDiscount.get("discountType") != null && itemDiscount.get("discountType") instanceof String discountType) {
                                BigDecimal discountValue = MapUtils.getBigDecimal(itemDiscount, "discountValue");
                                String currency = MapUtils.getString(itemDiscount, "currency");
                                DiscountDTO discountDTO = DiscountDTO.of(discountType, discountValue, currency);
                                mapItemDiscount.put(itemCode, discountDTO);
                            } else {
                                mapItemDiscount.put(itemCode, null);
                            }
                        }
                    });
                }
                Stream<ItemPriceDTO> itemPriceDTOStream;
                if (type.equals("include")) {
                    itemPriceDTOStream = itemPriceRepo.streamByItemCodes(priceCondition.getCompanyId(), mapItemDiscount.keySet());
                } else {
                    itemPriceDTOStream = itemPriceRepo.streamByCompanyId(priceCondition.getCompanyId());
                    if (mapCondition.get("discountType") != null && mapCondition.get("discountType") instanceof String discountType) {
                        BigDecimal discountValue = MapUtils.getBigDecimal(mapCondition, "discountValue");
                        String currency = MapUtils.getString(mapCondition, "currency");
                        DiscountDTO discountDTO = DiscountDTO.of(discountType, discountValue, currency);
                        mapItemDiscount.put("_allItem_", discountDTO);
                    } else {
                        mapItemDiscount.put("_allItem_", null);
                    }
                }
                itemPriceDTOStream.forEach(itemPriceDTO -> {
                    DiscountDTO discountDTO = mapItemDiscount.get(itemPriceDTO.getItemCode());
                    if (discountDTO == null) {
                        discountDTO = mapItemDiscount.get("_allItem_");
                    }
                    BigDecimal priceAfterDiscount;
                    String discountType = null;
                    BigDecimal discountValue = null;
                    if (discountDTO != null && discountDTO.getType() != null) {
                        discountType = discountDTO.getType();
                        BigDecimal price = itemPriceDTO.getPrice();
                        discountValue = discountDTO.getValue();  // percent hoặc amount hoặc fix
                        switch (discountType) {
                            case "percent": {
                                // value = 10 → 10%
                                BigDecimal rate = discountValue.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
                                BigDecimal discount = price.multiply(rate);
                                BigDecimal after = price.subtract(discount);
                                priceAfterDiscount = after.max(BigDecimal.ZERO);
                                break;
                            }
                            case "amount": {
                                // value = amount to subtract
                                BigDecimal after = price.subtract(discountValue);
                                priceAfterDiscount = after.max(BigDecimal.ZERO);
                                break;
                            }
                            case "fix": {
                                // value = final price
                                priceAfterDiscount = discountValue.max(BigDecimal.ZERO);
                                break;
                            }
                            default:
                                throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
                        }

                    } else priceAfterDiscount = itemPriceDTO.getPrice();
                    PriceConditionDetail priceConditionDetail = PriceConditionDetail.of(priceCondition.getCompanyId(), priceCondition.getCode(),
                            itemPriceDTO.getId(), itemPriceDTO.getItemCode(), discountType, discountValue, itemPriceDTO.getCurrency(), priceAfterDiscount);
                });
            }
        }
        repo.deleteByPriceConditionCode(priceCondition.getCompanyId(), priceCondition.getCode());
//        repo.saveAll(mappings);
    }
}
