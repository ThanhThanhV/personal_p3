package com.xdp.condition.sdk.service;

import com.xdp.condition.sdk.dto.PriceConditionTypeDTO;
import com.xdp.condition.sdk.model.PriceConditionType;
import com.xdp.condition.sdk.repository.PriceConditionTypeRepo;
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
public class PriceConditionTypeService {

    @Autowired
    private PriceConditionTypeRepo repo;

    public PriceConditionType findById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id)
                .orElseThrow(() -> new EntityNotFoundException(PriceConditionType.class, id));
    }

    public PriceConditionType create(RequestContext context, PriceConditionTypeDTO request) {
        valid(context, -1L, request);
        PriceConditionType entity = PriceConditionType.of(context, request);
        return repo.save(entity);
    }

    public PriceConditionType update(RequestContext context, Long id, PriceConditionTypeDTO request) {
        valid(context, id, request);
        PriceConditionType entity = findById(context, id);
        // TODO: chặn đổi appType/calcType khi đã có PriceRecord/PriceListLine tham chiếu (bổ sung ở Phase 2 - Task 7/8)
        entity.update(context, request);
        return repo.save(entity);
    }

    /** "Lưu & kích hoạt" — tạo/cập nhật rồi chuyển lifecycleStatus sang ACTIVE */
    public PriceConditionType saveAndActivate(RequestContext context, Long id, PriceConditionTypeDTO request) {
        PriceConditionType entity = (id == null || id <= 0)
                ? create(context, request)
                : update(context, id, request);
        entity.activate(context);
        return repo.save(entity);
    }

    public PriceConditionType deactivate(RequestContext context, Long id) {
        PriceConditionType entity = findById(context, id);
        // TODO: chặn deactivate khi còn PricingProcedureStep/PriceListLine active tham chiếu (Task 4/7)
        entity.setStatus(ConditionConstants.ENTITY_INACTIVE);
        entity.setUpdateBy(context.getRequester());
        return repo.save(entity);
    }

    public List<PriceConditionType> getList(RequestContext context, Map<String, Object> request) {
        Integer status = MapConditionUtils.getInteger(request, "status", -1);
        String appType = MapConditionUtils.getString(request, "appType");

        if (!ObjectUtils.isEmpty(appType) && status != null && status != -1) {
            return repo.findByCompanyIdAndStatusAndAppType(context.getCompanyId(), status, appType);
        }
        if (status != null && status != -1) {
            return repo.findByCompanyIdAndStatus(context.getCompanyId(), status);
        }
        return repo.findByCompanyIdAndStatus(context.getCompanyId(), ConditionConstants.ENTITY_ACTIVE);
    }

    private void valid(RequestContext context, Long id, PriceConditionTypeDTO request) {
        if (ObjectUtils.isEmpty(request.getCode())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_code_required);
        }
        if (ObjectUtils.isEmpty(request.getName())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_name_required);
        }
        if (ObjectUtils.isEmpty(request.getAppType())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_app_type_invalid);
        }
        if (ObjectUtils.isEmpty(request.getSide())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_side_required);
        }
        if (ObjectUtils.isEmpty(request.getCalcType())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_calc_type_required);
        }
        if (ObjectUtils.isEmpty(request.getOperator())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_operator_required);
        }
        if (request.getValidFrom() != null && request.getValidTo() != null
                && request.getValidTo().isBefore(request.getValidFrom())) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_valid_to_before_valid_from);
        }
        if (repo.existsByCompanyIdAndCodeAndIdNot(context.getCompanyId(), request.getCode(), id)) {
            throw new BusinessException(ConditionConstants.ValidationCode.price_condition_type_code_exists);
        }
    }
}
