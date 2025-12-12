package com.gims.camel.controller;

import com.gims.camel.dto.DbProcedureDto;
import com.gims.camel.dto.ProcedureExecutionLogDto;
import com.gims.camel.dto.ProcedureStatsDto;
import com.gims.camel.entity.TestCounterEntity;
import com.gims.camel.repository.TestCounterRepository;
import com.gims.camel.route.ProcedureSchedulerRoute;
import com.gims.camel.service.DbProcedureService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DB 프로시저 관리 API Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/procedure")
@RequiredArgsConstructor
public class ProcedureApiController {

    private final DbProcedureService procedureService;
    private final ProcedureSchedulerRoute procedureSchedulerRoute;
    private final TestCounterRepository testCounterRepository;

    // ==================== 프로시저 CRUD ====================

    /**
     * 모든 프로시저 목록 조회
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllProcedures() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<DbProcedureDto> procedures = procedureService.getAllProcedures();
            result.put("success", true);
            result.put("data", procedures);
            result.put("count", procedures.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저 목록 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 활성화된 프로시저 목록 조회
     */
    @GetMapping("/list/active")
    public ResponseEntity<Map<String, Object>> getActiveProcedures() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<DbProcedureDto> procedures = procedureService.getActiveProcedures();
            result.put("success", true);
            result.put("data", procedures);
            result.put("count", procedures.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("활성 프로시저 목록 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저 단건 조회
     */
    @GetMapping("/{procedureId}")
    public ResponseEntity<Map<String, Object>> getProcedure(@PathVariable String procedureId) {
        Map<String, Object> result = new HashMap<>();
        try {
            return procedureService.getProcedure(procedureId)
                    .map(procedure -> {
                        result.put("success", true);
                        result.put("data", procedure);
                        return ResponseEntity.ok(result);
                    })
                    .orElseGet(() -> {
                        result.put("success", false);
                        result.put("message", "프로시저를 찾을 수 없습니다: " + procedureId);
                        return ResponseEntity.status(404).body(result);
                    });
        } catch (Exception e) {
            log.error("프로시저 조회 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저 저장 (생성/수정)
     */
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> saveProcedure(@RequestBody DbProcedureDto dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            DbProcedureDto saved = procedureService.saveProcedure(dto);
            // 스케줄 갱신
            procedureSchedulerRoute.refreshProcedureSchedule(saved.getProcedureId());

            result.put("success", true);
            result.put("data", saved);
            result.put("message", "프로시저가 저장되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저 저장 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저 삭제
     */
    @DeleteMapping("/{procedureId}")
    public ResponseEntity<Map<String, Object>> deleteProcedure(@PathVariable String procedureId) {
        Map<String, Object> result = new HashMap<>();
        try {
            procedureService.deleteProcedure(procedureId);
            // 스케줄 갱신
            procedureSchedulerRoute.refreshProcedureSchedule(procedureId);

            result.put("success", true);
            result.put("message", "프로시저가 삭제되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저 삭제 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저 활성화/비활성화
     */
    @PostMapping("/{procedureId}/toggle")
    public ResponseEntity<Map<String, Object>> toggleProcedure(
            @PathVariable String procedureId,
            @RequestParam boolean activate) {
        Map<String, Object> result = new HashMap<>();
        try {
            procedureService.toggleProcedure(procedureId, activate);
            // 스케줄 갱신
            procedureSchedulerRoute.refreshProcedureSchedule(procedureId);

            result.put("success", true);
            result.put("message", activate ? "프로시저가 활성화되었습니다." : "프로시저가 비활성화되었습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저 토글 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 프로시저 실행 ====================

    /**
     * 프로시저 수동 실행
     */
    @PostMapping("/{procedureId}/execute")
    public ResponseEntity<Map<String, Object>> executeProcedure(
            @PathVariable String procedureId,
            @RequestParam(defaultValue = "MANUAL") String executedBy) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 이미 실행 중인지 확인
            if (procedureService.isRunning(procedureId)) {
                result.put("success", false);
                result.put("message", "이미 실행 중인 프로시저입니다.");
                return ResponseEntity.status(409).body(result);
            }

            ProcedureExecutionLogDto logDto = procedureService.executeManually(procedureId, executedBy);
            result.put("success", true);
            result.put("data", logDto);
            result.put("message", logDto.isSuccess() ? "프로시저가 성공적으로 실행되었습니다." : "프로시저 실행이 실패했습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저 수동 실행 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 현재 실행 중인 프로시저 목록
     */
    @GetMapping("/running")
    public ResponseEntity<Map<String, Object>> getRunningProcedures() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> running = procedureService.getRunningProcedures();
            result.put("success", true);
            result.put("data", running);
            result.put("count", running.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("실행 중인 프로시저 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 실행 로그 ====================

    /**
     * 실행 로그 목록 조회 (페이징)
     */
    @GetMapping("/logs")
    public ResponseEntity<Map<String, Object>> getExecutionLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Map<String, Object> result = new HashMap<>();
        try {
            Page<ProcedureExecutionLogDto> logs = procedureService.getExecutionLogs(page, size);
            result.put("success", true);
            result.put("data", logs.getContent());
            result.put("totalElements", logs.getTotalElements());
            result.put("totalPages", logs.getTotalPages());
            result.put("currentPage", page);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("실행 로그 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저별 실행 로그 조회
     */
    @GetMapping("/logs/{procedureId}")
    public ResponseEntity<Map<String, Object>> getExecutionLogsByProcedure(
            @PathVariable String procedureId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Map<String, Object> result = new HashMap<>();
        try {
            Page<ProcedureExecutionLogDto> logs = procedureService.getExecutionLogsByProcedure(procedureId, page, size);
            result.put("success", true);
            result.put("data", logs.getContent());
            result.put("totalElements", logs.getTotalElements());
            result.put("totalPages", logs.getTotalPages());
            result.put("currentPage", page);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("프로시저별 실행 로그 조회 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 프로시저별 최근 실행 로그 조회
     */
    @GetMapping("/logs/{procedureId}/recent")
    public ResponseEntity<Map<String, Object>> getRecentLogs(@PathVariable String procedureId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ProcedureExecutionLogDto> logs = procedureService.getRecentLogs(procedureId);
            result.put("success", true);
            result.put("data", logs);
            result.put("count", logs.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("최근 실행 로그 조회 실패: {}", procedureId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 실패 로그만 조회
     */
    @GetMapping("/logs/failed")
    public ResponseEntity<Map<String, Object>> getFailedLogs() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ProcedureExecutionLogDto> logs = procedureService.getFailedLogs();
            result.put("success", true);
            result.put("data", logs);
            result.put("count", logs.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("실패 로그 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 통계 및 모니터링 ====================

    /**
     * 실행 통계 조회
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getExecutionStats(
            @RequestParam(defaultValue = "7") int days) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ProcedureStatsDto> stats = procedureService.getExecutionStats(days);
            result.put("success", true);
            result.put("data", stats);
            result.put("period", days + " days");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("실행 통계 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 활성화된 스케줄 목록 조회
     */
    @GetMapping("/schedules")
    public ResponseEntity<Map<String, Object>> getActiveSchedules() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, String> schedules = procedureSchedulerRoute.getActiveRoutes();
            result.put("success", true);
            result.put("data", schedules);
            result.put("count", schedules.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("활성 스케줄 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 스케줄 수동 갱신
     */
    @PostMapping("/schedules/refresh")
    public ResponseEntity<Map<String, Object>> refreshSchedules() {
        Map<String, Object> result = new HashMap<>();
        try {
            procedureSchedulerRoute.loadProcedureSchedules();
            result.put("success", true);
            result.put("message", "스케줄이 갱신되었습니다.");
            result.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("스케줄 갱신 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 테스트용 카운터 조회 ====================

    /**
     * 테스트 카운터 현재 값 조회
     */
    @GetMapping("/test/counter")
    public ResponseEntity<Map<String, Object>> getTestCounter() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<TestCounterEntity> counters = testCounterRepository.findAll();
            result.put("success", true);
            result.put("data", counters);
            result.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("테스트 카운터 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}
