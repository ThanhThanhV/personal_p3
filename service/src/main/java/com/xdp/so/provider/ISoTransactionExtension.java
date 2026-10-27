package com.xdp.so.provider;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ISoTransactionExtension {

    /** Mã định danh module */
    String getModuleCode();

    /**
     * Kiểm tra tồn kho theo Kho trước khi lưu SO — gated nội bộ bởi {@code SoType.stockCheckEnabled}.
     * Default no-op; module muốn áp dụng logic kiểm tra tồn kho riêng thì override method này.
     * Gọi theo batch (toàn bộ transactions của 1 header) để tránh N+1 khi fetch ItemWarehouse.
     */
    default void checkWarehouseStock(
            RequestContext context,
            SoHeaderDTO header,
            List<SoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        // no-op by default
    }

    /** Gọi trước khi lưu — validate riêng của module theo batch (tránh N+1 khi cần tra cứu dữ liệu ngoài) */
    void validateAll(RequestContext context, List<SoTransactionDTO> transactions, boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages);

    /** Gọi trước khi lưu có context Header — cho phép kiểm tra chọn lọc theo nguồn SO */
    default void validateAll(
            RequestContext context,
            SoHeaderDTO header,
            List<SoTransactionDTO> transactions,
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        validateAll(context, transactions, showError, infoMessages);
    }

    /**
     * Gọi sau khi cả batch SoTransaction (Core) của 1 header đã được lưu — nơi ghi dữ liệu mở rộng.
     * Nhận theo batch (không phải từng dòng) để tránh N+1 khi đọc dữ liệu mặc định từ header/side-car.
     */
    void afterSaveAll(RequestContext context, Long soHeaderId, List<SoTransactionDTO> transactions);

    /** Đọc dữ liệu mở rộng theo batch để trả về cùng response — Core trả map rỗng, Stavian trả field thật */
    Map<Long, Map<String, Object>> loadExtraFields(RequestContext context, Collection<Long> soTransactionIds);

    /** Gọi khi các SoTransaction bị xóa (hard-delete) theo batch — nơi đồng bộ dữ liệu mở rộng */
    void afterCancelAll(RequestContext context, Collection<Long> soTransactionIds);
}
