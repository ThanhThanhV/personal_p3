package com.xdp.so.stavian.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.so.stavian.dto.request.StaSoHeaderExtRequest;
import com.xdp.so.stavian.model.StaSoHeaderExt;
import com.xdp.so.stavian.repository.StaSoHeaderExtRepo;
import com.xdp.so.stavian.utils.StavianConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class StaSoHeaderExtService {

    @Autowired
    private StaSoHeaderExtRepo repo;

    @Transactional(readOnly = true)
    public void checkExists(RequestContext context, Long soHeaderId) {
        repo.findByCompanyIdAndSoHeaderId(context.getCompanyId(), soHeaderId).ifPresent(existing -> {
            throw new BusinessException(StavianConstants.ValidationCode.sta_so_header_ext_already_exists);
        });
    }

    @Transactional
    public StaSoHeaderExt create(RequestContext context, Long soHeaderId, StaSoHeaderExtRequest request) {
        checkExists(context, soHeaderId);
        return repo.save(StaSoHeaderExt.of(context, soHeaderId, request));
    }

    @Transactional
    public StaSoHeaderExt update(RequestContext context, Long id, StaSoHeaderExtRequest request) {
        StaSoHeaderExt entity = findById(context, id);
        entity.updateFrom(context, request);
        return repo.save(entity);
    }

    @Transactional(readOnly = true)
    public StaSoHeaderExt findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(StaSoHeaderExt.class, id));
    }

    @Transactional(readOnly = true)
    public StaSoHeaderExt findBySoHeaderId(RequestContext context, Long soHeaderId) {
        return repo.findByCompanyIdAndSoHeaderId(context.getCompanyId(), soHeaderId)
                .orElseThrow(() -> new EntityNotFoundException(StaSoHeaderExt.class, soHeaderId));
    }
}
