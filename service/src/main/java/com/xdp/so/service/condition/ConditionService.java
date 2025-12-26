package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.ConditionDTO;
import com.xdp.so.model.condition.Condition;
import com.xdp.so.repository.condition.ConditionRepo;
import com.xdp.so.repository.condition.ConditionTypeRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ConditionService {

    @Autowired
    private ConditionRepo repo;
    @Autowired
    private ConditionTypeRepo conditionTypeRepo;

    public ConditionDTO findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(Condition.class, id)).toDTO();
    }

    public ConditionDTO create(RequestContext context, ConditionDTO request) {
        valid(context, request);
        Condition condition = Condition.ofCreate(context, request);
        setPath(context, condition);
        repo.save(condition);
        return condition.toDTO();
    }

    public ConditionDTO update(RequestContext context, Long id, ConditionDTO request) {
        valid(context, request);
        Condition condition = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(Condition.class, id));
        if (!condition.getSourceType().equals("create"))
            throw new BusinessException(ApplicationConstants.ValidationCode.cant_update_source_type_sync);
        boolean check = ObjectUtils.compare(condition.getParentId(), request.getParentId()) != 0;
        condition.setCode(request.getCode());
        condition.setName(request.getName());
        condition.setConditionType(request.getConditionType());
        condition.setApplication(request.getApplication());
        condition.setUpdateBy(context.getRequester());
        condition.setModifiedDate(context.getRequestTime());
        condition.setParentId(request.getParentId());
        setPath(context, condition);
        repo.save(condition);
        if (check) {
            repo.updatePathByConditionId(context.getCompanyId(), condition.getId());
        }
        return condition.toDTO();
    }

    public Page<ConditionDTO> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String application = MapUtils.getString(request, "application", "#");
        String conditionType = MapUtils.getString(request, "conditionType", "#");
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.search(context.getCompanyId(), application, conditionType, search, status, pageable);
    }

    public List<ConditionDTO> getList(RequestContext context, Map<String, Object> request) {
        String application = MapUtils.getString(request, "application", "#");
        String conditionType = MapUtils.getString(request, "conditionType", "#");
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.getList(context.getCompanyId(), application, conditionType, search, status);
    }

    private void setPath(RequestContext context, Condition condition) {
        if (condition.getParentId() != null) {
            Condition conditionParent = repo.findByCompanyIdAndId(context.getCompanyId(), condition.getParentId()).orElseThrow(() -> new EntityNotFoundException(Condition.class, condition.getParentId()));
            condition.setPath(conditionParent.getPath() + "." + condition.getId());
        } else {
            condition.setPath(condition.getId().toString());
        }
    }

    public void syncData(RequestContext context, ConditionDTO request) {
        validSync(context, request);
        Optional<Condition> optional = repo.findByCompanyIdAndBusinessKeyAndApplicationAndConditionType(context.getCompanyId(), request.getBusinessKey(), request.getApplication(), request.getConditionType());
        Condition condition;
        if (optional.isPresent()) {
            condition = optional.get();
        } else {

        }
    }

    private void validSync(RequestContext context, ConditionDTO request) {
        valid(context, request);
        if (request.getBusinessKey() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.business_key_invalid);
        if (repo.existsCodeByBusinessKey(context.getCompanyId(), request.getCode(), request.getBusinessKey(), request.getConditionType(), request.getApplication())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.code_is_existed);
        }
    }

    private void valid(RequestContext context, ConditionDTO request) {
        if (request.getCode() == null) throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (request.getName() == null) throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
        if (request.getApplication() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.not_blank_application);
        if (request.getConditionType() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.condition_type_invalid);
        if (!conditionTypeRepo.existsCodeAndApp(context.getCompanyId(), request.getConditionType(), request.getApplication(), -1L)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.condition_type_invalid);
        }

    }

    private void validCreate(RequestContext context, Long id, ConditionDTO request) {
        valid(context, request);
        if (repo.existsCode(context.getCompanyId(), request.getCode(), id, request.getConditionType(), request.getApplication())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.code_is_existed);
        }
    }
}
