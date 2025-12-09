package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 프로시저 실행 로그 Entity
 */
@Entity
@Table(name = "PROCEDURE_EXEC_LOG_TB", indexes = {
    @Index(name = "IDX_PROC_LOG_PROC_ID", columnList = "PROCEDURE_ID"),
    @Index(name = "IDX_PROC_LOG_EXEC_DT", columnList = "EXEC_START_DT"),
    @Index(name = "IDX_PROC_LOG_STATUS", columnList = "EXEC_STATUS")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcedureExecutionLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LOG_ID")
    private Long logId;

    @Column(name = "PROCEDURE_ID", length = 50, nullable = false)
    private String procedureId;

    @Column(name = "PROCEDURE_NAME", length = 200)
    private String procedureName;

    /**
     * 실행 유형: SCHEDULED (스케줄), MANUAL (수동)
     */
    @Column(name = "EXEC_TYPE", length = 20)
    @Builder.Default
    private String execType = "SCHEDULED";

    /**
     * 실행된 SQL 쿼리 (실행 시점의 스냅샷)
     */
    @Lob
    @Column(name = "EXECUTED_SQL")
    private String executedSql;

    /**
     * 실행 상태: RUNNING, SUCCESS, FAILED
     */
    @Column(name = "EXEC_STATUS", length = 20)
    private String execStatus;

    /**
     * 실행 시작 시간
     */
    @Column(name = "EXEC_START_DT")
    private LocalDateTime execStartDt;

    /**
     * 실행 종료 시간
     */
    @Column(name = "EXEC_END_DT")
    private LocalDateTime execEndDt;

    /**
     * 실행 소요 시간 (밀리초)
     */
    @Column(name = "EXEC_DURATION_MS")
    private Long execDurationMs;

    /**
     * 영향 받은 행 수 (INSERT, UPDATE, DELETE의 경우)
     */
    @Column(name = "AFFECTED_ROWS")
    private Integer affectedRows;

    /**
     * SELECT 결과 행 수
     */
    @Column(name = "RESULT_ROWS")
    private Integer resultRows;

    /**
     * 에러 메시지 (실패 시)
     */
    @Column(name = "ERROR_MESSAGE", length = 2000)
    private String errorMessage;

    /**
     * 에러 상세 (스택트레이스)
     */
    @Lob
    @Column(name = "ERROR_DETAIL")
    private String errorDetail;

    /**
     * 실행자 (수동 실행 시)
     */
    @Column(name = "EXECUTED_BY", length = 100)
    private String executedBy;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    public boolean isSuccess() {
        return "SUCCESS".equalsIgnoreCase(this.execStatus);
    }

    public boolean isRunning() {
        return "RUNNING".equalsIgnoreCase(this.execStatus);
    }

    public boolean isFailed() {
        return "FAILED".equalsIgnoreCase(this.execStatus);
    }
}
