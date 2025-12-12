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
 * DB 프로시저 정의 Entity
 * DB에 저장된 쿼리를 스케줄에 따라 실행
 */
@Entity
@Table(name = "DB_PROCEDURE_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DbProcedureEntity {

    @Id
    @Column(name = "PROCEDURE_ID", length = 50)
    private String procedureId;

    @Column(name = "PROCEDURE_NAME", length = 200, nullable = false)
    private String procedureName;

    @Column(name = "PROCEDURE_DESC", length = 1000)
    private String procedureDesc;

    /**
     * 실행할 SQL 쿼리 (INSERT, UPDATE, DELETE, SELECT 또는 프로시저 호출)
     */
    //@Lob
    @Column(name = "SQL_QUERY", nullable = false)
    private String sqlQuery;

    /**
     * 쿼리 타입: SELECT, INSERT, UPDATE, DELETE, CALL (프로시저 호출)
     */
    @Column(name = "QUERY_TYPE", length = 20)
    @Builder.Default
    private String queryType = "SELECT";

    /**
     * 스케줄 Cron 표현식 (예: 0 0/5 * * * ? - 5분마다)
     */
    @Column(name = "SCHEDULE_CRON", length = 100)
    private String scheduleCron;

    /**
     * 사용 여부
     */
    @Column(name = "USE_YN", length = 1)
    @Builder.Default
    private String useYn = "Y";

    /**
     * 담당자 이름
     */
    @Column(name = "MANAGER_NAME", length = 50)
    private String managerName;

    /**
     * 담당자 이메일
     */
    @Column(name = "MANAGER_EMAIL", length = 100)
    private String managerEmail;

    /**
     * 타임아웃 (초)
     */
    @Column(name = "TIMEOUT_SECONDS")
    @Builder.Default
    private Integer timeoutSeconds = 300;

    /**
     * 마지막 실행 시간
     */
    @Column(name = "LAST_EXEC_TIME")
    private LocalDateTime lastExecTime;

    /**
     * 마지막 실행 상태: SUCCESS, FAILED, RUNNING
     */
    @Column(name = "LAST_EXEC_STATUS", length = 20)
    private String lastExecStatus;

    /**
     * 마지막 실행 결과 (affected rows 또는 에러 메시지)
     */
    @Column(name = "LAST_EXEC_RESULT", length = 2000)
    private String lastExecResult;

    /**
     * 실행 우선순위 (낮을수록 먼저 실행)
     */
    @Column(name = "EXEC_PRIORITY")
    @Builder.Default
    private Integer execPriority = 10;

    /**
     * 대상 DB 연결 ID (null이면 기본 DataSource 사용)
     */
    @Column(name = "CONNECTION_ID", length = 50)
    private String connectionId;

    /**
     * 실패 시 재시도 횟수
     */
    @Column(name = "RETRY_COUNT")
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * 연속 실패 횟수 (자동 비활성화용)
     */
    @Column(name = "CONSECUTIVE_FAILURES")
    @Builder.Default
    private Integer consecutiveFailures = 0;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;

    public boolean isActive() {
        return "Y".equalsIgnoreCase(this.useYn);
    }

    public boolean hasSchedule() {
        return this.scheduleCron != null && !this.scheduleCron.isEmpty();
    }
}
