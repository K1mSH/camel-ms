package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 컬럼 매핑 설정 Entity
 * Source DB 컬럼과 Target DB 컬럼 간의 매핑 정보를 저장
 */
@Entity
@Table(name = "COLUMN_MAPPING_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ColumnMappingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MAPPING_ID")
    private Long mappingId;

    @Column(name = "MODULE_ID", length = 50, nullable = false)
    private String moduleId;

    @Column(name = "SOURCE_TABLE", length = 100, nullable = false)
    private String sourceTable;

    @Column(name = "SOURCE_COLUMN", length = 100, nullable = false)
    private String sourceColumn;

    @Column(name = "TARGET_TABLE", length = 100, nullable = false)
    private String targetTable;

    @Column(name = "TARGET_COLUMN", length = 100, nullable = false)
    private String targetColumn;

    @Column(name = "SOURCE_COLUMN_TYPE", length = 50)
    private String sourceColumnType;

    @Column(name = "TARGET_COLUMN_TYPE", length = 50)
    private String targetColumnType;

    @Column(name = "TRANSFORM_RULE", length = 500)
    private String transformRule;

    @Column(name = "DEFAULT_VALUE", length = 200)
    private String defaultValue;

    @Column(name = "SORT_ORDER")
    private Integer sortOrder;

    @Column(name = "IS_PRIMARY_KEY", length = 1)
    private String isPrimaryKey;

    @Column(name = "IS_REQUIRED", length = 1)
    private String isRequired;

    @Column(name = "USE_YN", length = 1)
    private String useYn;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;
}
