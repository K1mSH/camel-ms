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

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;
}
