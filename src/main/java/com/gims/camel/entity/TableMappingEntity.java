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

    /**
     * PK 컬럼명 (검증 시 ID 비교에 사용)
     */
    @Column(name = "PK_COLUMN", length = 100)
    private String pkColumn;

    /**
     * Source에 저장된 PK가 Target에도 동일하게 저장되는 컬럼명
     * (null이면 pkColumn과 동일)
     */
    @Column(name = "TARGET_PK_COLUMN", length = 100)
    private String targetPkColumn;

    /**
     * Source 테이블에서 기간 필터링에 사용할 날짜 컬럼명
     * (예: created_at, order_date, updated_at 등)
     */
    @Column(name = "SOURCE_DATE_COLUMN", length = 100)
    private String sourceDateColumn;

    /**
     * 사용 여부
     */
    @Column(name = "USE_YN", length = 1)
    @Builder.Default
    private String useYn = "Y";

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;
}
