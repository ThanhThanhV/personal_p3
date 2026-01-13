package com.xdp.so.controller;

import com.xdp.so.service.SaleOrderItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sale-order-item")
public class SaleOrderItemController {

    @Autowired
    private SaleOrderItemService saleOrderItemService;


}
