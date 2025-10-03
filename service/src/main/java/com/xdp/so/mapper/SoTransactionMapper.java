package com.xdp.so.mapper;

import com.xdp.lib.utils.MapperUtils;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.so.dto.RequestContext;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.utils.ApplicationConstants;

import java.util.List;
import java.util.stream.Collectors;

public class SoTransactionMapper {

    public static SoTransaction create(RequestContext context, Long soHeaderId, SoTransactionDTO dto) {
        return SoTransaction.builder()
                .id(SnowflakeId.getInstance().nextId())
                .soHeaderId(soHeaderId)
                .itemId(dto.getItemId())
                .itemName(dto.getItemName())
                .siteId(dto.getSiteId())
                .warehouseId(dto.getWarehouseId())
                .unit(dto.getUnit())
                .quantity(dto.getQuantity())
                .unitCost(dto.getUnitCost())
                .totalAmount(dto.getTotalAmount())
                .discount(dto.getDiscount())
                .totalAmountDiscount(dto.getTotalAmountDiscount())
                .description(dto.getDescription())
                .companyId(context.getCompanyId())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }

    public static SoTransaction update(RequestContext context, SoTransaction entity, SoTransactionDTO dto) {
        entity.setItemId(dto.getItemId());
        entity.setItemName(dto.getItemName());
        entity.setSiteId(dto.getSiteId());
        entity.setWarehouseId(dto.getWarehouseId());
        entity.setUnit(dto.getUnit());
        entity.setQuantity(dto.getQuantity());
        entity.setUnitCost(dto.getUnitCost());
        entity.setTotalAmount(dto.getTotalAmount());
        entity.setDiscount(dto.getDiscount());
        entity.setTotalAmountDiscount(dto.getTotalAmountDiscount());
        entity.setDescription(dto.getDescription());

        // Audit
        entity.setModifiedDate(context.getRequestTime());
        entity.setUpdateBy(context.getRequester());

        return entity;
    }

    public static SoTransactionDTO toDTO(SoTransaction entity) {
        return MapperUtils.map(entity, new SoTransactionDTO());
    }

    public static List<SoTransactionDTO> toDTOs(List<SoTransaction> entities) {
        return entities.stream().map(SoTransactionMapper::toDTO).collect(Collectors.toList());
    }

}
