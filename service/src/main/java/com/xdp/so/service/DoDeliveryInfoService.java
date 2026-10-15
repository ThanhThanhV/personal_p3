package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.DoDeliveryInfoDTO;
import com.xdp.so.model.DoDeliveryInfo;
import com.xdp.so.model.SoDeliveryInfo;
import com.xdp.so.repository.DoDeliveryInfoRepo;
import com.xdp.so.repository.SoDeliveryInfoRepo;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tab "Thông tin giao hàng" của DO (bảng do_delivery_info).
 * <ul>
 *   <li>Thừa hưởng: FE gọi {@link #inheritFromSo} với danh sách mã SO để lấy so_delivery_info (đã gom nhóm),
 *       đổ vào tab rồi gửi lên khi Lưu. Backend không tự thừa hưởng khi lưu.</li>
 *   <li>Gom nhóm: cùng địa chỉ giao + kho xuất + phương thức vận chuyển → 1 dòng (xem {@link DoDeliveryInfoDTO#groupKey()}).</li>
 *   <li>Người dùng được thêm / sửa / xoá dòng.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class DoDeliveryInfoService {

    final DoDeliveryInfoRepo doDeliveryInfoRepo;
    final SoDeliveryInfoRepo soDeliveryInfoRepo;

    @Transactional(readOnly = true)
    public List<DoDeliveryInfoDTO> getByDoHeaderId(RequestContext context, Long doHeaderId) {
        return doDeliveryInfoRepo.findByCompanyIdAndDoHeaderIdOrderByLineNoAscCreateDateAsc(context.getCompanyId(), doHeaderId)
                .stream()
                .map(DoDeliveryInfo::toDTO)
                .toList();
    }

    /**
     * Xem trước dữ liệu thừa hưởng từ danh sách SO (đã gom nhóm) — FE gọi khi "Thêm từ đơn bán hàng"
     * để đổ vào tab trước khi Lưu. Không ghi DB.
     */
    @Transactional(readOnly = true)
    public List<DoDeliveryInfoDTO> inheritFromSo(RequestContext context, Collection<String> soCodes) {
        List<DoDeliveryInfoDTO> result = merge(new ArrayList<>(), loadFromSo(context, soCodes));
        renumber(result);
        return result;
    }

    /**
     * Lưu tab giao hàng sau khi DO + transactions đã được ghi.
     * <ul>
     *   <li>{@code dtos != null}: FE gửi lên toàn bộ danh sách → ghi đúng như vậy (thêm / sửa / xoá dòng).</li>
     *   <li>{@code dtos == null}: FE không gửi tab giao hàng → giữ nguyên dòng hiện có.</li>
     * </ul>
     * Dữ liệu thừa hưởng từ SO do FE lấy qua {@link #inheritFromSo} rồi gửi lên trong {@code dtos}.
     */
    @Transactional
    public List<DoDeliveryInfoDTO> save(RequestContext context, Long doHeaderId, List<DoDeliveryInfoDTO> dtos) {
        if (dtos == null) {
            return getByDoHeaderId(context, doHeaderId);
        }
        List<DoDeliveryInfo> existing = doDeliveryInfoRepo
                .findByCompanyIdAndDoHeaderIdOrderByLineNoAscCreateDateAsc(context.getCompanyId(), doHeaderId);

        List<DoDeliveryInfoDTO> target = new ArrayList<>(dtos.stream().filter(Objects::nonNull).toList());
        renumber(target);

        Map<Long, DoDeliveryInfo> existingById = existing.stream()
                .collect(Collectors.toMap(DoDeliveryInfo::getId, Function.identity()));
        List<DoDeliveryInfo> toSave = new ArrayList<>();
        for (DoDeliveryInfoDTO dto : target) {
            DoDeliveryInfo entity = dto.getId() != null ? existingById.remove(dto.getId()) : null;
            if (entity != null) {
                entity.update(context, dto);
            } else {
                entity = DoDeliveryInfo.of(context, doHeaderId, dto);
            }
            toSave.add(entity);
        }

        // Dòng không còn trong danh sách → người dùng đã xoá
        if (!existingById.isEmpty()) {
            doDeliveryInfoRepo.deleteAll(existingById.values());
        }
        return doDeliveryInfoRepo.saveAll(toSave).stream().map(DoDeliveryInfo::toDTO).toList();
    }

    private List<DoDeliveryInfoDTO> loadFromSo(RequestContext context, Collection<String> soCodes) {
        if (ObjectUtils.isEmpty(soCodes)) {
            return List.of();
        }
        return soDeliveryInfoRepo.findWithSoCodeBySoCodes(context.getCompanyId(), soCodes).stream()
                .map(row -> DoDeliveryInfoDTO.fromSo(((SoDeliveryInfo) row[0]).toDTO(), (String) row[1]))
                .toList();
    }

    /**
     * Gộp {@code incoming} vào {@code target}: trùng {@link DoDeliveryInfoDTO#groupKey()} thì chỉ cộng mã SO
     * vào dòng đã có (giữ nguyên dữ liệu người dùng đã nhập trên dòng đó), khác thì thêm dòng mới.
     */
    private List<DoDeliveryInfoDTO> merge(List<DoDeliveryInfoDTO> target, List<DoDeliveryInfoDTO> incoming) {
        Map<String, DoDeliveryInfoDTO> byKey = new LinkedHashMap<>();
        target.forEach(d -> byKey.putIfAbsent(d.groupKey(), d));
        for (DoDeliveryInfoDTO dto : incoming) {
            DoDeliveryInfoDTO same = byKey.get(dto.groupKey());
            if (same != null) {
                same.getSourceSoCodes().addAll(dto.getSourceSoCodes());
            } else {
                byKey.put(dto.groupKey(), dto);
                target.add(dto);
            }
        }
        return target;
    }

    private void renumber(List<DoDeliveryInfoDTO> rows) {
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setLineNo(i + 1);
        }
    }
}
