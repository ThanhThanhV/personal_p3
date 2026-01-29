package com.xdp.so.utils;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.BusinessState;
import com.xdp.lib.utils.MessageContext;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import org.apache.commons.lang3.ObjectUtils;

import java.util.*;
import java.util.regex.Pattern;

public class ValidateUtils {

    // Regex: chi cho phep chu, so, gach duoi va gach ngang
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    public static void validateStatus(Integer status) {
        Set<Integer> allowed = Set.of(
                ApplicationConstants.STATUS_NEW,
                ApplicationConstants.STATUS_RE_OPEN
        );

        if (!allowed.contains(status)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.not_support_state);
        }
    }

    public static void validateStatusCancel(Integer status) {
        Set<Integer> allowed = Set.of(
                ApplicationConstants.STATUS_REJECTED,
                ApplicationConstants.STATUS_CANCELLED
        );

        if (!allowed.contains(status)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.not_support_state);
        }
    }

    public static void validateInput(Long rootId, Long processInstanceId) {
        if (rootId == 0L && processInstanceId == 0L) {
            throw new BusinessException(ApplicationConstants.ValidationCode.request_invalid);
        }
    }

    public static <K, V> void checkExists(Map<K, V> map, K key, BusinessState error) {
        if (ObjectUtils.isNotEmpty(key) && !map.containsKey(key)) {
            throw new BusinessException(error);
        }
    }

    public static void handleInfoMessages(
            boolean showError,
            Map<Long, List<InfoMessageDTO>> infoMessages,
            Long id,
            String field,
            ApplicationConstants.ValidationCode validationCode
    ) {
        if (showError) {
            InfoMessageDTO infoMessageDTO = InfoMessageDTO.builder()
                    .field(field)
                    .message(MessageContext.getMessage(validationCode.getMsg()))
                    .build();

            // computeIfAbsent de thread-safe khi tao list
            infoMessages.computeIfAbsent(id, k -> Collections.synchronizedList(new ArrayList<>()))
                    .add(infoMessageDTO);

        } else {
            throw new BusinessException(validationCode);
        }
    }

    @SuppressWarnings("unchecked")
    public static void addMessage(Map<String, Object> result, String message) {
        result.putIfAbsent("status", "error");

        List<String> messages = (List<String>) result.computeIfAbsent(
                "messages",
                k -> new ArrayList<String>()
        );
        messages.add(message);
    }

    /**
     * Kiểm tra mã (code) có hợp lệ không.
     *
     * @param code mã cần kiểm tra
     * @return true nếu hợp lệ (chỉ chứa A-Z, a-z, 0-9, _, -)
     */
    public static boolean isValidCode(String code) {
        if (ObjectUtils.isEmpty(code)) {
            return false;
        }
        return CODE_PATTERN.matcher(code).matches();
    }

    public static void validateCode(String code) {
        if (!isValidCode(code)) {
            throw new BusinessException(ApplicationConstants.ValidationCode.format_field_code);
        }
    }

}
