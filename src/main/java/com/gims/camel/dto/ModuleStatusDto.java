package com.gims.camel.dto;

import com.gims.camel.entity.ModuleStatusLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 모듈 상태 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleStatusDto {

    private String moduleId;
    private String moduleName;
    private String moduleUrl;
    private String status;          // CONNECTED, DISCONNECTED, ERROR, UNKNOWN, INACTIVE
    private String prevStatus;
    private String useYn;           // Y: 활성, N: 비활성화
    private Long responseTimeMs;
    private Integer httpStatusCode;
    private String errorMessage;
    private LocalDateTime lastCheckDt;

    /**
     * Entity로부터 생성
     */
    public static ModuleStatusDto fromEntity(ModuleStatusLogEntity entity) {
        return ModuleStatusDto.builder()
                .moduleId(entity.getModuleId())
                .moduleName(entity.getModuleName())
                .moduleUrl(entity.getModuleUrl())
                .status(entity.getStatus())
                .prevStatus(entity.getPrevStatus())
                .responseTimeMs(entity.getResponseTimeMs())
                .httpStatusCode(entity.getHttpStatusCode())
                .errorMessage(entity.getErrorMessage())
                .lastCheckDt(entity.getCheckDt())
                .build();
    }
}
