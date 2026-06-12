package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.model.PriceDataSourceField;
import com.xdp.condition.sdk.repository.PriceDataSourceFieldRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.List;
import java.util.Map;

@Service
public class PriceDataSourceFieldService {

    @Autowired
    private PriceDataSourceFieldRepo repo;

    public PriceDataSourceField findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSourceField.class, id));
    }

    public PriceDataSourceField create(RequestContext context, PriceDataSourceFieldDTO dto) {
        valid(dto);
        return repo.save(PriceDataSourceField.of(context, dto));
    }

    public PriceDataSourceField update(RequestContext context, Long id, PriceDataSourceFieldDTO dto) {
        valid(dto);
        PriceDataSourceField entity = findById(context, id);
        entity.update(context, dto);
        return repo.save(entity);
    }

    public PriceDataSourceField deactivate(RequestContext context, Long id) {
        PriceDataSourceField entity = findById(context, id);
        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        return repo.save(entity);
    }

    public List<PriceDataSourceField> getList(RequestContext context, Map<String, Object> request) {
        Long priceDataSourceId = MapConditionUtils.getLong(request, "priceDataSourceId", null);
        Integer status = MapConditionUtils.getInteger(request, "status", -1);

        if (priceDataSourceId != null && status != null && status != -1) {
            return repo.findByPriceDataSourceIdAndStatus(priceDataSourceId, status);
        }
        if (priceDataSourceId != null) {
            return repo.findByPriceDataSourceId(priceDataSourceId);
        }
        return List.of();
    }

    private void valid(PriceDataSourceFieldDTO dto) {
        if (ObjectUtils.isEmpty(dto.getPriceDataSourceId())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_ref_id);
        }
        if (ObjectUtils.isEmpty(dto.getFieldKey())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        }
        if (ObjectUtils.isEmpty(dto.getFieldName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        }
        if (repo.existsByPriceDataSourceIdAndFieldKeyAndIdNot(
                dto.getPriceDataSourceId(), dto.getFieldKey(),
                dto.getId() != null ? dto.getId() : -1L)) {
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
        }
    }
}
