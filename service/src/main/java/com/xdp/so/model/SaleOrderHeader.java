/*
package com.xdp.so.model;

// import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.models.BaseEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.Instant;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaleOrderHeader extends BaseEntity<Long> {

    @Id
    private Long id;
    private Long companyId;
    private Long saleOrderId;
    private String headerType; // text,number,date
    private String headerCode;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private Instant dateValueHeader;
    private BigDecimal numberValueHeader;
    private String textValueHeader;

    public static SaleOrderHeader of(Long companyId, Long saleOrderId, String headerCode, String textValueHeader){
        return of(companyId,saleOrderId,"text",headerCode,null,null,textValueHeader);
    }

    public static SaleOrderHeader of(Long companyId, Long saleOrderId, String headerCode, BigDecimal numberValueHeader){
        return of(companyId,saleOrderId,"number",headerCode,null,numberValueHeader,null);
    }

    public static SaleOrderHeader of(Long companyId, Long saleOrderId, String headerCode, Instant dataValueHeader){
        return of(companyId,saleOrderId,"date",headerCode,dataValueHeader,null,null);
    }

    public static SaleOrderHeader of(Long companyId, Long saleOrderId, String headerType, String headerCode, Instant dateValueHeader, BigDecimal numberValueHeader, String textValueHeader) {
        return SaleOrderHeader
                .builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(companyId)
                .saleOrderId(saleOrderId)
                .headerType(headerType)
                .headerCode(headerCode)
                .dateValueHeader(dateValueHeader)
                .numberValueHeader(numberValueHeader)
                .textValueHeader(textValueHeader)
                .build();
    }
}
*/
