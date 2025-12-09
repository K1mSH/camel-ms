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
 * 테이블 매핑 설정 Entity
 * Source 테이블과 Target 테이블 간의 매핑 정보를 저장
 */
@Entity
@Table(name = "TABLE_MAPPING_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableMappingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TABLE_MAPPING_ID")
    private Long tableMappingId;

    @Column(name = "MODULE_ID", length = 50, nullable = false)
    private String moduleId;

    @Column(name = "MAPPING_NAME", length = 200, nullable = false)
    private String mappingName;

    @Column(name = "SOURCE_TABLE", length = 100, nullable = false)
    private String sourceTable;

    @Column(name = "TARGET_TABLE", length = 100, nullable = false)
    private String targetTable;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;
}
