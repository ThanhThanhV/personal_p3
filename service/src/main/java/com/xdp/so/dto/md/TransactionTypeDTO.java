package com.xdp.so.dto.md;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import io.vertx.core.json.JsonObject;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Thông tin loại giao dịch tài chính")
public class TransactionTypeDTO implements Serializable {

    @Schema(description = "ID loại giao dịch")
    private Long id;

    @Schema(description = "Tên loại giao dịch")
    private String name;

    @Schema(description = "Mã loại giao dịch")
    private String code;

    @Schema(description = "Kiểu giao dịch")
    private String type;

    @Schema(description = "Tài khoản có (Credit)")
    private String creditAccount;

    @Schema(description = "Tài khoản nợ (Debit)")
    private String debitAccount;

    @Schema(description = "Trạng thái hoạt động")
    private Integer status;

    public static List<TransactionTypeDTO> of(List<Map<String, Object>> raws) {
        return raws.stream().map(TransactionTypeDTO::of).toList();
    }

    public static TransactionTypeDTO of(Map<String, Object> raw) {
        return new JsonObject(raw).mapTo(TransactionTypeDTO.class);
    }

}
