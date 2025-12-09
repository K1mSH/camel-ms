package com.gims.camel.dto;

import com.gims.camel.entity.ProcedureExecutionLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 프로시저 실행 로그 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcedureExecutionLogDto {

    private Long logId;
    private String procedureId;
    private String procedureName;
    private String execType;
    private String executedSql;
    private String execStatus;
    private LocalDateTime execStartDt;
    private LocalDateTime execEndDt;
    private Long execDurationMs;
    private Integer affectedRows;
    private Integer resultRows;
    private String errorMessage;
    private String errorDetail;
    private String executedBy;
    private LocalDateTime regDt;

    public static ProcedureExecutionLogDto fromEntity(ProcedureExecutionLogEntity entity) {
        if (entity == null) return null;
        return ProcedureExecutionLogDto.builder()
                .logId(entity.getLogId())
                .procedureId(entity.getProcedureId())
                .procedureName(entity.getProcedureName())
                .execType(entity.getExecType())
                .executedSql(entity.getExecutedSql())
                .execStatus(entity.getExecStatus())
                .execStartDt(entity.getExecStartDt())
                .execEndDt(entity.getExecEndDt())
                .execDurationMs(entity.getExecDurationMs())
                .affectedRows(entity.getAffectedRows())
                .resultRows(entity.getResultRows())
                .errorMessage(entity.getErrorMessage())
                .errorDetail(entity.getErrorDetail())
                .executedBy(entity.getExecutedBy())
                .regDt(entity.getRegDt())
                .build();
    }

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
