package com.gims.camel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 프로시저 실행 통계 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcedureStatsDto {

    private String procedureId;
    private String procedureName;
    private Long totalExecutions;
    private Long successCount;
    private Long failedCount;
    private Double successRate;
    private Double avgDurationMs;
}
