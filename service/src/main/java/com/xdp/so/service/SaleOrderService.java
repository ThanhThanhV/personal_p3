package com.xdp.so.service;

import com.xdp.condition.sdk.dto.PromotionScore;
import com.xdp.condition.sdk.service.PromotionRuleService;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.request.SaleOrderSearch;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.model.SaleOrder;
import com.xdp.so.model.SaleOrderItem;
import com.xdp.so.repository.SaleOrderRepo;
import com.xdp.so.service.support.SupportService;
import com.xdp.so.utils.ApplicationConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SaleOrderService {

    @Autowired
    private SaleOrderRepo repo;
    @Autowired
    private SupportService supportService;
    @Autowired
    private SaleOrderItemService saleOrderItemService;
    @Autowired
    private PromotionRuleService promotionRuleService;

    public SaleOrderDTO getById(RequestContext context, Long id) {
        return repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(SaleOrder.class, id)).toDTO();
    }

    public SaleOrderDTO create(RequestContext context, SaleOrderDTO dto) {
        String code = supportService.generateCode(context, ApplicationConstants.EntityType.do_header);
        SaleOrder saleOrder = SaleOrder.of(context, code, dto);
        return repo.save(saleOrder).toDTO();
    }

    public SaleOrderDTO update(RequestContext context, Long id, SaleOrderDTO dto) {
        if (saleOrderItemService.existsBySaleOrderId(id)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.cant_update_sale_order_when_items_existed);
        }
        SaleOrder saleOrder = repo.findByCompanyIdAndId(context.getCompanyId(), id).orElseThrow(() -> new EntityNotFoundException(SaleOrder.class, id));
        if (!saleOrder.getStatus().equals(ApplicationConstants.ENTITY_DRAFT)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
        }
        saleOrder.update(context, dto);
        return repo.save(saleOrder).toDTO();
    }

    public Page<SaleOrderDTO> search(RequestContext context, SaleOrderSearch search, Pageable pageable) {
        return repo.search(context.getCompanyId(), context.getRequester(), search.getKeyword(), search.getSoTypes(), search.getFromDate(), search.getToDate(), search.getStatuses(), search.getStatusWork(), pageable);
    }

    public List<PromotionScore> getPromotionRuleBySaleOrderId(RequestContext context, Long saleOrderId) {
        SaleOrder saleOrder = repo.findByCompanyIdAndId(context.getCompanyId(), saleOrderId).orElseThrow(() -> new EntityNotFoundException(SaleOrder.class, saleOrderId));
        Map<String, Object> data = saleOrder.getData();
        List<PromotionScore> promotionScores = promotionRuleService.getPriority(context, data);
        return promotionScores;
    }
}
