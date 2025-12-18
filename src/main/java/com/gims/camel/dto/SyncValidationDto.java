package com.gims.camel.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gims.camel.entity.SyncValidationLogEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sync 검증 결과 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncValidationDto {

    private Long validationId;
    private Long execId;
    private String moduleId;
    private String sourceTable;
    private String targetTable;
    private Long sourceCount;
    private Long targetCount;
    private Boolean countMatch;
    private Integer missingIdsCount;
    private List<String> missingIds;
    private Boolean idMatch;
    private String validationResult;
    private String errorMessage;
    private LocalDateTime syncStartDt;
    private LocalDateTime syncEndDt;
    private LocalDateTime validationDt;

    /**
     * Entity -> DTO 변환
     */
    public static SyncValidationDto fromEntity(SyncValidationLogEntity entity) {
        List<String> missingIds = new ArrayList<>();
        if (entity.getMissingIdsJson() != null && !entity.getMissingIdsJson().isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                missingIds = mapper.readValue(entity.getMissingIdsJson(), new TypeReference<List<String>>() {});
            } catch (Exception e) {
                // JSON 파싱 실패 시 빈 리스트
            }
        }

        return SyncValidationDto.builder()
                .validationId(entity.getValidationId())
                .execId(entity.getExecId())
                .moduleId(entity.getModuleId())
                .sourceTable(entity.getSourceTable())
                .targetTable(entity.getTargetTable())
                .sourceCount(entity.getSourceCount())
                .targetCount(entity.getTargetCount())
                .countMatch(entity.getCountMatch())
                .missingIdsCount(entity.getMissingIdsCount())
                .missingIds(missingIds)
                .idMatch(entity.getIdMatch())
                .validationResult(entity.getValidationResult())
                .errorMessage(entity.getErrorMessage())
                .syncStartDt(entity.getSyncStartDt())
                .syncEndDt(entity.getSyncEndDt())
                .validationDt(entity.getValidationDt())
                .build();
    }
}
