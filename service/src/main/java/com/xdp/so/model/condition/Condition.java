package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.models.PersistableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
@Table(indexes = {
        @Index(name = "idx_condition_code", columnList = "companyId,code,status")
})
public class Condition extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String conditionType;
    private Long parentId;
    @Column(columnDefinition = "ltree")
    private String path;
    private String description;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date effectiveDate;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date expiryDate;
    @Builder.Default
    private String sourceType = "create";
    private String application;
}
