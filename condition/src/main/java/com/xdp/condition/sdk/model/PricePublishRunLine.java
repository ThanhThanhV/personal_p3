package com.xdp.condition.sdk.model;

import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Table(
        name = "price_publish_run_line",
        indexes = {
                @Index(name = "idx_price_publish_run_line_run", columnList = "companyId, runCode")
        }
)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PricePublishRunLine extends PersistableEntity<Long> {

    @Id
    Long id;

    /**
     * FK → price_publish_run.run_code
     */
    String runCode;

    String itemCode;

    String method;

    /**
     * resolvedVariables dạng JSON string
     */
    @Column(columnDefinition = "jsonb")
    String inputJson;

    String traceJson;

    @Column(precision = 19, scale = 6)
    BigDecimal resultPrice;

    /**
     * SUCCESS | SKIPPED | ERROR
     */
    String lineStatus;

    String errorCode;

    String errorMessage;

    public static PricePublishRunLine of(Long companyId, String runCode, String itemCode,
                                         String method, String inputJson, String traceJson,
                                         BigDecimal resultPrice, String lineStatus,
                                         String errorCode, String errorMessage,
                                         String requester, Instant now) {
        return PricePublishRunLine.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .runCode(runCode)
                .itemCode(itemCode)
                .method(method)
                .inputJson(inputJson)
                .traceJson(traceJson)
                .resultPrice(resultPrice)
                .lineStatus(lineStatus)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .createDate(now)
                .modifiedDate(now)
                .createBy(requester)
                .updateBy(requester)
                .status(1)
                .build();
    }
}
