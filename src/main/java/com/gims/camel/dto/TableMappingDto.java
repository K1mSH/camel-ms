package com.gims.camel.dto;

import com.gims.camel.entity.TableMappingEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 테이블 매핑 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableMappingDto {

    private Long tableMappingId;
    private String moduleId;
    private String mappingName;
    private String sourceTable;
    private String targetTable;

    // PK 컬럼 정보 (검증용)
    private String pkColumn;
    private String targetPkColumn;

    // 기간 필터링용 날짜 컬럼
    private String sourceDateColumn;

    // 사용 여부
    private String useYn;

    private LocalDateTime regDt;
    private LocalDateTime updDt;

    // 컬럼 매핑 리스트
    private List<ColumnMappingDto> columnMappings;

    public static TableMappingDto fromEntity(TableMappingEntity entity) {
        return TableMappingDto.builder()
                .tableMappingId(entity.getTableMappingId())
                .moduleId(entity.getModuleId())
                .mappingName(entity.getMappingName())
                .sourceTable(entity.getSourceTable())
                .targetTable(entity.getTargetTable())
                .pkColumn(entity.getPkColumn())
                .targetPkColumn(entity.getTargetPkColumn())
                .sourceDateColumn(entity.getSourceDateColumn())
                .useYn(entity.getUseYn())
                .regDt(entity.getRegDt())
                .updDt(entity.getUpdDt())
                .build();
    }

    public TableMappingEntity toEntity() {
        return TableMappingEntity.builder()
                .tableMappingId(this.tableMappingId)
                .moduleId(this.moduleId)
                .mappingName(this.mappingName)
                .sourceTable(this.sourceTable)
                .targetTable(this.targetTable)
                .pkColumn(this.pkColumn)
                .targetPkColumn(this.targetPkColumn)
                .sourceDateColumn(this.sourceDateColumn)
                .useYn(this.useYn != null ? this.useYn : "Y")
                .build();
    }
}
