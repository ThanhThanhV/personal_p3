package com.xdp.condition.sdk.dto.import_data.base;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.lib.utils.MessageContext;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.apache.commons.lang3.ObjectUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Danh sách lỗi import")
public class ImportErrors {

    @Schema(description = "Lỗi theo dòng header/item import")
    @Builder.Default
    Map<Long, List<InfoMessageDTO>> headers = new LinkedHashMap<>();

    @Schema(description = "Lỗi theo transaction/detail")
    @Builder.Default
    Map<Long, List<InfoMessageDTO>> transactions = new LinkedHashMap<>();

    public boolean hasError() {
        return !headers.isEmpty()
                || !transactions.isEmpty();
    }

    public void addHeader(
            Long rowIndex,
            String field,
            String message
    ) {
        headers
                .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                .add(buildMessage(field, message));
    }

    public void addHeader(
            Long rowIndex,
            String field,
            ConditionConstants.ValidationCode code,
            Object... args
    ) {
        headers
                .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                .add(buildMessage(field, code, args));
    }

    public void addTransaction(
            Long rowIndex,
            String field,
            String message
    ) {
        transactions
                .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                .add(buildMessage(field, message));
    }

    public void addTransaction(
            Long rowIndex,
            String field,
            ConditionConstants.ValidationCode code,
            Object... args
    ) {
        transactions
                .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                .add(buildMessage(field, code, args));
    }

    public void addHeaderErrors(
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(infoMessages)) {
            return;
        }

        infoMessages.forEach((rowIndex, messages) -> {
            if (ObjectUtils.isEmpty(messages)) {
                return;
            }

            headers
                    .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                    .addAll(messages);
        });
    }

    public void addTransactionErrors(
            Map<Long, List<InfoMessageDTO>> infoMessages
    ) {
        if (ObjectUtils.isEmpty(infoMessages)) {
            return;
        }

        infoMessages.forEach((rowIndex, messages) -> {
            if (ObjectUtils.isEmpty(messages)) {
                return;
            }

            transactions
                    .computeIfAbsent(rowIndex, k -> new ArrayList<>())
                    .addAll(messages);
        });
    }

    public int totalHeaderErrors() {
        return headers.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public int totalTransactionErrors() {
        return transactions.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public int totalErrors() {
        return totalHeaderErrors() + totalTransactionErrors();
    }

    public void merge(ImportErrors other) {
        if (other == null) {
            return;
        }

        addHeaderErrors(other.getHeaders());
        addTransactionErrors(other.getTransactions());
    }

    private InfoMessageDTO buildMessage(
            String field,
            String message
    ) {
        return InfoMessageDTO.builder()
                .field(field)
                .message(message)
                .build();
    }

    private InfoMessageDTO buildMessage(
            String field,
            ConditionConstants.ValidationCode code,
            Object... args
    ) {
        return InfoMessageDTO.builder()
                .field(field)
                .message(MessageContext.getMessage(code.getMsg(), args))
                .build();
    }

}