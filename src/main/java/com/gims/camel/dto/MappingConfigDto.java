package com.gims.camel.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 전체 매핑 설정 DTO
 * sample-module로 전송될 매핑 정보
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MappingConfigDto {

    private String moduleId;
    private String moduleName;
    private List<TableMappingDto> tableMappings;

    /**
     * 단순 컬럼 매핑 정보 (테이블 매핑 없이 사용할 경우)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimpleColumnMapping {
        private String sourceColumn;
        private String targetColumn;
        private String sourceColumnType;
        private String targetColumnType;
        private String transformRule;
        private boolean isPrimaryKey;
        private boolean isRequired;
        private String defaultValue;
    }
}
