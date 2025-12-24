package com.xdp.so.model.condition;

import com.xdp.lib.models.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.SuperBuilder;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Getter
@Setter
public class ConditionReference extends BaseEntity<Long> {
    @Id
    private Long id;
    private Long companyId;
    private Long conditionId;
    private Long referenceId; // another condition
}
