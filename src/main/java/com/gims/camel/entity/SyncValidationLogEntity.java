package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Sync 검증 로그 Entity
 */
@Entity
@Table(name = "SYNC_VALIDATION_LOG_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncValidationLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VALIDATION_ID")
    private Long validationId;

    /**
     * 실행 ID (콜백에서 받음)
     */
    @Column(name = "EXEC_ID")
    private Long execId;

    /**
     * 모듈 ID
     */
    @Column(name = "MODULE_ID", length = 50, nullable = false)
    private String moduleId;

    /**
     * Source 테이블명
     */
    @Column(name = "SOURCE_TABLE", length = 100)
    private String sourceTable;

    /**
     * Target 테이블명
     */
    @Column(name = "TARGET_TABLE", length = 100)
    private String targetTable;

    /**
     * Source 레코드 건수
     */
    @Column(name = "SOURCE_COUNT")
    private Long sourceCount;

    /**
     * Target 레코드 건수
     */
    @Column(name = "TARGET_COUNT")
    private Long targetCount;

    /**
     * 건수 일치 여부
     */
    @Column(name = "COUNT_MATCH")
    private Boolean countMatch;

    /**
     * 누락된 ID 개수
     */
    @Column(name = "MISSING_IDS_COUNT")
    private Integer missingIdsCount;

    /**
     * 누락된 ID 목록 (JSON)
     */
    @Lob
    @Column(name = "MISSING_IDS_JSON")
    private String missingIdsJson;

    /**
     * ID 일치 여부
     */
    @Column(name = "ID_MATCH")
    private Boolean idMatch;

    /**
     * 검증 결과: SUCCESS, PARTIAL, FAILED
     */
    @Column(name = "VALIDATION_RESULT", length = 20)
    private String validationResult;

    /**
     * 에러 메시지
     */
    @Column(name = "ERROR_MESSAGE", length = 1000)
    private String errorMessage;

    /**
     * 검증 시작일시
     */
    @Column(name = "SYNC_START_DT")
    private LocalDateTime syncStartDt;

    /**
     * 검증 종료일시
     */
    @Column(name = "SYNC_END_DT")
    private LocalDateTime syncEndDt;

    /**
     * 검증 일시
     */
    @CreationTimestamp
    @Column(name = "VALIDATION_DT")
    private LocalDateTime validationDt;
}
