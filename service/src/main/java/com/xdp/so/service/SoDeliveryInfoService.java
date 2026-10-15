package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoDeliveryInfoDTO;
import com.xdp.so.model.SoDeliveryInfo;
import com.xdp.so.repository.SoDeliveryInfoRepo;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tab "Thông tin giao hàng" của SO (bảng so_delivery_info, 1-1 với so_header).
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SoDeliveryInfoService {

    final SoDeliveryInfoRepo soDeliveryInfoRepo;

    @Transactional(readOnly = true)
    public SoDeliveryInfoDTO getBySoHeaderId(RequestContext context, Long soHeaderId) {
        return soDeliveryInfoRepo.findByCompanyIdAndSoHeaderId(context.getCompanyId(), soHeaderId)
                .map(SoDeliveryInfo::toDTO)
                .orElse(null);
    }

    /**
     * Upsert theo soHeaderId. {@code dto == null} → FE không gửi tab giao hàng, giữ nguyên dữ liệu cũ.
     */
    @Transactional
    public SoDeliveryInfoDTO save(RequestContext context, Long soHeaderId, SoDeliveryInfoDTO dto) {
        if (dto == null) {
            return getBySoHeaderId(context, soHeaderId);
        }
        SoDeliveryInfo entity = soDeliveryInfoRepo.findByCompanyIdAndSoHeaderId(context.getCompanyId(), soHeaderId)
                .map(exists -> {
                    exists.update(context, dto);
                    return exists;
                })
                .orElseGet(() -> SoDeliveryInfo.of(context, soHeaderId, dto));
        return soDeliveryInfoRepo.save(entity).toDTO();
    }
}
