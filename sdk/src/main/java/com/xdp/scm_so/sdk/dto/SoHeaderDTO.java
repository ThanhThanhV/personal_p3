package com.xdp.scm_so.sdk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Thông tin chung đơn bán hàng (SDK)")
public class SoHeaderDTO extends XDPBaseDTO {

    @Schema(description = "Mã đơn bán hàng")
    String code;

    @Schema(description = "Tên đơn bán hàng")
    String name;

    @Schema(description = "Loại đơn bán hàng")
    String type;

    @Schema(description = "ID nhóm bán hàng")
    Long saleGroupId;

    @Schema(description = "ID cơ cấu tổ chức bán hàng")
    Long saleOrgId;

    @Schema(description = "Kiểu bán hàng")
    String salesStyle;

    @Schema(description = "Mã loại giao dịch")
    String transCode;

    @Schema(description = "Loại giao dịch")
    String transType;

    @Schema(description = "Nghiệp vụ giao dịch")
    String transaction;

    @Schema(description = "Mã khách hàng")
    String customerCode;

    @Schema(description = "ID khách hàng CRM (dùng cho kiểm tra hạn mức tín dụng)")
    Long customerId;

    @Schema(description = "Ngày chứng từ")
    Instant documentDate;

    @Schema(description = "Số hợp đồng")
    String contractNo;

    @Schema(description = "Hạn mức công nợ")
    String debtLimit;

    @Schema(description = "Bảng giá áp dụng")
    String applicablePrice;

    @Schema(description = "Loại tiền tệ")
    String currency;

    @Schema(description = "Mã chứng từ SAP SO")
    String sapSoDoc;

    @Schema(description = "ID kênh phân phối")
    Long distributionChannelId;

    @Schema(description = "ID bộ phận bán hàng")
    Long divisionId;

    @Schema(description = "ID văn phòng bán hàng")
    Long saleOfficeId;

    @Schema(description = "ID người môi giới")
    Long brokerId;

    @Schema(description = "ID địa điểm giao hàng")
    Long shipToId;

    @Schema(description = "Phương thức thanh toán")
    String paymentMethod;

    @Schema(description = "ID điều khoản thanh toán")
    Long paymentTermId;

    @Schema(description = "Phiên bản Incoterm")
    String incotermVersion;

    @Schema(description = "Điều khoản Incoterm")
    String incoterm;

    @Schema(description = "Cảng xếp hàng (POL)")
    String pol;

    @Schema(description = "Cảng dỡ hàng (POD)")
    String pod;

    @Schema(description = "Loại tỷ giá")
    String exchangeType;

    @Schema(description = "Ngày hiệu lực tỷ giá")
    Instant exchangeRateEffectDate;

    @Schema(description = "Tỷ giá")
    BigDecimal exchangeRate;

    @Schema(description = "Hạn thanh toán")
    Instant paymentDeadline;

    @Schema(description = "Ngày giao hàng")
    Instant shippingDate;

    @Schema(description = "Ngày hủy hóa đơn")
    Instant invoiceCancelDate;

    @Schema(description = "Tổng tiền trước thuế")
    BigDecimal totalAmountBeforeTax;

    @Schema(description = "Tổng tiền sau thuế")
    BigDecimal totalAmountAfterTax;

    @Schema(description = "Người yêu cầu")
    String requester;

    @Schema(description = "Trạng thái đơn hàng")
    String orderStatus;

    @Schema(description = "Diễn giải")
    String description;

    @Schema(description = "ID người phụ trách")
    String responsibleId;

    @Schema(description = "Dữ liệu mở rộng")
    Map<String, Object> data;

    @Schema(description = "Cấu hình cấu trúc")
    Map<String, Object> configs;

    @Schema(description = "Cấu hình quy trình phê duyệt")
    @Builder.Default
    Map<String, Object> workflowConfig = new HashMap<>();

    @Schema(description = "Dữ liệu mở rộng khác")
    @Builder.Default
    Map<String, Object> extData = new HashMap<>();

    @Schema(description = "Danh sách dòng hàng hóa chi tiết")
    @Builder.Default
    List<SoTransactionDTO> transactions = new ArrayList<>();

        @Schema(description = "Có giữ hàng trong kho hay không")
    @Builder.Default
    Boolean isKeepStock = false;

    @Schema(description = "ID loại dòng tiền", example = "1")
    Long cashflowTypeId;

    @Schema(description = "ID Đối tác bảo hiểm (Vendor md-core, ratingCode=insurance)")
    Long insuranceVendorId;

    @Schema(description = "Tab Thông tin giao hàng. Null khi lưu = giữ nguyên dữ liệu cũ")
    SoDeliveryInfoDTO deliveryInfo;

    @Schema(description = "Hệ thống nguồn tạo đơn (VD: CRM)")
    String sourceSystem;

}
