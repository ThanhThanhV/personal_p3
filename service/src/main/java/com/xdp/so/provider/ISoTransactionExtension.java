package com.xdp.so.provider;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoTransactionDTO;

import java.util.Map;

public interface ISoTransactionExtension {

    /** Mã định danh module */
    String getModuleCode();

    /** Gọi trước khi lưu — validate riêng của module */
    void validate(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData);

    /** Gọi sau khi SoTransaction (Core) đã được lưu — nơi ghi dữ liệu mở rộng */
    void afterSave(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData);

    /** Đọc dữ liệu mở rộng để trả về cùng response — Core trả map rỗng, Stavian trả field thật */
    Map<String, Object> loadExtraFields(RequestContext context, Long soTransactionId);

    /** Gọi khi SoTransaction bị xóa (hard-delete) — nơi đồng bộ dữ liệu mở rộng */
    void afterCancel(RequestContext context, Long soTransactionId, Integer status);
}
