package com.gims.camel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 대시보드 통계 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDto {

    /**
     * 전체 모듈 수 (ID 기준, useYn 무관)
     */
    private long totalCount;

    /**
     * 활성 모듈 수 (useYn='Y' AND status='CONNECTED')
     */
    private long activeCount;

    /**
     * 비활성화 모듈 수 (useYn='N')
     */
    private long inactiveCount;

    /**
     * 오류 모듈 수 (useYn='Y' AND status IN ('DISCONNECTED', 'ERROR'))
     */
    private long errorCount;
}
