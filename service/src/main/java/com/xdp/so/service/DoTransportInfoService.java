package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.DoTransportInfoDTO;
import com.xdp.so.model.DoTransportInfo;
import com.xdp.so.repository.DoTransportInfoRepo;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phương tiện & Lái xe của DO (bảng do_transport_info, 1-1 với do_header).
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoTransportInfoService {

    final DoTransportInfoRepo doTransportInfoRepo;

    @Transactional(readOnly = true)
    public DoTransportInfoDTO getByDoHeaderId(RequestContext context, Long doHeaderId) {
        return doTransportInfoRepo.findByCompanyIdAndDoHeaderId(context.getCompanyId(), doHeaderId)
                .map(DoTransportInfo::toDTO)
                .orElse(null);
    }

    /**
     * Upsert theo doHeaderId. {@code dto == null} → FE không gửi, giữ nguyên dữ liệu cũ.
     */
    @Transactional
    public DoTransportInfoDTO save(RequestContext context, Long doHeaderId, DoTransportInfoDTO dto) {
        if (dto == null) {
            return getByDoHeaderId(context, doHeaderId);
        }
        DoTransportInfo entity = doTransportInfoRepo.findByCompanyIdAndDoHeaderId(context.getCompanyId(), doHeaderId)
                .map(exists -> {
                    exists.update(context, dto);
                    return exists;
                })
                .orElseGet(() -> DoTransportInfo.of(context, doHeaderId, dto));
        return doTransportInfoRepo.save(entity).toDTO();
    }
}
