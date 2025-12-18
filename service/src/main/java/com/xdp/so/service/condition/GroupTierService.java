package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MapUtils;
import com.xdp.scm_so.sdk.dto.GroupTierDTO;
import com.xdp.so.model.condition.GroupTier;
import com.xdp.so.repository.condition.GroupTierRepo;
import com.xdp.so.utils.ApplicationConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class GroupTierService {

    @Autowired
    private GroupTierRepo repo;

    public GroupTierDTO getById(RequestContext context, Long id) {
        GroupTier group = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(GroupTier.class, id));
        return group.toDTO();
    }

    private void valid(RequestContext context, String type, Long id, GroupTierDTO dto) {
        if (dto.getCode() == null) throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (dto.getName() == null) throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
        if (dto.getLevel() == null) dto.setLevel(0);
        if (repo.existsByCompanyIdAndCodeAndIdIsNot(context.getCompanyId(), dto.getCode(), id, type)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.code_is_existed);
        }
    }

    public GroupTierDTO create(RequestContext context, String type, GroupTierDTO dto) {
        valid(context, type, null, dto);
        GroupTier group = GroupTier.of(context, type, dto);
        repo.save(group);
        return group.toDTO();
    }

    public GroupTierDTO update(RequestContext context, String type, Long id, GroupTierDTO dto) {
        valid(context, type, id, dto);
        GroupTier group = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(GroupTier.class, id));
        group.setName(dto.getName());
        group.setDescription(dto.getDescription());
        group.setStatus(dto.getStatus());
        group.setLevel(dto.getLevel());
        group.setUpdateBy(context.getRequester());
        group.setModifiedDate(new Date());
        group.setStatus(dto.getStatus() != null ? dto.getStatus() : group.getStatus());
        repo.save(group);
        return group.toDTO();
    }

    public Page<GroupTier> search(RequestContext context, String type, Map<String, Object> request, Pageable pageable) {
        Integer status = MapUtils.getInteger(request, "status", -1);
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer level = com.xdp.so.utils.MapUtils.getInteger(request, "level", -1);
        return repo.search(context.getCompanyId(), status, search, level, type, pageable);
    }

    public List<GroupTier> getList(RequestContext context, String type, Map<String, Object> request) {
        Integer status = MapUtils.getInteger(request, "status", -1);
        String search = MapUtils.getQueryLikeParam(request, "search");
        Integer level = com.xdp.so.utils.MapUtils.getInteger(request, "level", -1);
        return repo.getList(context.getCompanyId(), status, search, level, type);
    }
}
