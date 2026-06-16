package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.model.PriceDataSourceField;
import com.xdp.condition.sdk.repository.PriceDataSourceFieldRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.time.Instant;
import java.util.ArrayList;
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
        if (priceDataSourceId == null) return List.of();

        Integer status    = MapConditionUtils.getInteger(request, "status", ConditionConstants.ACTIVE);
        Boolean isBase    = request.containsKey("isBase")    ? (Boolean) request.get("isBase")    : null;
        Boolean isFormula = request.containsKey("isFormula") ? (Boolean) request.get("isFormula") : null;
        String  type      = request.containsKey("type")      ? (String)  request.get("type")      : null;

        Specification<PriceDataSourceField> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("companyId"), context.getCompanyId()));
            predicates.add(cb.equal(root.get("priceDataSourceId"), priceDataSourceId));
            if (status != null && status != ConditionConstants.ALL_STATUSES) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (isBase    != null) predicates.add(cb.equal(root.get("isBase"),    isBase));
            if (isFormula != null) predicates.add(cb.equal(root.get("isFormula"), isFormula));
            if (type      != null) predicates.add(cb.equal(root.get("type"),      type));
            query.orderBy(cb.asc(root.get("priority")), cb.asc(root.get("createDate")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return repo.findAll(spec);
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
