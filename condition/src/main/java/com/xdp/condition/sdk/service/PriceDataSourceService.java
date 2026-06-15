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
        entity.update(context, dto);
        PriceDataSource saved = repo.save(entity);
        if (!ObjectUtils.isEmpty(dto.getFields())) {
            for (PriceDataSourceFieldDTO fieldDTO : dto.getFields()) {
                fieldDTO.setPriceDataSourceId(id);
                if (fieldDTO.getId() != null) {
                    fieldRepo.findById(fieldDTO.getId()).ifPresent(field -> {
                        field.update(context, fieldDTO);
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

    public List<PriceDataSource> getList(RequestContext context, Map<String, Object> request) {
        Integer status     = MapConditionUtils.getInteger(request, "status", null);
        String  sourceCode = request.containsKey("sourceCode") ? (String) request.get("sourceCode") : null;
        String  sourceName = request.containsKey("sourceName") ? (String) request.get("sourceName") : null;
        List<PriceDataSource> list = status != null
                ? repo.findByCompanyIdAndStatus(context.getCompanyId(), status)
                : repo.findByCompanyIdOrderByCreateDateDesc(context.getCompanyId());
        return list.stream()
                .filter(s -> sourceCode == null || (s.getSourceCode() != null && s.getSourceCode().toLowerCase().contains(sourceCode.toLowerCase())))
                .filter(s -> sourceName == null || (s.getSourceName() != null && s.getSourceName().toLowerCase().contains(sourceName.toLowerCase())))
                .peek(s -> s.setFields(fieldRepo.findByPriceDataSourceIdAndStatus(s.getId(), ConditionConstants.ACTIVE)))
                .toList();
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
