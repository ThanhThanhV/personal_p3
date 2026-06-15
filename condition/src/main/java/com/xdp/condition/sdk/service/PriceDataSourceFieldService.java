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

import java.time.Instant;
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

    //Once a field is deactivated, its status cannot be restored via the standard `update` API.
    public PriceDataSourceField deactivate(RequestContext context, Long id) {
        PriceDataSourceField entity = findById(context, id);
        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        entity.setModifiedDate(Instant.now());
        return repo.save(entity);
    }

    public List<PriceDataSourceField> getList(RequestContext context, Map<String, Object> request) {
        Long priceDataSourceId = MapConditionUtils.getLong(request, "priceDataSourceId", null);
        Integer status    = MapConditionUtils.getInteger(request, "status", -1);
        Boolean isBase    = request.containsKey("isBase")    ? (Boolean) request.get("isBase")    : null;
        Boolean isFormula = request.containsKey("isFormula") ? (Boolean) request.get("isFormula") : null;
        String  type      = request.containsKey("type")      ? (String)  request.get("type")      : null;

        String  fieldKey  = request.containsKey("fieldKey")  ? (String) request.get("fieldKey")  : null;
        String  fieldName = request.containsKey("fieldName") ? (String) request.get("fieldName") : null;

        if (priceDataSourceId == null) return List.of();

        // fetch all for source then filter in memory (list is small)
        List<PriceDataSourceField> all = repo.findByPriceDataSourceId(priceDataSourceId);

        return all.stream()
                .filter(f -> isBase    == null || isBase.equals(f.getIsBase()))
                .filter(f -> isFormula == null || isFormula.equals(f.getIsFormula()))
                .filter(f -> type      == null || type.equals(f.getType()))
                .filter(f -> status    == null || status == -1 || status.equals(f.getStatus()))
                .filter(f -> fieldKey  == null || (f.getFieldKey()  != null && f.getFieldKey().toLowerCase().contains(fieldKey.toLowerCase())))
                .filter(f -> fieldName == null || (f.getFieldName() != null && f.getFieldName().toLowerCase().contains(fieldName.toLowerCase())))
                .toList();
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
