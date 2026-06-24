package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceDataSourceDTO;
import com.xdp.condition.sdk.dto.PriceDataSourceFieldDTO;
import com.xdp.condition.sdk.model.PriceDataSource;
import com.xdp.condition.sdk.model.PriceDataSourceField;
import com.xdp.condition.sdk.repository.PriceDataSourceFieldRepo;
import com.xdp.condition.sdk.repository.PriceDataSourceRepo;
import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.MapConditionUtils;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PriceDataSourceService {

    @Autowired
    private PriceDataSourceRepo repo;

    @Autowired
    private PriceDataSourceFieldRepo fieldRepo;

    public PriceDataSource findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PriceDataSource.class, id));
    }

    @Transactional
    public PriceDataSource create(RequestContext context, PriceDataSourceDTO dto) {
        valid(context, -1L, dto);
        PriceDataSource source = repo.save(PriceDataSource.of(context, dto));
        List<PriceDataSourceField> fields = new ArrayList<>();
        if (!ObjectUtils.isEmpty(dto.getFields())) {
            for (PriceDataSourceFieldDTO fieldDTO : dto.getFields()) {
                fieldDTO.setPriceDataSourceId(source.getId());
                fields.add(fieldRepo.save(PriceDataSourceField.of(context, fieldDTO)));
            }
        }
        source.setFields(fields);
        return source;
    }

    @Transactional
    public PriceDataSource update(RequestContext context, Long id, PriceDataSourceDTO dto) {
        valid(context, id, dto);
        PriceDataSource entity = findById(context, id);
        if (!entity.getSourceCode().equals(dto.getSourceCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_change_code);
        }
        entity.update(context, dto);
        PriceDataSource saved = repo.save(entity);
        if (!ObjectUtils.isEmpty(dto.getFields())) {
            for (PriceDataSourceFieldDTO fieldDTO : dto.getFields()) {
                fieldDTO.setPriceDataSourceId(id);
                if (fieldDTO.getId() != null) {
                    fieldRepo.findById(fieldDTO.getId()).ifPresent(field -> {
                        field.update(context, fieldDTO);
                        field.setStatus(ConditionConstants.ACTIVE);
                        fieldRepo.save(field);
                    });
                } else {
                    fieldRepo.findByPriceDataSourceIdAndFieldKey(id, fieldDTO.getFieldKey())
                            .ifPresentOrElse(
                                    field -> { field.update(context, fieldDTO); fieldRepo.save(field); },
                                    () -> fieldRepo.save(PriceDataSourceField.of(context, fieldDTO))
                            );
                }
            }
        }
        saved.setFields(fieldRepo.findByPriceDataSourceIdAndStatus(id,ConditionConstants.ACTIVE));
        return saved;
    }

    public PriceDataSource findByIdWithFields(RequestContext context, Long id) {
        PriceDataSource source = findById(context, id);
        source.setFields(fieldRepo.findByPriceDataSourceIdAndStatus(id,ConditionConstants.ACTIVE));
        return source;
    }

    public List<PriceDataSource> getAll(RequestContext context, Integer status) {
        List<PriceDataSource> list = repo.findByCompanyIdAndStatusOrderByModifiedDateDesc(
                context.getCompanyId(),
                status != null ? status : 1
        );
        list.forEach(ds -> ds.setFields(fieldRepo.findByPriceDataSourceIdAndStatus(ds.getId(), ConditionConstants.ACTIVE)));
        return list;
    }

    public Page<PriceDataSource> getList(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String keyword = (String) request.get("keyword");
        Page<PriceDataSource> page = (keyword == null || keyword.isBlank())
                ? repo.findByCompanyIdOrderByModifiedDateDesc(context.getCompanyId(), pageable)
                : repo.search(context.getCompanyId(), keyword, pageable);
        page.forEach(s -> s.setFields(fieldRepo.findByPriceDataSourceIdAndStatus(s.getId(), ConditionConstants.ACTIVE)));
        return page;
    }

    private void valid(RequestContext context, Long id, PriceDataSourceDTO dto) {
        if (ObjectUtils.isEmpty(dto.getSourceCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_code);
        }
        if (dto.getSourceCode().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.price_data_source_source_code_too_long);
        if (ObjectUtils.isEmpty(dto.getSourceName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_blank_name);
        }
        if (dto.getSourceName().length() > 255)
            throw new BusinessException(ConditionConstants.ValidationCode.price_data_source_source_name_too_long);
        if (repo.existsByCompanyIdAndSourceCodeAndIdNot(context.getCompanyId(), dto.getSourceCode(), id)) {
            throw new BusinessException(ConditionConstants.ValidationCode.exists_code);
        }
        if (dto.getStatus() != null
                && dto.getStatus() != ConditionConstants.ENTITY_ACTIVE
                && dto.getStatus() != ConditionConstants.ENTITY_INACTIVE) {
            throw new BusinessException(ConditionConstants.ValidationCode.not_support_status);
        }
    }
}
