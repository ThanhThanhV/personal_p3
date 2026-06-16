package com.xdp.condition.sdk.model;

import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.*;
import lombok.*;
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
public class PricePublishRunLine extends PersistableEntity<Long> {

    @Id
    private Long id;

    /** FK → price_publish_run.run_code */
    private String runCode;

    private Long itemId;

    private String itemCode;

    private String method;

    /** resolvedVariables dạng JSON string */
    @Column(columnDefinition = "jsonb")
    private String inputJson;

    private String traceJson;

    @Column(precision = 19, scale = 6)
    private BigDecimal resultPrice;

    /** SUCCESS | SKIPPED | ERROR */
    private String lineStatus;

    private String errorCode;

    private String errorMessage;

    public static PricePublishRunLine of(Long companyId, String runCode, Long itemId, String itemCode,
                                         String method, String inputJson, String traceJson,
                                         BigDecimal resultPrice, String lineStatus,
                                         String errorCode, String errorMessage,
                                         String requester, Instant now) {
        return PricePublishRunLine.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .runCode(runCode)
                .itemId(itemId)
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
