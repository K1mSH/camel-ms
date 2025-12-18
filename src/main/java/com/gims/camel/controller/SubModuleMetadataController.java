package com.gims.camel.controller;

import com.gims.camel.service.SubModuleMetadataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 하위 모듈 메타데이터 API 컨트롤러
 *
 * 하위 모듈의 Source/Target DB 테이블 및 컬럼 정보를 조회합니다.
 * 테이블 매핑 및 컬럼 매핑 시 select box 옵션을 제공합니다.
 */
@Slf4j
@RestController
@RequestMapping("/api/submodule/metadata")
@RequiredArgsConstructor
public class SubModuleMetadataController {

    private final SubModuleMetadataService subModuleMetadataService;

    /**
     * 하위 모듈의 DB 연결 정보 조회
     */
    @GetMapping("/{moduleId}/info")
    public ResponseEntity<Map<String, Object>> getDbInfo(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> info = subModuleMetadataService.getDbInfo(moduleId);
            result.put("success", true);
            result.put("data", info);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 DB 정보 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 하위 모듈의 Source DB 테이블 목록 조회
     */
    @GetMapping("/{moduleId}/tables/source")
    public ResponseEntity<Map<String, Object>> getSourceTables(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> tables = subModuleMetadataService.getSourceTables(moduleId);
            result.put("success", true);
            result.put("data", tables);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 Source 테이블 목록 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 하위 모듈의 Target DB 테이블 목록 조회
     */
    @GetMapping("/{moduleId}/tables/target")
    public ResponseEntity<Map<String, Object>> getTargetTables(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> tables = subModuleMetadataService.getTargetTables(moduleId);
            result.put("success", true);
            result.put("data", tables);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 Target 테이블 목록 조회 오류: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 하위 모듈의 Source DB 컬럼 목록 조회
     */
    @GetMapping("/{moduleId}/columns/source")
    public ResponseEntity<Map<String, Object>> getSourceColumns(
            @PathVariable String moduleId,
            @RequestParam String tableName) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> columns = subModuleMetadataService.getSourceColumns(moduleId, tableName);
            result.put("success", true);
            result.put("data", columns);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 Source 컬럼 목록 조회 오류: moduleId={}, tableName={}", moduleId, tableName, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 하위 모듈의 Target DB 컬럼 목록 조회
     */
    @GetMapping("/{moduleId}/columns/target")
    public ResponseEntity<Map<String, Object>> getTargetColumns(
            @PathVariable String moduleId,
            @RequestParam String tableName) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> columns = subModuleMetadataService.getTargetColumns(moduleId, tableName);
            result.put("success", true);
            result.put("data", columns);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 Target 컬럼 목록 조회 오류: moduleId={}, tableName={}", moduleId, tableName, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 하위 모듈의 양쪽 DB 컬럼 비교 정보 조회
     */
    @GetMapping("/{moduleId}/compare")
    public ResponseEntity<Map<String, Object>> getCompareColumns(
            @PathVariable String moduleId,
            @RequestParam String sourceTable,
            @RequestParam String targetTable,
            @RequestParam(required = false, defaultValue = "true") boolean excludeAutoGenerated) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> compare = subModuleMetadataService.getCompareColumns(moduleId, sourceTable, targetTable, excludeAutoGenerated);
            result.put("success", true);
            result.put("sourceColumns", compare.get("sourceColumns"));
            result.put("targetColumns", compare.get("targetColumns"));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("하위 모듈 컬럼 비교 조회 오류: moduleId={}, sourceTable={}, targetTable={}", moduleId, sourceTable, targetTable, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }
}
