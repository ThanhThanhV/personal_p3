package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.GroupTierEntityDTO;
import com.xdp.so.model.condition.GroupTierEntity;
import com.xdp.so.repository.condition.GroupTierEntityRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class GroupTierEntityService {

    @Autowired
    private GroupTierEntityRepo repo;

    public Object create(RequestContext context, GroupTierEntityDTO request) {
        valid(context, request.getGroupTierId(), request);
        if (request.getEntityCode() instanceof String entityCode) {
            GroupTierEntity groupTierEntity = GroupTierEntity.of(context, request, entityCode);
            repo.save(groupTierEntity);
            return groupTierEntity;
        } else if (request.getEntityCode() instanceof List<?> entityCodes) {
            List<GroupTierEntity> listSave = new ArrayList<>();
            entityCodes.forEach(code -> {
                GroupTierEntity groupTierEntity = GroupTierEntity.of(context, request, code.toString());
                listSave.add(groupTierEntity);
            });
            return repo.saveAll(listSave);
        }
        throw new BusinessException(ApplicationConstants.ValidationCode.entity_code_invalid);
    }

    public GroupTierEntity update(RequestContext context, Long id, GroupTierEntityDTO request) {
        GroupTierEntity entity = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(GroupTierEntity.class, id));
        if (entity.getStatus().equals(ApplicationConstants.ENTITY_INACTIVE)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.group_tier_entity_status_inactive_cant_change);
        }
        if (repo.checkExistEntityFromTo(context.getCompanyId(), entity.getGroupTierId(), entity.getId(), request.getFromDate(), request.getToDate(), ApplicationConstants.ENTITY_ACTIVE)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.from_to_date_invalid);
        }
        entity.setToDate(request.getToDate());
        entity.setStatus(request.getStatus());
        entity.setModifiedDate(new Date());
        entity.setUpdateBy(context.getRequester());
        return repo.save(entity);
    }

    public Page<GroupTierEntity> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        Long groupTierId = MapUtils.getLong(request, "groupTierId", -1L);
        String entityCode = MapUtils.getString(request, "entityCode", "#");
        return repo.search(context.getCompanyId(), groupTierId, entityCode, pageable);
    }

    public List<GroupTierEntity> getList(RequestContext context, Map<String, Object> request) {
        Long groupTierId = MapUtils.getLong(request, "groupTierId", -1L);
        String entityCode = MapUtils.getString(request, "entityCode", "#");
        return repo.getList(context.getCompanyId(), groupTierId, entityCode);
    }

    private void valid(RequestContext context, Long groupTierId, GroupTierEntityDTO dto) {
        if (groupTierId == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.group_tier_id_invalid);
        if (dto.getEntityCode() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.entity_code_invalid);
        if (dto.getFromDate() == null)
            throw new BusinessException(ApplicationConstants.ValidationCode.from_date_invalid);
        if (dto.getToDate() != null && dto.getToDate().before(dto.getFromDate()))
            throw new BusinessException(ApplicationConstants.ValidationCode.from_to_date_invalid);
        List<String> entityCodes = new ArrayList<>();
        if(dto.getEntityCode() instanceof String entityCode){
            entityCodes.add(entityCode);
        }else if(dto.getEntityCode() instanceof List<?> e){
            entityCodes.addAll(e.stream().map(Object::toString).toList());
        }
        if (repo.checkExistEntityFromTo(context.getCompanyId(), groupTierId, entityCodes, dto.getFromDate(), dto.getToDate(), ApplicationConstants.ENTITY_ACTIVE)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.group_tier_entity_invalid);
        }
    }
}
