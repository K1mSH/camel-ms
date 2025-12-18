package com.gims.camel.controller;

import com.gims.camel.dto.DashboardStatsDto;
import com.gims.camel.dto.ModuleStatusDto;
import com.gims.camel.dto.ModuleStatusLogDto;
import com.gims.camel.dto.SyncValidationDto;
import com.gims.camel.entity.SyncExecutionLogEntity;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.SyncExecutionLogRepository;
import com.gims.camel.service.ExternalModuleService;
import com.gims.camel.service.ModuleMonitoringService;
import com.gims.camel.service.SyncValidationService;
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
    private final SyncValidationService validationService;
    private final ExternalModuleService externalModuleService;
    private final SyncExecutionLogRepository executionLogRepository;

    /**
     * 전체 모듈 현재 상태 조회 (활성 모듈만)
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
     * 전체 모듈 상태 조회 (비활성화 모듈 포함)
     * 대시보드 필터링용
     */
    @GetMapping("/status/all")
    public ResponseEntity<Map<String, Object>> getAllModuleStatusIncludeInactive() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<ModuleStatusDto> statusList = monitoringService.getAllModulesStatusIncludeInactive();
            result.put("success", true);
            result.put("data", statusList);
            result.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("전체 모듈 상태 조회 실패", e);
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

    /**
     * 모듈 등록
     */
    @PostMapping("/module")
    public ResponseEntity<Map<String, Object>> createModule(@RequestBody Map<String, Object> requestBody) {
        Map<String, Object> result = new HashMap<>();
        try {
            String moduleId = (String) requestBody.get("moduleId");
            String moduleName = (String) requestBody.get("moduleName");
            String moduleDesc = (String) requestBody.get("moduleDesc");
            String moduleUrl = (String) requestBody.get("moduleUrl");
            String scheduleCron = (String) requestBody.get("scheduleCron");
            String useYn = (String) requestBody.get("useYn");
            String managerName = (String) requestBody.get("managerName");
            String managerEmail = (String) requestBody.get("managerEmail");
            Integer timeoutMinutes = requestBody.get("timeoutMinutes") != null
                    ? Integer.parseInt(requestBody.get("timeoutMinutes").toString())
                    : null;

            // 기간 정보 필드
            String syncPeriodMode = (String) requestBody.get("syncPeriodMode");
            Integer syncHoursBefore = requestBody.get("syncHoursBefore") != null
                    ? Integer.parseInt(requestBody.get("syncHoursBefore").toString())
                    : null;
            LocalDateTime syncStartDt = null;
            LocalDateTime syncEndDt = null;
            if (requestBody.get("syncStartDt") != null && !requestBody.get("syncStartDt").toString().isEmpty()) {
                syncStartDt = LocalDateTime.parse(requestBody.get("syncStartDt").toString());
            }
            if (requestBody.get("syncEndDt") != null && !requestBody.get("syncEndDt").toString().isEmpty()) {
                syncEndDt = LocalDateTime.parse(requestBody.get("syncEndDt").toString());
            }

            // DB 연결 정보
            String sourceConnectionId = (String) requestBody.get("sourceConnectionId");
            String targetConnectionId = (String) requestBody.get("targetConnectionId");

            SyncModuleEntity created = monitoringService.createModule(
                    moduleId, moduleName, moduleDesc, moduleUrl,
                    scheduleCron, useYn, managerName, managerEmail, timeoutMinutes,
                    syncPeriodMode, syncHoursBefore, syncStartDt, syncEndDt,
                    sourceConnectionId, targetConnectionId);

            result.put("success", true);
            result.put("data", created);
            result.put("message", "모듈이 등록되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 등록 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈 정보 조회
     */
    @GetMapping("/module/{moduleId}")
    public ResponseEntity<Map<String, Object>> getModule(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            SyncModuleEntity module = monitoringService.getModule(moduleId);
            if (module == null) {
                result.put("success", false);
                result.put("message", "모듈을 찾을 수 없습니다");
                return ResponseEntity.status(404).body(result);
            }
            result.put("success", true);
            result.put("data", module);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 정보 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈 정보 수정
     */
    @PutMapping("/module/{moduleId}")
    public ResponseEntity<Map<String, Object>> updateModule(
            @PathVariable String moduleId,
            @RequestBody Map<String, Object> requestBody) {
        Map<String, Object> result = new HashMap<>();
        try {
            String moduleName = (String) requestBody.get("moduleName");
            String moduleDesc = (String) requestBody.get("moduleDesc");
            String moduleUrl = (String) requestBody.get("moduleUrl");
            String scheduleCron = (String) requestBody.get("scheduleCron");
            String useYn = (String) requestBody.get("useYn");
            String managerName = (String) requestBody.get("managerName");
            String managerEmail = (String) requestBody.get("managerEmail");
            Integer timeoutMinutes = requestBody.get("timeoutMinutes") != null
                    ? Integer.parseInt(requestBody.get("timeoutMinutes").toString())
                    : null;

            // 기간 정보 필드
            String syncPeriodMode = (String) requestBody.get("syncPeriodMode");
            Integer syncHoursBefore = requestBody.get("syncHoursBefore") != null
                    ? Integer.parseInt(requestBody.get("syncHoursBefore").toString())
                    : null;
            LocalDateTime syncStartDt = null;
            LocalDateTime syncEndDt = null;
            if (requestBody.get("syncStartDt") != null && !requestBody.get("syncStartDt").toString().isEmpty()) {
                syncStartDt = LocalDateTime.parse(requestBody.get("syncStartDt").toString());
            }
            if (requestBody.get("syncEndDt") != null && !requestBody.get("syncEndDt").toString().isEmpty()) {
                syncEndDt = LocalDateTime.parse(requestBody.get("syncEndDt").toString());
            }

            // DB 연결 정보
            String sourceConnectionId = (String) requestBody.get("sourceConnectionId");
            String targetConnectionId = (String) requestBody.get("targetConnectionId");

            SyncModuleEntity updated = monitoringService.updateModule(
                    moduleId, moduleName, moduleDesc, moduleUrl,
                    scheduleCron, useYn, managerName, managerEmail, timeoutMinutes,
                    syncPeriodMode, syncHoursBefore, syncStartDt, syncEndDt,
                    sourceConnectionId, targetConnectionId);

            result.put("success", true);
            result.put("data", updated);
            result.put("message", "모듈 정보가 수정되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 정보 수정 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈 삭제
     */
    @DeleteMapping("/module/{moduleId}")
    public ResponseEntity<Map<String, Object>> deleteModule(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            monitoringService.deleteModule(moduleId);
            result.put("success", true);
            result.put("message", "모듈이 삭제되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 삭제 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈 활성화/비활성화
     */
    @PutMapping("/module/{moduleId}/toggle")
    public ResponseEntity<Map<String, Object>> toggleModuleStatus(
            @PathVariable String moduleId,
            @RequestParam boolean activate) {
        Map<String, Object> result = new HashMap<>();
        try {
            SyncModuleEntity updated = monitoringService.toggleModuleStatus(moduleId, activate);
            result.put("success", true);
            result.put("data", updated);
            result.put("message", activate ? "모듈이 활성화되었습니다" : "모듈이 비활성화되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 상태 변경 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 전체 모듈 목록 조회
     */
    @GetMapping("/modules")
    public ResponseEntity<Map<String, Object>> getAllModules() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<SyncModuleEntity> modules = monitoringService.getAllModules();
            result.put("success", true);
            result.put("data", modules);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 목록 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 대시보드 통계 조회
     * - 전체: 모든 모듈 (useYn 무관)
     * - 활성: useYn='Y' AND status='CONNECTED'
     * - 비활성화: useYn='N'
     * - 오류: useYn='Y' AND status IN ('DISCONNECTED', 'ERROR')
     */
    @GetMapping("/dashboard/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        Map<String, Object> result = new HashMap<>();
        try {
            DashboardStatsDto stats = monitoringService.getDashboardStats();
            result.put("success", true);
            result.put("data", stats);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("대시보드 통계 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 검증 API ====================

    /**
     * 모듈 검증 실행 (모든 테이블 매핑에 대해 검증)
     */
    @PostMapping("/validation/{moduleId}/execute")
    public ResponseEntity<Map<String, Object>> executeValidation(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<SyncValidationDto> validations = validationService.validateModule(moduleId);
            result.put("success", true);
            result.put("data", validations);
            result.put("message", validations.size() + "개 테이블 검증 완료");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 검증 실행 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈별 최근 검증 결과 조회
     */
    @GetMapping("/validation/{moduleId}")
    public ResponseEntity<Map<String, Object>> getLatestValidation(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            SyncValidationDto validation = validationService.getLatestValidation(moduleId);
            result.put("success", true);
            result.put("data", validation);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("검증 결과 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈별 검증 이력 조회
     */
    @GetMapping("/validation/{moduleId}/history")
    public ResponseEntity<Map<String, Object>> getValidationHistory(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<SyncValidationDto> history = validationService.getValidationHistory(moduleId);
            result.put("success", true);
            result.put("data", history);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("검증 이력 조회 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 검증 결과 저장 (외부 모듈에서 호출)
     */
    @PostMapping("/validation")
    public ResponseEntity<Map<String, Object>> saveValidationResult(@RequestBody Map<String, Object> requestBody) {
        Map<String, Object> result = new HashMap<>();
        try {
            String moduleId = (String) requestBody.get("moduleId");
            Long execId = requestBody.get("execId") != null
                    ? Long.parseLong(requestBody.get("execId").toString()) : null;
            String sourceTable = (String) requestBody.get("sourceTable");
            String targetTable = (String) requestBody.get("targetTable");
            Long sourceCount = requestBody.get("sourceCount") != null
                    ? Long.parseLong(requestBody.get("sourceCount").toString()) : null;
            Long targetCount = requestBody.get("targetCount") != null
                    ? Long.parseLong(requestBody.get("targetCount").toString()) : null;

            @SuppressWarnings("unchecked")
            List<String> missingIds = (List<String>) requestBody.get("missingIds");

            LocalDateTime syncStartDt = null;
            LocalDateTime syncEndDt = null;
            if (requestBody.get("syncStartDt") != null) {
                syncStartDt = LocalDateTime.parse(requestBody.get("syncStartDt").toString());
            }
            if (requestBody.get("syncEndDt") != null) {
                syncEndDt = LocalDateTime.parse(requestBody.get("syncEndDt").toString());
            }

            SyncValidationDto validation = validationService.saveValidationResult(
                    moduleId, execId, sourceTable, targetTable,
                    sourceCount, targetCount, missingIds, syncStartDt, syncEndDt);

            result.put("success", true);
            result.put("data", validation);
            result.put("message", "검증 결과가 저장되었습니다");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("검증 결과 저장 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 실패한 검증 목록 조회
     */
    @GetMapping("/validation/failed")
    public ResponseEntity<Map<String, Object>> getFailedValidations() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<SyncValidationDto> validations = validationService.getFailedValidations();
            result.put("success", true);
            result.put("data", validations);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("실패 검증 목록 조회 실패", e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    // ==================== 모듈 실행 API ====================

    /**
     * 모듈 수동 실행 (모듈 설정의 기간 정보 사용)
     */
    @PostMapping("/module/{moduleId}/execute")
    public ResponseEntity<Map<String, Object>> executeModule(@PathVariable String moduleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            SyncModuleEntity module = monitoringService.getModule(moduleId);
            if (module == null) {
                result.put("success", false);
                result.put("message", "모듈을 찾을 수 없습니다");
                return ResponseEntity.status(404).body(result);
            }

            // 실행 로그 생성
            SyncExecutionLogEntity execLog = SyncExecutionLogEntity.builder()
                    .moduleId(moduleId)
                    .status("RUNNING")
                    .startDt(LocalDateTime.now())
                    .triggerType("MANUAL")
                    .build();
            SyncExecutionLogEntity savedLog = executionLogRepository.save(execLog);

            // 외부 모듈 실행 요청
            boolean success = externalModuleService.requestModuleExecution(
                    moduleId, module.getModuleUrl(), savedLog.getExecId());

            if (success) {
                result.put("success", true);
                result.put("execId", savedLog.getExecId());
                result.put("message", "모듈 실행이 요청되었습니다");
                log.info("모듈 수동 실행 요청 성공: moduleId={}, execId={}", moduleId, savedLog.getExecId());
            } else {
                savedLog.setStatus("FAILED");
                savedLog.setEndDt(LocalDateTime.now());
                savedLog.setErrorMessage("외부 모듈 실행 요청 실패");
                executionLogRepository.save(savedLog);

                result.put("success", false);
                result.put("message", "모듈 실행 요청에 실패했습니다");
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 실행 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }

    /**
     * 모듈 단발성 실행 (특정 기간 지정)
     */
    @PostMapping("/module/{moduleId}/execute/custom")
    public ResponseEntity<Map<String, Object>> executeModuleWithCustomPeriod(
            @PathVariable String moduleId,
            @RequestBody Map<String, Object> requestBody) {
        Map<String, Object> result = new HashMap<>();
        try {
            SyncModuleEntity module = monitoringService.getModule(moduleId);
            if (module == null) {
                result.put("success", false);
                result.put("message", "모듈을 찾을 수 없습니다");
                return ResponseEntity.status(404).body(result);
            }

            // 기간 파라미터 파싱
            LocalDateTime startDt = null;
            LocalDateTime endDt = null;

            if (requestBody.get("startDt") != null && !requestBody.get("startDt").toString().isEmpty()) {
                startDt = LocalDateTime.parse(requestBody.get("startDt").toString());
            }
            if (requestBody.get("endDt") != null && !requestBody.get("endDt").toString().isEmpty()) {
                endDt = LocalDateTime.parse(requestBody.get("endDt").toString());
            }

            if (startDt == null || endDt == null) {
                result.put("success", false);
                result.put("message", "시작일시와 종료일시를 모두 입력해주세요");
                return ResponseEntity.badRequest().body(result);
            }

            if (startDt.isAfter(endDt)) {
                result.put("success", false);
                result.put("message", "시작일시는 종료일시보다 이전이어야 합니다");
                return ResponseEntity.badRequest().body(result);
            }

            // 실행 로그 생성
            SyncExecutionLogEntity execLog = SyncExecutionLogEntity.builder()
                    .moduleId(moduleId)
                    .status("RUNNING")
                    .startDt(LocalDateTime.now())
                    .triggerType("MANUAL_CUSTOM")
                    .build();
            SyncExecutionLogEntity savedLog = executionLogRepository.save(execLog);

            // 외부 모듈 실행 요청 (단발성 기간)
            boolean success = externalModuleService.requestModuleExecution(
                    moduleId, module.getModuleUrl(), savedLog.getExecId(), startDt, endDt);

            if (success) {
                result.put("success", true);
                result.put("execId", savedLog.getExecId());
                result.put("startDt", startDt.toString());
                result.put("endDt", endDt.toString());
                result.put("message", String.format("모듈 실행이 요청되었습니다 (기간: %s ~ %s)",
                        startDt.toLocalDate(), endDt.toLocalDate()));
                log.info("모듈 단발성 실행 요청 성공: moduleId={}, execId={}, period={} ~ {}",
                        moduleId, savedLog.getExecId(), startDt, endDt);
            } else {
                savedLog.setStatus("FAILED");
                savedLog.setEndDt(LocalDateTime.now());
                savedLog.setErrorMessage("외부 모듈 실행 요청 실패");
                executionLogRepository.save(savedLog);

                result.put("success", false);
                result.put("message", "모듈 실행 요청에 실패했습니다");
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("모듈 단발성 실행 실패: moduleId={}", moduleId, e);
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.status(500).body(result);
        }
    }
}
