package com.xdp.so.service.base;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.scm_inv.sdk.dto.request.IDTypeRequest;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public abstract class BaseTransactionService<H extends BaseTransactionDTO> {

    protected abstract List<H> listByHeaderIds(Long companyId, String siteCode, Set<Long> headerIds);

    protected abstract List<H> listByTransactionIds(Long companyId, String siteCode, Set<Long> transactionIds);

    protected List<H> getListByBase(RequestContext context, SiteRequest siteRequest) {

        if (ObjectUtils.isEmpty(siteRequest)) {
            throw new BusinessException(ValidationCode.request_required);
        }

        String siteCode = Optional.ofNullable(siteRequest.getSiteCode()).orElse("#");
        List<IDTypeRequest> requests = siteRequest.getRequests();

        Set<Long> headerIds = new HashSet<>();
        Set<Long> transactionIds = new HashSet<>();

        for (IDTypeRequest req : requests) {
            if (req.getId() == null) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_id);
            }
            if (req.getType() == null) {
                throw new BusinessException(ValidationCode.do_transaction_not_blank_type);
            }

            if ("HEADER".equalsIgnoreCase(req.getType())) headerIds.add(req.getId());
            else if ("TRANSACTION".equalsIgnoreCase(req.getType())) transactionIds.add(req.getId());
        }

        if (headerIds.equals(Set.of(-1L)) && transactionIds.equals(Set.of(-1L))) {
            return Collections.emptyList();
        }

        List<H> result = new ArrayList<>(listByHeaderIds(context.getCompanyId(), siteCode, headerIds));

        // avoid duplicates
        Set<Long> existingIds = result.stream().map(this::getId).collect(Collectors.toSet());

        if (!existingIds.isEmpty() && !transactionIds.isEmpty()) {
            Set<Long> missing = transactionIds.stream()
                    .filter(id -> !existingIds.contains(id))
                    .collect(Collectors.toSet());

            if (!missing.isEmpty()) {
                result.addAll(listByTransactionIds(context.getCompanyId(), siteCode, missing));
            }

        } else {
            if (!transactionIds.isEmpty()) {
                result.addAll(listByTransactionIds(context.getCompanyId(), siteCode, transactionIds));
            }
        }

        return result;
    }

    protected abstract Long getId(H dto);

}
