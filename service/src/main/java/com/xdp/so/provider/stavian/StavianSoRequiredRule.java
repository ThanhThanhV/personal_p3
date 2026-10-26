package com.xdp.so.provider.stavian;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.dto.SoHeaderDTO;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Yêu cầu riêng của Stavian: field HEADER bắt buộc theo Loại đơn bán hàng (SO type ZOR*).
 * Nguồn: spec "Require trường thông tin theo SO type" (Team SAP Stavian).
 * Mirror của FE {@code src/stavian/features/so-header/soRequiredByType.js} (phần header).
 *
 * <p>- ZOR3/ZOR4: thêm Incoterms + Điểm xuất/nhận.
 * <p>- ZOR1/ZOR2/ZOR9: không bắt buộc Incoterms/điểm ở header.
 * <p>SO type ngoài danh sách -> không áp thêm ràng buộc (giữ validate base).
 *
 * <p>Ràng buộc DÒNG HÀNG (Ngày giao gần nhất/đầu/cuối) enforce ở FE ({@code getRequiredFields});
 * BE chưa enforce vì hook validate của header không nhận list dòng lúc create
 * (dòng nằm ở {@code request.getItem()}, chưa gắn vào header DTO) — để lại follow-up.
 */
final class StavianSoRequiredRule {

    private StavianSoRequiredRule() {
    }

    private static final List<String> HEADER_COMMON = List.of(
            "saleGroupId", "requester", "currency", "documentDate", "paymentMethod", "paymentDeadline");
    private static final List<String> HEADER_SHIPPING = List.of(
            "incotermTermId", "originPointId", "destinationPointId");

    // Đơn nguồn CRM đã xác thực: nới paymentMethod, paymentDeadline, incotermTermId, originPointId, destinationPointId
    // Vẫn bắt buộc: saleGroupId, requester, currency, documentDate (và exchangeRate ở SoHeaderService)
    private static final List<String> HEADER_COMMON_CRM = List.of(
            "saleGroupId", "requester", "currency", "documentDate");

    private static final Map<String, List<String>> HEADER_BY_TYPE = new HashMap<>();

    static {
        for (String type : List.of("ZOR1", "ZOR2", "ZOR9")) {
            HEADER_BY_TYPE.put(type, HEADER_COMMON);
        }
        for (String type : List.of("ZOR3", "ZOR4")) {
            HEADER_BY_TYPE.put(type, concat(HEADER_COMMON, HEADER_SHIPPING));
        }
    }

    private static final Map<String, String> LABEL = Map.ofEntries(
            Map.entry("saleGroupId", "Nhóm bán hàng"),
            Map.entry("requester", "Nhân sự bán hàng"),
            Map.entry("currency", "Tiền tệ"),
            Map.entry("documentDate", "Ngày tạo"),
            Map.entry("paymentMethod", "Hình thức thanh toán"),
            Map.entry("paymentDeadline", "Điều khoản thanh toán"),
            Map.entry("incotermTermId", "Incoterms"),
            Map.entry("originPointId", "Điểm xuất"),
            Map.entry("destinationPointId", "Điểm nhận"));

    static void validate(SoHeaderDTO header, Map<String, Object> extData) {
        if (header == null) {
            return;
        }
        List<String> defaultReq = HEADER_BY_TYPE.get(header.getType());
        if (defaultReq == null) {
            return; // SO type ngoài spec
        }

        List<String> headerReq = header.isTrustedCrmSource() ? HEADER_COMMON_CRM : defaultReq;

        Set<String> missing = new LinkedHashSet<>();
        for (String field : headerReq) {
            if (isBlank(header, extData, field)) {
                missing.add(LABEL.getOrDefault(field, field));
            }
        }

        if (!missing.isEmpty()) {
            throw new BusinessException(
                    "Loại đơn bán hàng " + header.getType() + " yêu cầu nhập: " + String.join(", ", missing));
        }
    }

    private static boolean isBlank(SoHeaderDTO h, Map<String, Object> extData, String field) {
        return switch (field) {
            case "saleGroupId" -> h.getSaleGroupId() == null;
            case "requester" -> StringUtils.isBlank(h.getRequester());
            case "currency" -> StringUtils.isBlank(h.getCurrency());
            case "documentDate" -> h.getDocumentDate() == null;
            case "paymentMethod" -> StringUtils.isBlank(h.getPaymentMethod());
            case "paymentDeadline" -> h.getPaymentDeadline() == null;
            case "incotermTermId", "originPointId", "destinationPointId" -> isExtBlank(extData, field);
            default -> false;
        };
    }

    private static boolean isExtBlank(Map<String, Object> extData, String key) {
        if (extData == null) {
            return true;
        }
        Object value = extData.get(key);
        return value == null || (value instanceof String s && s.isBlank());
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> result = new ArrayList<>(a);
        result.addAll(b);
        return result;
    }
}
