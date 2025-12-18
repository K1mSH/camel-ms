package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Sync 모듈 실행 로그 Entity
 */
@Entity
@Table(name = "SYNC_EXEC_LOG_TB", indexes = {
    @Index(name = "IDX_SYNC_LOG_MODULE_ID", columnList = "MODULE_ID"),
    @Index(name = "IDX_SYNC_LOG_START_DT", columnList = "START_DT"),
    @Index(name = "IDX_SYNC_LOG_STATUS", columnList = "STATUS")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncExecutionLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EXEC_ID")
    private Long execId;

    @Column(name = "MODULE_ID", length = 50, nullable = false)
    private String moduleId;

    /**
     * 실행 상태: RUNNING, SUCCESS, FAILED
     */
    @Column(name = "STATUS", length = 20)
    private String status;

    /**
     * 트리거 유형: SCHEDULED, MANUAL, MANUAL_CUSTOM
     */
    @Column(name = "TRIGGER_TYPE", length = 30)
    @Builder.Default
    private String triggerType = "MANUAL";

    /**
     * 실행 시작 시간
     */
    @Column(name = "START_DT")
    private LocalDateTime startDt;

    /**
     * 실행 종료 시간
     */
    @Column(name = "END_DT")
    private LocalDateTime endDt;

    /**
     * 처리된 건수
     */
    @Column(name = "PROCESSED_COUNT")
    private Long processedCount;

    /**
     * 오류 건수
     */
    @Column(name = "ERROR_COUNT")
    private Long errorCount;

    /**
     * 결과 메시지
     */
    @Column(name = "RESULT_MESSAGE", length = 1000)
    private String resultMessage;

    /**
     * 에러 메시지
     */
    @Column(name = "ERROR_MESSAGE", length = 2000)
    private String errorMessage;

    /**
     * 실행 소요 시간 (밀리초)
     */
    @Column(name = "EXECUTION_TIME_MS")
    private Long executionTimeMs;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    public boolean isSuccess() {
        return "SUCCESS".equalsIgnoreCase(this.status);
    }

    public boolean isRunning() {
        return "RUNNING".equalsIgnoreCase(this.status);
    }

    public boolean isFailed() {
        return "FAILED".equalsIgnoreCase(this.status);
    }
}
