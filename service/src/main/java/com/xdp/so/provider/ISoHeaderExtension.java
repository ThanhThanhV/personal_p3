package com.xdp.so.provider;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoHeaderDTO;

import java.util.Map;

public interface ISoHeaderExtension {

    /** Mã định danh module */
    String getModuleCode();

    /** Gọi trước khi lưu — validate riêng của module */
    void validate(RequestContext context, SoHeaderDTO header, Map<String, Object> extData);

    /** Gọi sau khi SoHeader (Core) đã được lưu — nơi ghi dữ liệu mở rộng */
    void afterSave(RequestContext context, SoHeaderDTO header, Map<String, Object> extData);

    /** Đọc dữ liệu mở rộng để trả về cùng response — Core trả map rỗng, Stavian trả field thật */
    Map<String, Object> loadExtraFields(RequestContext context, Long soHeaderId);

    /** Gọi khi SoHeader bị hủy (cancel) — nơi đồng bộ trạng thái dữ liệu mở rộng */
    void afterCancel(RequestContext context, Long soHeaderId, Integer status);
}
