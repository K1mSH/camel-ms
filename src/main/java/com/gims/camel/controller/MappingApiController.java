package com.gims.camel.controller;

import com.gims.camel.dto.ColumnMappingDto;
import com.gims.camel.dto.MappingConfigDto;
import com.gims.camel.dto.TableMappingDto;
import com.gims.camel.service.MappingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 매핑 관리 REST API Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/mapping")
@RequiredArgsConstructor
public class MappingApiController {

    private final MappingService mappingService;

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
}
