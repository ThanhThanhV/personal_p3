package com.xdp.so.service;

import com.xdp.so.repository.SaleOrderItemRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SaleOrderItemService {

    @Autowired
    private SaleOrderItemRepo repo;

    public boolean existsBySaleOrderId(Long saleOrderId) {
        return repo.existsBySaleOrderId(saleOrderId);
    }


}
