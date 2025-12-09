package com.gims.camel.controller;

import com.gims.camel.dto.ModuleStatusDto;
import com.gims.camel.dto.ModuleStatusLogDto;
import com.gims.camel.service.ModuleMonitoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 모듈 모니터링 API Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/monitoring")
@RequiredArgsConstructor
public class ModuleMonitoringController {

    private final ModuleMonitoringService monitoringService;

    /**
     * 전체 모듈 현재 상태 조회
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAllModuleStatus() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusDto> statusList = monitoringService.getAllCurrentStatus();
            result.put("success", true);
            result.put("data", statusList);
            result.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 상태 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 특정 모듈 현재 상태 조회
     */
    @GetMapping("/status/{moduleId}")
    public ResponseEntity<Map<String, Object>> getModuleStatus(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            ModuleStatusDto status = monitoringService.getCurrentStatus(moduleId);
            result.put("success", true);
            result.put("data", status);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 상태 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 전체 모듈 상태 체크 (즉시 실행)
     */
    @PostMapping("/status/check")
    public ResponseEntity<Map<String, Object>> checkAllModulesStatus() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusDto> statusList = monitoringService.checkAllModulesStatus();
            result.put("success", true);
            result.put("data", statusList);
            result.put("message", "상태 체크 완료");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 상태 체크 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 특정 모듈 상태 체크 (즉시 실행)
     */
    @PostMapping("/status/check/{moduleId}")
    public ResponseEntity<Map<String, Object>> checkModuleStatus(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            ModuleStatusDto status = monitoringService.checkModuleStatus(moduleId);
            result.put("success", true);
            result.put("data", status);
            result.put("message", "상태 체크 완료");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 상태 체크 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 상태 로그 목록 조회 (페이징)
     */
    @GetMapping("/logs")
    public ResponseEntity<Map<String, Object>> getStatusLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Map<String, Object> result = new HashMap<>();
        try {
            Page<ModuleStatusLogDto> logs = monitoringService.getStatusLogs(page, size);
            result.put("success", true);
            result.put("data", logs.getContent());
            result.put("totalElements", logs.getTotalElements());
            result.put("totalPages", logs.getTotalPages());
            result.put("currentPage", page);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("상태 로그 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈별 상태 로그 조회 (페이징)
     */
    @GetMapping("/logs/{moduleId}")
    public ResponseEntity<Map<String, Object>> getStatusLogsByModuleId(
            @PathVariable String moduleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Map<String, Object> result = new HashMap<>();
        try {
            Page<ModuleStatusLogDto> logs = monitoringService.getStatusLogsByModuleId(moduleId, page, size);
            result.put("success", true);
            result.put("data", logs.getContent());
            result.put("totalElements", logs.getTotalElements());
            result.put("totalPages", logs.getTotalPages());
            result.put("currentPage", page);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈별 상태 로그 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 장애 로그만 조회
     */
    @GetMapping("/logs/errors")
    public ResponseEntity<Map<String, Object>> getErrorLogs() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusLogDto> logs = monitoringService.getErrorLogs();
            result.put("success", true);
            result.put("data", logs);
            result.put("count", logs.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("장애 로그 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈별 장애 로그 조회
     */
    @GetMapping("/logs/errors/{moduleId}")
    public ResponseEntity<Map<String, Object>> getErrorLogsByModuleId(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusLogDto> logs = monitoringService.getErrorLogsByModuleId(moduleId);
            result.put("success", true);
            result.put("data", logs);
            result.put("count", logs.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈별 장애 로그 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 기간별 로그 조회
     */
    @GetMapping("/logs/period")
    public ResponseEntity<Map<String, Object>> getStatusLogsByPeriod(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDt) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusLogDto> logs = monitoringService.getStatusLogsByPeriod(startDt, endDt);
            result.put("success", true);
            result.put("data", logs);
            result.put("count", logs.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("기간별 로그 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}
