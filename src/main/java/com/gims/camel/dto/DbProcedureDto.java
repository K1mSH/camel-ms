package com.gims.camel.dto;

import com.gims.camel.entity.DbProcedureEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DB 프로시저 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DbProcedureDto {

    private String procedureId;
    private String procedureName;
    private String procedureDesc;
    private String sqlQuery;
    private String queryType;
    private String scheduleCron;
    private String useYn;
    private String managerName;
    private String managerEmail;
    private Integer timeoutSeconds;
    private LocalDateTime lastExecTime;
    private String lastExecStatus;
    private String lastExecResult;
    private Integer execPriority;
    private String connectionId;      // 대상 DB 연결 ID
    private String connectionName;    // 연결 이름 (표시용)
    private Integer retryCount;
    private Integer consecutiveFailures;
    private LocalDateTime regDt;
    private LocalDateTime updDt;

    public static DbProcedureDto fromEntity(DbProcedureEntity entity) {
        if (entity == null) return null;
        return DbProcedureDto.builder()
                .procedureId(entity.getProcedureId())
                .procedureName(entity.getProcedureName())
                .procedureDesc(entity.getProcedureDesc())
                .sqlQuery(entity.getSqlQuery())
                .queryType(entity.getQueryType())
                .scheduleCron(entity.getScheduleCron())
                .useYn(entity.getUseYn())
                .managerName(entity.getManagerName())
                .managerEmail(entity.getManagerEmail())
                .timeoutSeconds(entity.getTimeoutSeconds())
                .lastExecTime(entity.getLastExecTime())
                .lastExecStatus(entity.getLastExecStatus())
                .lastExecResult(entity.getLastExecResult())
                .execPriority(entity.getExecPriority())
                .connectionId(entity.getConnectionId())
                .retryCount(entity.getRetryCount())
                .consecutiveFailures(entity.getConsecutiveFailures())
                .regDt(entity.getRegDt())
                .updDt(entity.getUpdDt())
                .build();
    }

    public DbProcedureEntity toEntity() {
        return DbProcedureEntity.builder()
                .procedureId(this.procedureId)
                .procedureName(this.procedureName)
                .procedureDesc(this.procedureDesc)
                .sqlQuery(this.sqlQuery)
                .queryType(this.queryType)
                .scheduleCron(this.scheduleCron)
                .useYn(this.useYn != null ? this.useYn : "Y")
                .managerName(this.managerName)
                .managerEmail(this.managerEmail)
                .timeoutSeconds(this.timeoutSeconds != null ? this.timeoutSeconds : 300)
                .execPriority(this.execPriority != null ? this.execPriority : 10)
                .connectionId(this.connectionId)
                .retryCount(this.retryCount != null ? this.retryCount : 0)
                .build();
    }
}
