package com.xdp.so.service.condition;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.PriceConditionDTO;
import com.xdp.so.model.condition.PriceCondition;
import com.xdp.so.observer.event.PriceConditionEvent;
import com.xdp.so.repository.condition.PriceConditionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.MapUtils;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditOverride;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
@Slf4j
public class PriceConditionService {

    @Autowired
    private PriceConditionRepo repo;
    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;

    public PriceConditionDTO getById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).map(PriceCondition::toDTO).orElseThrow(() -> new EntityNotFoundException(PriceCondition.class, id));
    }

    public PriceConditionDTO create(RequestContext context, PriceConditionDTO condition) {
        valid(context, condition);
        PriceCondition priceCondition = PriceCondition.ofCreate(context, condition);
        repo.save(priceCondition);
        PriceConditionEvent event = new PriceConditionEvent(this, priceCondition);
        applicationEventPublisher.publishEvent(event);
        return priceCondition.toDTO();
    }

    public void valid(RequestContext context, PriceConditionDTO condition) {
        if (condition.getCode() == null) throw new BusinessException(ApplicationConstants.ValidationCode.code_invalid);
        if (condition.getName() == null) throw new BusinessException(ApplicationConstants.ValidationCode.name_invalid);
        if (condition.getConfig() == null || condition.getConfig().isEmpty()) {
            throw new BusinessException(ApplicationConstants.ValidationCode.config_invalid);
        }
//        if (condition.getDiscountScope() == null) throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
//        if (condition.getDiscountType() == null)
//            throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
//        switch (condition.getDiscountType()) {
//            case "amount":
//            case "fix": {
//                if (condition.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0)
//                    throw new BusinessException(ApplicationConstants.ValidationCode.discount_value_invalid);
//                break;
//            }
//            case "percent": {
//                if (condition.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0 || condition.getDiscountValue().compareTo(BigDecimal.valueOf(100L)) > 0)
//                    throw new BusinessException(ApplicationConstants.ValidationCode.discount_value_invalid);
//                break;
//            }
//            default:
//                throw new BusinessException(ApplicationConstants.ValidationCode.discount_type_invalid);
//        }
    }

    public PriceConditionDTO update(RequestContext context, Long id, PriceConditionDTO condition) {
        PriceCondition priceCondition = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(PriceCondition.class, id));
        if(priceCondition.getStatus().equals(ApplicationConstants.STATUS_NEW)) throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
        priceCondition.setName(condition.getName());
        priceCondition.setFromDate(condition.getFromDate());
        priceCondition.setToDate(condition.getToDate());
        priceCondition.setStatus(condition.getStatus());
        priceCondition.setConfig(condition.getConfig());
        repo.save(priceCondition);
        PriceConditionEvent event = new PriceConditionEvent(this, priceCondition);
        applicationEventPublisher.publishEvent(event);
        return priceCondition.toDTO();
    }

    public Page<PriceConditionDTO> search(RequestContext context, Map<String, Object> request, Pageable pageable) {
        String keyword = MapUtils.getQueryLikeParam(request, "keyword");
        String discountType = MapUtils.getString(request, "discountType","#");
        Integer status = MapUtils.getInteger(request, "status", -1);
        return repo.search(context.getCompanyId(),keyword,status,discountType,pageable);
    }
}
