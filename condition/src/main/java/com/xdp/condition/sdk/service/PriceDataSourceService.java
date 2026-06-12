package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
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
public class PriceDataSourceService {

    @Autowired
    private PriceDataSourceRepo repo;

    public PriceDataSource findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, id));
    }

    public PriceDataSource create(RequestContext context, PriceDataSourceDTO dto) {
        valid(context, -1L, dto);
        return repo.save(PriceDataSource.of(context, dto));
    }

    public PriceDataSource update(RequestContext context, Long id, PriceDataSourceDTO dto) {
        valid(context, id, dto);
        PriceDataSource entity = findById(context, id);
        entity.update(context, dto);
        return repo.save(entity);
    }

    public PriceDataSource deactivate(RequestContext context, Long id) {
        PriceDataSource entity = findById(context, id);
        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        return repo.save(entity);
    }

    public List<PriceDataSource> getList(RequestContext context, Map<String, Object> request) {
        Integer status = MapConditionUtils.getInteger(request, "status", -1);
        if (status != null && status != -1) {
            return repo.findByCompanyIdAndStatus(context.getCompanyId(), status);
        }
        return repo.findByCompanyIdAndStatus(context.getCompanyId(), ConditionConstants.ENTITY_ACTIVE);
    }

    private void valid(RequestContext context, Long id, PriceDataSourceDTO dto) {
        if (ObjectUtils.isEmpty(dto.getSourceCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        }
        if (ObjectUtils.isEmpty(dto.getSourceName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        }
        if (repo.existsByCompanyIdAndSourceCodeAndIdNot(context.getCompanyId(), dto.getSourceCode(), id)) {
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
        }
    }
}
