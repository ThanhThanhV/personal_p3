package com.xdp.so.service.condition;

import com.xdp.condition.sdk.dto.ConditionDTO;
import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.so.model.condition.Condition;
import com.xdp.so.model.condition.ConditionType;
import com.xdp.so.repository.condition.ConditionRepo;
import com.xdp.so.repository.condition.ConditionTypeRepo;
import com.xdp.so.service.EventService;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.scm_so.sdk.utils.MapUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class ConditionService {

    @Autowired
    private ConditionRepo repo;
    @Autowired
    private ConditionTypeRepo conditionTypeRepo;
    @Autowired
    private EventService eventService;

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
        boolean check = ObjectUtils.compare(condition.getParentId(), request.getParentId()) != 0;
        condition.setCode(request.getCode());
        condition.setName(request.getName());
        condition.setConditionType(request.getConditionType());
        condition.setApplication(request.getApplication());
        condition.setUpdateBy(context.getRequester());
        condition.setModifiedDate(context.getRequestTime());
        condition.setParentId(request.getParentId());
        condition.setDescription(request.getDescription());
        setPath(context, condition);
        repo.save(condition);
        if (check) {
            repo.updatePathByConditionId(context.getCompanyId(), condition.getId());
        }
        return condition.toDTO();
    }

    public Page<ConditionDTO> search(RequestContext context, String application, String conditionType, String search, Integer status, Pageable pageable) {
        if (!search.equals("#")) search = "%" + search + "%";
        return repo.search(context.getCompanyId(), application, conditionType, search, status, pageable);
    }

    public Object getList(RequestContext context, String application, String conditionType, String search, Integer status) throws Exception {
        if (!search.equals("#")) search = "%" + search + "%";
        ConditionType ct = conditionTypeRepo.findByCompanyIdAndCodeAndApplication(context.getCompanyId(), conditionType, application).orElseThrow(() -> new EntityNotFoundException(ConditionType.class));
        if (ct.getSourceType().equals("custom")) {
            return repo.getList(context.getCompanyId(), application, conditionType, search, status);
        } else {
            Map<String, Object> configs = ct.getConfigs();
            String apiCode = MapUtils.getString(configs, "apiCode");
            if (apiCode == null) throw new BusinessException("apiCode-invalid");
            return eventService.getListConditionByEvenCode(context.getCompanyId(), context.getRequester(), apiCode);
        }
    }

    private void setPath(RequestContext context, Condition condition) {
        if (condition.getParentId() != null) {
            Condition conditionParent = repo.findByCompanyIdAndId(context.getCompanyId(), condition.getParentId()).orElseThrow(() -> new EntityNotFoundException(Condition.class, condition.getParentId()));
            condition.setPath(conditionParent.getPath() + "." + condition.getId());
        } else {
            condition.setPath(condition.getId().toString());
        }
    }

    private void valid(RequestContext context, ConditionDTO request) {
        if (request.getCode() == null) throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (request.getName() == null) throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
        if (request.getApplication() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.not_blank_application);
        if (request.getConditionType() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.condition_type_invalid);
        ConditionType conditionType = conditionTypeRepo.findByCompanyIdAndCodeAndApplication(context.getCompanyId(), request.getConditionType(), request.getApplication()).orElseThrow(() -> new EntityNotFoundException(ConditionType.class));
        if (!conditionType.getSourceType().equals("custom"))
            throw new BusinessException(ApplicationConstants.ValidationCode.condition_type_api_cant_not_create);
    }

    private void validCreate(RequestContext context, Long id, ConditionDTO request) {
        valid(context, request);
        if (repo.existsCode(context.getCompanyId(), request.getCode(), id, request.getConditionType(), request.getApplication())) {
            throw new BusinessException(ApplicationConstants.ValidationCode.code_is_existed);
        }
    }

    public Map<String, List<ConditionDTO>> getConditionByFieldKeys(RequestContext context, Set<String> fieldKeys) {
        Map<String, List<ConditionDTO>> result = new HashMap<>();
        List<ConditionTypeDTO> listConditionType = conditionTypeRepo.getByFieldKeyActive(context.getCompanyId(), fieldKeys);
        Set<String> fieldCodeCustom = new HashSet<>();
        listConditionType.forEach(conditionTypeDTO -> {
            if (conditionTypeDTO.getSourceType().equals("api")) {
                Map<String, Object> configs = conditionTypeDTO.getConfigs();
                String apiCode = MapUtils.getString(configs, "apiCode");
                if (apiCode != null) {
                    try {
                        List<ConditionDTO> conditions = eventService.getListConditionByEvenCode(context.getCompanyId(), context.getRequester(), apiCode);
                        result.put(conditionTypeDTO.getFieldKey(), conditions);
                    } catch (Exception e) {
                        log.error("getConditionByFieldKeys error", e);
                    }
                }
            } else {
                fieldCodeCustom.add(conditionTypeDTO.getFieldKey());
            }
        });
        repo.getByFieldKeyAvailable(context.getCompanyId(), fieldCodeCustom).forEach(condition -> {
            result.computeIfAbsent(condition.getFieldKey(), k -> new ArrayList<>()).add(condition);
        });
        return result;
    }
}
