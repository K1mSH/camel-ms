package com.gims.camel.dto;

import com.gims.camel.entity.ColumnMappingEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 컬럼 매핑 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ColumnMappingDto {

    private Long mappingId;
    private String moduleId;
    private String sourceTable;
    private String sourceColumn;
    private String targetTable;
    private String targetColumn;
    private LocalDateTime regDt;
    private LocalDateTime updDt;

    public static ColumnMappingDto fromEntity(ColumnMappingEntity entity) {
        return ColumnMappingDto.builder()
                .mappingId(entity.getMappingId())
                .moduleId(entity.getModuleId())
                .sourceTable(entity.getSourceTable())
                .sourceColumn(entity.getSourceColumn())
                .targetTable(entity.getTargetTable())
                .targetColumn(entity.getTargetColumn())
                .regDt(entity.getRegDt())
                .updDt(entity.getUpdDt())
                .build();
    }

    public ColumnMappingEntity toEntity() {
        return ColumnMappingEntity.builder()
                .mappingId(this.mappingId)
                .moduleId(this.moduleId)
                .sourceTable(this.sourceTable)
                .sourceColumn(this.sourceColumn)
                .targetTable(this.targetTable)
                .targetColumn(this.targetColumn)
                .build();
    }
}
