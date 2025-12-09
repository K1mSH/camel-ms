package com.gims.camel.dto;

import com.gims.camel.entity.ModuleStatusLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 모듈 상태 로그 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleStatusLogDto {

    private Long logId;
    private String moduleId;
    private String moduleName;
    private String moduleUrl;
    private String status;
    private String prevStatus;
    private Long responseTimeMs;
    private Integer httpStatusCode;
    private String errorMessage;
    private String errorDetail;
    private LocalDateTime checkDt;

    /**
     * Entity로부터 생성
     */
    public static ModuleStatusLogDto fromEntity(ModuleStatusLogEntity entity) {
        return ModuleStatusLogDto.builder()
                .logId(entity.getLogId())
                .moduleId(entity.getModuleId())
                .moduleName(entity.getModuleName())
                .moduleUrl(entity.getModuleUrl())
                .status(entity.getStatus())
                .prevStatus(entity.getPrevStatus())
                .responseTimeMs(entity.getResponseTimeMs())
                .httpStatusCode(entity.getHttpStatusCode())
                .errorMessage(entity.getErrorMessage())
                .errorDetail(entity.getErrorDetail())
                .checkDt(entity.getCheckDt())
                .build();
    }
}
