package com.xdp.so.provider.stavian;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.dto.SoHeaderDTO;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StavianSoRequiredRuleTest {

    private SoHeaderDTO createBaseHeader(String type) {
        SoHeaderDTO h = new SoHeaderDTO();
        h.setType(type);
        h.setSaleGroupId(100L);
        h.setRequester("seller01");
        h.setCurrency("VND");
        h.setDocumentDate(Instant.now());
        return h;
    }

    @Test
    void standardZor1RequiresPaymentMethodAndDeadline() {
        SoHeaderDTO h = createBaseHeader("ZOR1");
        Map<String, Object> extData = new HashMap<>();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                StavianSoRequiredRule.validate(h, extData));
        assertTrue(ex.getMessage().contains("Hình thức thanh toán"));
        assertTrue(ex.getMessage().contains("Điều khoản thanh toán"));
    }

    @Test
    void standardZor3RequiresShippingFields() {
        SoHeaderDTO h = createBaseHeader("ZOR3");
        h.setPaymentMethod("BANK");
        h.setPaymentDeadline(Instant.now());
        Map<String, Object> extData = new HashMap<>();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                StavianSoRequiredRule.validate(h, extData));
        assertTrue(ex.getMessage().contains("Incoterms"));
        assertTrue(ex.getMessage().contains("Điểm xuất"));
        assertTrue(ex.getMessage().contains("Điểm nhận"));
    }

    @Test
    void trustedCrmSourceRelaxesPaymentAndShippingFieldsForZor3() {
        SoHeaderDTO h = createBaseHeader("ZOR3");
        h.setTrustedCrmSource(true);
        Map<String, Object> extData = new HashMap<>();

        // Missing paymentMethod, paymentDeadline, incotermTermId, originPointId, destinationPointId
        // But has saleGroupId, requester, documentDate, currency
        assertDoesNotThrow(() -> StavianSoRequiredRule.validate(h, extData));
    }

    @Test
    void trustedCrmSourceStillEnforcesSaleGroupRequesterDocumentDate() {
        SoHeaderDTO h = new SoHeaderDTO();
        h.setType("ZOR1");
        h.setTrustedCrmSource(true);
        h.setCurrency("VND");
        Map<String, Object> extData = new HashMap<>();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                StavianSoRequiredRule.validate(h, extData));
        assertTrue(ex.getMessage().contains("Nhóm bán hàng"));
        assertTrue(ex.getMessage().contains("Nhân sự bán hàng"));
        assertTrue(ex.getMessage().contains("Ngày tạo"));
    }

    @Test
    void untrustedCallerClaimingCrmDoesNotBypassValidation() {
        SoHeaderDTO h = createBaseHeader("ZOR1");
        h.setSourceSystem("CRM"); // Fake JSON flag
        h.setTrustedCrmSource(false); // Server denied internal auth
        Map<String, Object> extData = new HashMap<>();

        BusinessException ex = assertThrows(BusinessException.class, () ->
                StavianSoRequiredRule.validate(h, extData));
        assertTrue(ex.getMessage().contains("Hình thức thanh toán"));
    }
}
