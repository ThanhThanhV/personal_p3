package com.xdp.so.stavian.model;

import com.xdp.lib.models.PersistableEntity;
import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.util.List;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "sta_so_type_ext",
        indexes = @Index(name = "sta_so_type_ext_unique", columnList = "soTypeCode", unique = true)
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoTypeExt extends PersistableEntity<Long> {
    @Id
    Long id;

    @Column(nullable = false)
    String soTypeCode;

    /**
     * JSONB array of item category IDs (Long) từ MDM catalog `item-category`.
     * null hoặc [] = không giới hạn category (no-op khi validate dòng SO).
     */
    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    List<Long> itemCategoryIds;
}
