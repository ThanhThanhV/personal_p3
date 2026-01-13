package com.xdp.so.controller;

import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.service.DoHeaderService;
import com.xdp.so.utils.ApplicationPermission;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("public")
@FieldDefaults(level = AccessLevel.PRIVATE)
@Tag(name = "IntegrationController", description = "IntegrationController")
public class IntegrationController {

    final DoHeaderService doHeaderService;

    public IntegrationController(DoHeaderService doHeaderService) {
        this.doHeaderService = doHeaderService;
    }

    @PostMapping("/do-header/odoo")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> createDoByOdoo(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload DTO") @Valid @RequestBody DoHeaderDTO dto
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.createByOdoo(RequestContext.of(cid, uid), dto));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

    @PostMapping("/do-header/odoo/batch")
    @ActionMapping(action = ApplicationPermission.CREATE)
    public ResponseEntity<?> createDoByOdoo(
            @Parameter(description = "Id of Company") @RequestHeader(name = "cid", defaultValue = "0") Long cid,
            @Parameter(description = "Id of User") @RequestHeader(name = "uid", defaultValue = "system") String uid,
            @Parameter(description = "Payload DTO") @Valid @RequestBody List<DoHeaderDTO> DTOs
    ) {
        try {
            return ResponseUtils.handlerSuccess(doHeaderService.createByOdooBatch(RequestContext.of(cid, uid), DTOs));
        } catch (Exception e) {
            return ResponseUtils.handlerException(e);
        }
    }

}
