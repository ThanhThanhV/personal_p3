package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.ConditionTypeDTO;
import com.xdp.so.model.condition.Condition;
import com.xdp.so.model.condition.ConditionType;
import com.xdp.so.repository.condition.ConditionTypeRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class ConditionTypeService {
    @Autowired
    private ConditionTypeRepo repo;

    public ConditionType findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(ConditionType.class, id));
    }

    public ConditionType create(RequestContext context, ConditionTypeDTO request) {
        valid(context, -1L, request);
        ConditionType conditionType = ConditionType.of(context,request);
        return repo.save(conditionType);
    }

    public ConditionType update(RequestContext context, Long id, ConditionTypeDTO request) {
        valid(context, id, request);
        ConditionType conditionType = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(ConditionType.class, id));
        conditionType.setCode(request.getCode());
        conditionType.setName(request.getName());
//        conditionType.setOperatorSupport(request.getOperatorSupport());
        conditionType.setFieldKey(request.getFieldKey());
        conditionType.setUpdateBy(context.getRequester());
        conditionType.setModifiedDate(new Date());
        conditionType.setConfigs(request.getConfigs());
        return repo.save(conditionType);
    }

    public List<ConditionTypeDTO> getList(RequestContext context, Map<String, Object> request) {
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.getList(context.getCompanyId(), search, status);
    }

    public Page<ConditionTypeDTO> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.search(context.getCompanyId(), search, status, pageable);
    }

    private void valid(RequestContext context, Long id, ConditionTypeDTO request) {
        if (request.getCode() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (request.getName() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
//        if (request.getOperatorSupport() == null || request.getOperatorSupport().isEmpty()) {
//            throw new BusinessException(ApplicationConstants.ValidationCode.operator_support_invalid);
//        }
        if (request.getApplication() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.not_blank_application);
        if (repo.existsCodeAndApp(context.getCompanyId(), request.getCode(), request.getApplication(), id)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.code_is_existed);
        }
        if (request.getFieldKey() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.field_key_invalid);
        if (repo.existsFieldKey(context.getCompanyId(), request.getFieldKey())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.field_key_invalid);
        }
    }
}
