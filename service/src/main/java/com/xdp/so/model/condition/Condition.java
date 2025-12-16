package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;

import java.util.Date;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
public class Condition extends BaseEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String type;
    private String parentCode;
    private String description;
    private Date createDate;
    private Date modifiedDate;
    private Long version;

    private Integer status;

    private Long companyId;
    @CreatedBy
    private String createBy;
    @LastModifiedBy
    private String updateBy;
}
