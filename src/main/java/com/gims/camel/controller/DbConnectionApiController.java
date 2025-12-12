package com.gims.camel.controller;

import com.gims.camel.dto.DbConnectionDto;
import com.gims.camel.service.DynamicDataSourceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DB 연결정보 관리 REST API 컨트롤러
 */
@Slf4j
@RestController
@RequestMapping("/api/connection")
@RequiredArgsConstructor
public class DbConnectionApiController {

    private final DynamicDataSourceService dynamicDataSourceService;

    /**
     * 전체 연결정보 목록 조회
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllConnections() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<DbConnectionDto> connections = dynamicDataSourceService.getAllConnections();
            result.put("success", true);
            result.put("data", connections);
            result.put("count", connections.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결정보 목록 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 활성 연결정보 목록 조회 (드롭다운용)
     */
    @GetMapping("/active")
    public ResponseEntity<Map<String, Object>> getActiveConnections() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<DbConnectionDto> connections = dynamicDataSourceService.getActiveConnections();
            result.put("success", true);
            result.put("data", connections);
            result.put("count", connections.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("활성 연결정보 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결정보 단건 조회
     */
    @GetMapping("/{connectionId}")
    public ResponseEntity<Map<String, Object>> getConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            return dynamicDataSourceService.getConnection(connectionId)
                    .map(connection -> {
                        result.put("success", true);
                        result.put("data", connection);
                        return ResponseEntity.ok(result);
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "연결정보를 찾을 수 없습니다: " + connectionId);
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            log.error("연결정보 조회 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결정보 저장 (생성/수정)
     */
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> saveConnection(@RequestBody DbConnectionDto dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            DbConnectionDto saved = dynamicDataSourceService.saveConnection(dto);
            result.put("success", true);
            result.put("data", saved);
            result.put("message", "연결정보가 저장되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결정보 저장 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결정보 삭제
     */
    @DeleteMapping("/{connectionId}")
    public ResponseEntity<Map<String, Object>> deleteConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            dynamicDataSourceService.deleteConnection(connectionId);
            result.put("success", true);
            result.put("message", "연결정보가 삭제되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결정보 삭제 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결 활성화
     */
    @PostMapping("/{connectionId}/activate")
    public ResponseEntity<Map<String, Object>> activateConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            dynamicDataSourceService.toggleConnection(connectionId, true);
            result.put("success", true);
            result.put("message", "연결이 활성화되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결 활성화 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결 비활성화
     */
    @PostMapping("/{connectionId}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivateConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            dynamicDataSourceService.toggleConnection(connectionId, false);
            result.put("success", true);
            result.put("message", "연결이 비활성화되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결 비활성화 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결 테스트 (저장된 연결정보)
     */
    @PostMapping("/{connectionId}/test")
    public ResponseEntity<Map<String, Object>> testConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            DbConnectionDto testResult = dynamicDataSourceService.testConnection(connectionId);
            result.put("success", true);
            result.put("data", testResult);
            result.put("testSuccess", "Y".equals(testResult.getTestSuccessYn()));
            result.put("message", testResult.getLastTestMessage());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결 테스트 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("testSuccess", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 연결 테스트 (저장 전 임시 테스트)
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> testConnectionBeforeSave(@RequestBody DbConnectionDto dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            DbConnectionDto testResult = dynamicDataSourceService.testConnectionWithDto(dto);
            result.put("success", true);
            result.put("data", testResult);
            result.put("testSuccess", "Y".equals(testResult.getTestSuccessYn()));
            result.put("message", testResult.getLastTestMessage());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("연결 테스트 실패", e);
            result.put("success", false);
            result.put("testSuccess", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * DataSource 캐시 갱신
     */
    @PostMapping("/{connectionId}/refresh")
    public ResponseEntity<Map<String, Object>> refreshDataSource(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            dynamicDataSourceService.refreshDataSource(connectionId);
            result.put("success", true);
            result.put("message", "DataSource 캐시가 갱신되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("DataSource 갱신 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 캐시된 DataSource 상태 조회
     */
    @GetMapping("/{connectionId}/status")
    public ResponseEntity<Map<String, Object>> getDataSourceStatus(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> status = dynamicDataSourceService.getDataSourceStatus(connectionId);
            result.put("success", true);
            result.put("data", status);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("DataSource 상태 조회 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 캐시된 DataSource 목록 조회
     */
    @GetMapping("/cached")
    public ResponseEntity<Map<String, Object>> getCachedConnections() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> cachedIds = dynamicDataSourceService.getCachedConnectionIds();
            result.put("success", true);
            result.put("data", cachedIds);
            result.put("count", cachedIds.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("캐시된 DataSource 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * DB 유형 목록 조회 (폼 선택용)
     */
    @GetMapping("/db-types")
    public ResponseEntity<Map<String, Object>> getDbTypes() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", List.of(
                Map.of("value", "POSTGRESQL", "label", "PostgreSQL", "defaultPort", 5432),
                Map.of("value", "ORACLE", "label", "Oracle (SID)", "defaultPort", 1521),
                Map.of("value", "ORACLE_SERVICE", "label", "Oracle (Service Name)", "defaultPort", 1521),
                Map.of("value", "MYSQL", "label", "MySQL", "defaultPort", 3306),
                Map.of("value", "MSSQL", "label", "MS SQL Server", "defaultPort", 1433),
                Map.of("value", "H2", "label", "H2 Database", "defaultPort", 9092),
                Map.of("value", "H2_MEM", "label", "H2 In-Memory", "defaultPort", 0)
        ));
        return ResponseEntity.ok(result);
    }

    /**
     * 기본 연결정보 조회
     */
    @GetMapping("/default")
    public ResponseEntity<Map<String, Object>> getDefaultConnection() {
        Map<String, Object> result = new HashMap<>();
        try {
            return dynamicDataSourceService.getDefaultConnection()
                    .map(connection -> {
                        result.put("success", true);
                        result.put("data", connection);
                        return ResponseEntity.ok(result);
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "기본 연결정보가 설정되지 않았습니다.");
                        return ResponseEntity.ok(result);
                    });
        } catch (Exception e) {
            log.error("기본 연결정보 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 기본 연결로 설정
     */
    @PostMapping("/{connectionId}/set-default")
    public ResponseEntity<Map<String, Object>> setDefaultConnection(@PathVariable String connectionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            dynamicDataSourceService.getConnection(connectionId)
                    .orElseThrow(() -> new RuntimeException("연결정보를 찾을 수 없습니다: " + connectionId));

            DbConnectionDto dto = DbConnectionDto.builder()
                    .connectionId(connectionId)
                    .isDefault("Y")
                    .build();
            dynamicDataSourceService.saveDefaultConnection(dto);

            result.put("success", true);
            result.put("message", "기본 연결로 설정되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("기본 연결 설정 실패: connectionId={}", connectionId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 평문 비밀번호 암호화 마이그레이션
     */
    @PostMapping("/migrate-passwords")
    public ResponseEntity<Map<String, Object>> migratePasswords() {
        Map<String, Object> result = new HashMap<>();
        try {
            int migrated = dynamicDataSourceService.migratePasswordsToEncrypted();
            result.put("success", true);
            result.put("migrated", migrated);
            result.put("message", migrated + "건의 비밀번호가 암호화되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("비밀번호 마이그레이션 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }
}
