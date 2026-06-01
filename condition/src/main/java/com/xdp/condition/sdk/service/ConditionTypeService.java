package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.condition.sdk.model.ConditionType;
import com.xdp.condition.sdk.repository.ConditionTypeRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ConditionTypeService {
    @Autowired
    private ConditionTypeRepo repo;

    public ConditionType findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(ConditionType.class, id));
    }

    public ConditionType create(RequestContext context, ConditionTypeDTO request) {
        valid(context, -1L, request);
        ConditionType conditionType = ConditionType.of(context, request);
        return repo.save(conditionType);
    }

    public ConditionType update(RequestContext context, Long id, ConditionTypeDTO request) {
        valid(context, id, request);
        ConditionType conditionType = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(ConditionType.class, id));
        conditionType.setCode(request.getCode());
        conditionType.setName(request.getName());
        conditionType.setFieldKey(request.getFieldKey());
        conditionType.setUpdateBy(context.getRequester());
        conditionType.setModifiedDate(Instant.now());
        conditionType.setConfigs(request.getConfigs());
        conditionType.setTags(request.getTags());
        conditionType.setStatus(Optional.of(request.getStatus()).orElse(conditionType.getStatus()));
        return repo.save(conditionType);
    }

    public List<ConditionType> getList(RequestContext context, Map<String, Object> request) {
        Integer status = MapConditionUtils.getInteger(request, "status", -1);
        String search = MapConditionUtils.getQueryLikeParam(request, "search");
        List<String> tags = MapConditionUtils.getObjectToList(request, "tags");
        if (tags == null) tags = new ArrayList<>();
        String tagsString = tags.stream().collect(Collectors.joining(",", "{", "}"));
        return repo.getList(context.getCompanyId(), search, status, tagsString);
    }

    public Page<ConditionType> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        Integer status = MapConditionUtils.getInteger(request, "status", -1);
        String keyword = MapConditionUtils.getString(request, "keyword");
        if (ObjectUtils.isEmpty(keyword)) {
            keyword = "#";
        } else {
            keyword = "%" + keyword.trim().toLowerCase() + "%";
        }
        List<String> tags = MapConditionUtils.getObjectToList(request, "tags");
        if (tags == null) tags = new ArrayList<>();
        String tagsString = tags.stream().collect(Collectors.joining(",", "{", "}"));
        return repo.search(context.getCompanyId(), keyword, status, tagsString, pageable);
    }

    private void valid(RequestContext context, Long id, ConditionTypeDTO request) {
        if (request.getCode() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.code_invalid);
        if (request.getName() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.name_invalid);
//        if (request.getOperatorSupport() == null || request.getOperatorSupport().isEmpty()) {
//            throw new BusinessException(ConditionConstants.ValidationCode.operator_support_invalid);
//        }
        if (request.getApplication() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_application);
        if (repo.existsCodeAndApp(context.getCompanyId(), request.getCode(), request.getApplication(), id)) {
            throw new BusinessException(ConditionConstants.ValidationCode.code_is_existed);
        }
        if (request.getFieldKey() == null)
            throw new BusinessException(ConditionConstants.ValidationCode.field_key_invalid);
        if (repo.existsFieldKey(context.getCompanyId(), request.getFieldKey(), id)) {
            throw new BusinessException(ConditionConstants.ValidationCode.field_key_invalid);
        }
    }
}
