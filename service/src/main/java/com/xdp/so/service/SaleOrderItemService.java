/*
package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.EntityNotFoundException;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.scm_so.sdk.dto.SaleOrderDTO;
import com.xdp.scm_so.sdk.dto.SaleOrderItemDTO;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.model.SaleOrder;
import com.xdp.so.model.SaleOrderItem;
import com.xdp.so.repository.SaleOrderItemRepo;
import com.xdp.so.repository.SaleOrderRepo;
import com.xdp.so.utils.ApplicationConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.PublicKey;
import java.util.List;

@Service
public class SaleOrderItemService {

    @Autowired
    private SaleOrderItemRepo repo;
    @Autowired
    private SaleOrderRepo SaleOrderRepo;

    public boolean existsBySaleOrderId(Long saleOrderId) {
        return repo.existsBySaleOrderId(saleOrderId);
    }

    public List<SaleOrderItem> findBySaleOrderId(RequestContext context, Long saleOrderId) {
        return repo.findBySaleOrderId(saleOrderId);
    }

    private void valid(RequestContext context, SaleOrderItemDTO dto) {
        if(dto.getSaleOrderId() == null) throw new BusinessException("saleOrderId is required");
        SaleOrder saleOrder = SaleOrderRepo.findByCompanyIdAndId(context.getCompanyId(),dto.getSaleOrderId()).orElseThrow(()-> new EntityNotFoundException(SaleOrder.class,dto.getSaleOrderId()));
        if(!saleOrder.getStatus().equals(ApplicationConstants.ENTITY_DRAFT)) throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
    }

    public SaleOrderItemDTO create(RequestContext context, SaleOrderItemDTO dto) {
        valid(context, dto);
        SaleOrderItem saleOrderItem = SaleOrderItem.of(context, dto);
        return repo.save(saleOrderItem).toDTO();
    }

    public SaleOrderItemDTO update(RequestContext context,Long id, SaleOrderItemDTO dto) {
        valid(context, dto);
        SaleOrderItem exists = repo.findById(id).orElseThrow(()-> new EntityNotFoundException(SaleOrderItem.class, id));
        MapperUtils.copy(dto, exists,"id");
        return repo.save(exists).toDTO();
    }

    public void delete(RequestContext context,Long id) {
        SaleOrderItem saleOrderItem = repo.findByCompanyIdAndId(context.getCompanyId(),id).orElseThrow(()-> new EntityNotFoundException(SaleOrderItem.class, id));
        SaleOrder saleOrder = SaleOrderRepo.findByCompanyIdAndId(context.getCompanyId(),saleOrderItem.getSaleOrderId()).orElseThrow(()-> new EntityNotFoundException(SaleOrder.class,saleOrderItem.getSaleOrderId()));
        if(!saleOrder.getStatus().equals(ApplicationConstants.ENTITY_DRAFT)) throw new BusinessException(ApplicationConstants.ValidationCode.status_is_not_draft);
        repo.delete(saleOrderItem);
    }
}
*/
