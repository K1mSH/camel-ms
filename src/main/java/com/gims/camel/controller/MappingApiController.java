package com.gims.camel.controller;

import com.gims.camel.dto.ColumnMappingDto;
import com.gims.camel.dto.ColumnMetadataDto;
import com.gims.camel.dto.MappingConfigDto;
import com.gims.camel.dto.TableMappingDto;
import com.gims.camel.service.DynamicDataSourceService;
import com.gims.camel.service.MappingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 매핑 관리 REST API Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/mapping")
@RequiredArgsConstructor
public class MappingApiController {

    private final MappingService mappingService;
    private final DynamicDataSourceService dynamicDataSourceService;

    // ==================== 테이블 매핑 API ====================

    /**
     * 테이블 매핑 목록 조회
     */
    @GetMapping("/table/{moduleId}")
    public ResponseEntity<Map<String, Object>> getTableMappings(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<TableMappingDto> mappings = mappingService.getTableMappings(moduleId);
            result.put("success", true);
            result.put("data", mappings);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("테이블 매핑 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 테이블 매핑 상세 조회
     */
    @GetMapping("/table/detail/{tableMappingId}")
    public ResponseEntity<Map<String, Object>> getTableMapping(@PathVariable Long tableMappingId) {
        Map<String, Object> result = new HashMap<>();
        try {
            return mappingService.getTableMapping(tableMappingId)
                    .map(dto -> {
                        result.put("success", true);
                        result.put("data", dto);
                        return ResponseEntity.ok(result);
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "테이블 매핑을 찾을 수 없습니다");
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            log.error("테이블 매핑 상세 조회 오류: id={}", tableMappingId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 테이블 매핑 저장
     */
    @PostMapping("/table")
    public ResponseEntity<Map<String, Object>> saveTableMapping(@RequestBody TableMappingDto dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            TableMappingDto saved = mappingService.saveTableMapping(dto);
            result.put("success", true);
            result.put("data", saved);
            result.put("message", "저장되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("테이블 매핑 저장 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 테이블 매핑 삭제
     */
    @DeleteMapping("/table/{tableMappingId}")
    public ResponseEntity<Map<String, Object>> deleteTableMapping(@PathVariable Long tableMappingId) {
        Map<String, Object> result = new HashMap<>();
        try {
            mappingService.deleteTableMapping(tableMappingId);
            result.put("success", true);
            result.put("message", "삭제되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("테이블 매핑 삭제 오류: id={}", tableMappingId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    // ==================== 컬럼 매핑 API ====================

    /**
     * 컬럼 매핑 목록 조회 (모듈별)
     */
    @GetMapping("/column/{moduleId}")
    public ResponseEntity<Map<String, Object>> getColumnMappings(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ColumnMappingDto> mappings = mappingService.getAllColumnMappings(moduleId);
            result.put("success", true);
            result.put("data", mappings);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 매핑 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 매핑 목록 조회 (테이블별)
     */
    @GetMapping("/column/{moduleId}/{sourceTable}/{targetTable}")
    public ResponseEntity<Map<String, Object>> getColumnMappingsByTable(
            @PathVariable String moduleId,
            @PathVariable String sourceTable,
            @PathVariable String targetTable) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ColumnMappingDto> mappings = mappingService.getColumnMappings(moduleId, sourceTable, targetTable);
            result.put("success", true);
            result.put("data", mappings);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 매핑 조회 오류: moduleId={}, sourceTable={}, targetTable={}",
                    moduleId, sourceTable, targetTable, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 매핑 상세 조회
     */
    @GetMapping("/column/detail/{mappingId}")
    public ResponseEntity<Map<String, Object>> getColumnMapping(@PathVariable Long mappingId) {
        Map<String, Object> result = new HashMap<>();
        try {
            return mappingService.getColumnMapping(mappingId)
                    .map(dto -> {
                        result.put("success", true);
                        result.put("data", dto);
                        return ResponseEntity.ok(result);
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "컬럼 매핑을 찾을 수 없습니다");
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            log.error("컬럼 매핑 상세 조회 오류: id={}", mappingId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 매핑 저장
     */
    @PostMapping("/column")
    public ResponseEntity<Map<String, Object>> saveColumnMapping(@RequestBody ColumnMappingDto dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            ColumnMappingDto saved = mappingService.saveColumnMapping(dto);
            result.put("success", true);
            result.put("data", saved);
            result.put("message", "저장되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 매핑 저장 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 매핑 일괄 저장
     */
    @PostMapping("/column/batch")
    public ResponseEntity<Map<String, Object>> saveColumnMappings(@RequestBody List<ColumnMappingDto> dtoList) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ColumnMappingDto> saved = mappingService.saveColumnMappings(dtoList);
            result.put("success", true);
            result.put("data", saved);
            result.put("message", saved.size() + "건이 저장되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 매핑 일괄 저장 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 매핑 삭제
     */
    @DeleteMapping("/column/{mappingId}")
    public ResponseEntity<Map<String, Object>> deleteColumnMapping(@PathVariable Long mappingId) {
        Map<String, Object> result = new HashMap<>();
        try {
            mappingService.deleteColumnMapping(mappingId);
            result.put("success", true);
            result.put("message", "삭제되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 매핑 삭제 오류: id={}", mappingId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    // ==================== 전체 매핑 설정 API ====================

    /**
     * 전체 매핑 설정 조회 (모듈 실행 시 전달용)
     */
    @GetMapping("/config/{moduleId}")
    public ResponseEntity<Map<String, Object>> getMappingConfig(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            MappingConfigDto config = mappingService.getMappingConfig(moduleId);
            if (config != null) {
                result.put("success", true);
                result.put("data", config);
                return ResponseEntity.ok(result);
            } else {
                result.put("success", false);
                result.put("message", "모듈을 찾을 수 없습니다");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("매핑 설정 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 전체 매핑 설정 저장
     */
    @PostMapping("/config")
    public ResponseEntity<Map<String, Object>> saveMappingConfig(@RequestBody MappingConfigDto config) {
        Map<String, Object> result = new HashMap<>();
        try {
            mappingService.saveMappingConfig(config);
            result.put("success", true);
            result.put("message", "매핑 설정이 저장되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("매핑 설정 저장 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    // ==================== 컬럼 메타데이터 API ====================

    /**
     * 테이블 컬럼 메타데이터 조회
     */
    @GetMapping("/metadata/columns/{connectionId}")
    public ResponseEntity<Map<String, Object>> getTableColumns(
            @PathVariable String connectionId,
            @RequestParam String tableName,
            @RequestParam(required = false, defaultValue = "false") boolean excludeAutoGenerated) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ColumnMetadataDto> columns = dynamicDataSourceService.getTableColumns(connectionId, tableName);

            // 자동생성 컬럼 제외 옵션
            if (excludeAutoGenerated) {
                columns = columns.stream()
                        .filter(col -> !col.isAutoGenerated())
                        .collect(Collectors.toList());
            }

            result.put("success", true);
            result.put("data", columns);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("컬럼 메타데이터 조회 오류: connectionId={}, tableName={}", connectionId, tableName, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 테이블 목록 조회
     */
    @GetMapping("/metadata/tables/{connectionId}")
    public ResponseEntity<Map<String, Object>> getTableList(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> tables = dynamicDataSourceService.getTableList(connectionId);
            result.put("success", true);
            result.put("data", tables);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("테이블 목록 조회 오류: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 양쪽 테이블 컬럼 메타데이터 조회 (매핑 뷰용)
     */
    @GetMapping("/metadata/compare")
    public ResponseEntity<Map<String, Object>> getColumnsForMapping(
            @RequestParam String sourceConnectionId,
            @RequestParam String sourceTable,
            @RequestParam String targetConnectionId,
            @RequestParam String targetTable,
            @RequestParam(required = false, defaultValue = "true") boolean excludeTargetAutoGenerated) {
        Map<String, Object> result = new HashMap<>();
        try {
            // Source 테이블 컬럼 조회
            List<ColumnMetadataDto> sourceColumns = dynamicDataSourceService.getTableColumns(sourceConnectionId, sourceTable);

            // Target 테이블 컬럼 조회
            List<ColumnMetadataDto> targetColumns = dynamicDataSourceService.getTableColumns(targetConnectionId, targetTable);

            // Target 자동생성 컬럼 제외 옵션
            if (excludeTargetAutoGenerated) {
                targetColumns = targetColumns.stream()
                        .filter(col -> !col.isAutoGenerated())
                        .collect(Collectors.toList());
            }

            result.put("success", true);
            result.put("sourceColumns", sourceColumns);
            result.put("targetColumns", targetColumns);

            // 타입 그룹별 호환 정보 제공
            Map<String, List<String>> typeCompatibility = new HashMap<>();
            typeCompatibility.put("STRING", List.of("VARCHAR", "CHAR", "TEXT", "CLOB", "NVARCHAR", "STRING"));
            typeCompatibility.put("NUMBER", List.of("INT", "BIGINT", "NUMBER", "DECIMAL", "FLOAT", "DOUBLE", "NUMERIC"));
            typeCompatibility.put("DATE", List.of("DATE", "DATETIME", "TIMESTAMP", "TIME"));
            typeCompatibility.put("BOOLEAN", List.of("BOOLEAN", "BIT", "BOOL"));
            typeCompatibility.put("BINARY", List.of("BLOB", "BINARY", "BYTEA", "RAW"));
            result.put("typeCompatibility", typeCompatibility);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("매핑용 컬럼 조회 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 컬럼 타입 호환성 확인
     */
    @GetMapping("/metadata/compatibility")
    public ResponseEntity<Map<String, Object>> checkTypeCompatibility(
            @RequestParam String sourceType,
            @RequestParam String targetType) {
        Map<String, Object> result = new HashMap<>();
        try {
            ColumnMetadataDto source = new ColumnMetadataDto();
            source.setDataType(sourceType);
            source.normalizeType();

            ColumnMetadataDto target = new ColumnMetadataDto();
            target.setDataType(targetType);
            target.normalizeType();

            boolean compatible = source.isCompatibleWith(target);

            result.put("success", true);
            result.put("compatible", compatible);
            result.put("sourceTypeGroup", source.getTypeGroup());
            result.put("targetTypeGroup", target.getTypeGroup());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("타입 호환성 확인 오류", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }
}
