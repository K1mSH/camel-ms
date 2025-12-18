package com.gims.camel.service;

import com.gims.camel.dto.DashboardStatsDto;
import com.gims.camel.dto.ModuleStatusDto;
import com.gims.camel.dto.ModuleStatusLogDto;
import com.gims.camel.entity.ModuleStatusLogEntity;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.ModuleStatusLogRepository;
import com.gims.camel.repository.SyncModuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 모듈 모니터링 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModuleMonitoringService {

    private final SyncModuleRepository syncModuleRepository;
    private final ModuleStatusLogRepository statusLogRepository;
    private final RestTemplate restTemplate;

    // 현재 모듈 상태 캐시 (메모리)
    private final Map<String, ModuleStatusDto> currentStatusCache = new ConcurrentHashMap<>();

    /**
     * 모든 모듈 상태 체크
     */
    @Transactional
    public List<ModuleStatusDto> checkAllModulesStatus() {
        List<SyncModuleEntity> modules = syncModuleRepository.findByUseYn("Y");
        List<ModuleStatusDto> statusList = new ArrayList<>();

        for (SyncModuleEntity module : modules) {
            ModuleStatusDto status = checkModuleStatus(module);
            statusList.add(status);
        }

        return statusList;
    }

    /**
     * 단일 모듈 상태 체크
     */
    @Transactional
    public ModuleStatusDto checkModuleStatus(String moduleId) {
        return syncModuleRepository.findById(moduleId)
                .map(this::checkModuleStatus)
                .orElse(ModuleStatusDto.builder()
                        .moduleId(moduleId)
                        .status("UNKNOWN")
                        .errorMessage("모듈을 찾을 수 없습니다")
                        .lastCheckDt(LocalDateTime.now())
                        .build());
    }

    /**
     * 모듈 상태 체크 (내부 메서드)
     */
    private ModuleStatusDto checkModuleStatus(SyncModuleEntity module) {
        String moduleId = module.getModuleId();
        String statusUrl = module.getModuleUrl() + "/api/module/status";

        // 이전 상태 조회
        String prevStatus = currentStatusCache.containsKey(moduleId)
                ? currentStatusCache.get(moduleId).getStatus()
                : "UNKNOWN";

        ModuleStatusDto status;
        long startTime = System.currentTimeMillis();
        String errorStackTrace = null;

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    statusUrl,
                    HttpMethod.GET,
                    null,
                    Map.class
            );

            long responseTime = System.currentTimeMillis() - startTime;

            status = ModuleStatusDto.builder()
                    .moduleId(moduleId)
                    .moduleName(module.getModuleName())
                    .moduleUrl(module.getModuleUrl())
                    .status("CONNECTED")
                    .prevStatus(prevStatus)
                    .responseTimeMs(responseTime)
                    .httpStatusCode(response.getStatusCodeValue())
                    .lastCheckDt(LocalDateTime.now())
                    .build();

            log.debug("모듈 상태 체크 성공: moduleId={}, responseTime={}ms", moduleId, responseTime);

        } catch (RestClientException e) {
            long responseTime = System.currentTimeMillis() - startTime;
            errorStackTrace = getStackTrace(e);

            status = ModuleStatusDto.builder()
                    .moduleId(moduleId)
                    .moduleName(module.getModuleName())
                    .moduleUrl(module.getModuleUrl())
                    .status("DISCONNECTED")
                    .prevStatus(prevStatus)
                    .responseTimeMs(responseTime)
                    .errorMessage(e.getMessage())
                    .lastCheckDt(LocalDateTime.now())
                    .build();

            log.warn("모듈 연결 실패: moduleId={}, error={}", moduleId, e.getMessage());

        } catch (Exception e) {
            long responseTime = System.currentTimeMillis() - startTime;
            errorStackTrace = getStackTrace(e);

            status = ModuleStatusDto.builder()
                    .moduleId(moduleId)
                    .moduleName(module.getModuleName())
                    .moduleUrl(module.getModuleUrl())
                    .status("ERROR")
                    .prevStatus(prevStatus)
                    .responseTimeMs(responseTime)
                    .errorMessage(e.getMessage())
                    .lastCheckDt(LocalDateTime.now())
                    .build();

            log.error("모듈 상태 체크 오류: moduleId={}", moduleId, e);
        }

        // 캐시 업데이트
        currentStatusCache.put(moduleId, status);

        // 상태 변경 시 로그 저장
        boolean statusChanged = !status.getStatus().equals(prevStatus);
        boolean isFirstCheck = "UNKNOWN".equals(prevStatus);
        boolean isErrorStatus = "DISCONNECTED".equals(status.getStatus()) || "ERROR".equals(status.getStatus());

        // 조건: 상태가 변경되었거나, 첫 체크이면서 에러 상태인 경우
        if (statusChanged || (isFirstCheck && isErrorStatus)) {
            saveStatusLog(status, errorStackTrace);
        }

        return status;
    }

    /**
     * 상태 로그 저장
     */
    private void saveStatusLog(ModuleStatusDto status, String errorDetail) {
        ModuleStatusLogEntity logEntity = ModuleStatusLogEntity.builder()
                .moduleId(status.getModuleId())
                .moduleName(status.getModuleName())
                .moduleUrl(status.getModuleUrl())
                .status(status.getStatus())
                .prevStatus(status.getPrevStatus())
                .responseTimeMs(status.getResponseTimeMs())
                .httpStatusCode(status.getHttpStatusCode())
                .errorMessage(status.getErrorMessage())
                .errorDetail(errorDetail)
                .build();

        statusLogRepository.save(logEntity);
        log.info("모듈 상태 변경 로그 저장: moduleId={}, {} -> {}",
                status.getModuleId(), status.getPrevStatus(), status.getStatus());
    }

    /**
     * 현재 모든 모듈 상태 조회 (캐시) - 활성 모듈만
     */
    public List<ModuleStatusDto> getAllCurrentStatus() {
        // 캐시가 비어있으면 체크 수행
        if (currentStatusCache.isEmpty()) {
            return checkAllModulesStatus();
        }
        return new ArrayList<>(currentStatusCache.values());
    }

    /**
     * 전체 모듈 상태 조회 (비활성화 모듈 포함)
     * 대시보드 필터링용
     */
    public List<ModuleStatusDto> getAllModulesStatusIncludeInactive() {
        List<ModuleStatusDto> result = new ArrayList<>();

        // 모든 모듈 조회
        List<SyncModuleEntity> allModules = syncModuleRepository.findAll();

        for (SyncModuleEntity module : allModules) {
            String moduleId = module.getModuleId();

            // 비활성화 모듈인 경우
            if ("N".equalsIgnoreCase(module.getUseYn())) {
                result.add(ModuleStatusDto.builder()
                        .moduleId(moduleId)
                        .moduleName(module.getModuleName())
                        .moduleUrl(module.getModuleUrl())
                        .status("INACTIVE")
                        .useYn("N")
                        .lastCheckDt(LocalDateTime.now())
                        .build());
            } else {
                // 활성 모듈은 캐시에서 조회
                ModuleStatusDto cached = currentStatusCache.get(moduleId);
                if (cached != null) {
                    // useYn 정보 추가
                    cached.setUseYn("Y");
                    result.add(cached);
                } else {
                    // 캐시에 없으면 UNKNOWN 상태로
                    result.add(ModuleStatusDto.builder()
                            .moduleId(moduleId)
                            .moduleName(module.getModuleName())
                            .moduleUrl(module.getModuleUrl())
                            .status("UNKNOWN")
                            .useYn("Y")
                            .lastCheckDt(null)
                            .build());
                }
            }
        }

        return result;
    }

    /**
     * 현재 모듈 상태 조회 (캐시)
     */
    public ModuleStatusDto getCurrentStatus(String moduleId) {
        return currentStatusCache.getOrDefault(moduleId,
                ModuleStatusDto.builder()
                        .moduleId(moduleId)
                        .status("UNKNOWN")
                        .build());
    }

    /**
     * 상태 로그 목록 조회 (페이징)
     */
    @Transactional(readOnly = true)
    public Page<ModuleStatusLogDto> getStatusLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return statusLogRepository.findAllByOrderByCheckDtDesc(pageable)
                .map(ModuleStatusLogDto::fromEntity);
    }

    /**
     * 모듈별 상태 로그 조회 (페이징)
     */
    @Transactional(readOnly = true)
    public Page<ModuleStatusLogDto> getStatusLogsByModuleId(String moduleId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return statusLogRepository.findByModuleIdOrderByCheckDtDesc(moduleId, pageable)
                .map(ModuleStatusLogDto::fromEntity);
    }

    /**
     * 장애 로그만 조회
     */
    @Transactional(readOnly = true)
    public List<ModuleStatusLogDto> getErrorLogs() {
        return statusLogRepository.findAllErrorLogs().stream()
                .map(ModuleStatusLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 모듈별 장애 로그 조회
     */
    @Transactional(readOnly = true)
    public List<ModuleStatusLogDto> getErrorLogsByModuleId(String moduleId) {
        return statusLogRepository.findErrorLogsByModuleId(moduleId).stream()
                .map(ModuleStatusLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 기간별 로그 조회
     */
    @Transactional(readOnly = true)
    public List<ModuleStatusLogDto> getStatusLogsByPeriod(LocalDateTime startDt, LocalDateTime endDt) {
        return statusLogRepository.findByCheckDtBetweenOrderByCheckDtDesc(startDt, endDt).stream()
                .map(ModuleStatusLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 오래된 로그 삭제 (30일 이전)
     */
    @Transactional
    public void cleanupOldLogs(int retentionDays) {
        LocalDateTime beforeDt = LocalDateTime.now().minusDays(retentionDays);
        statusLogRepository.deleteByCheckDtBefore(beforeDt);
        log.info("오래된 상태 로그 삭제 완료: {} 일 이전 데이터", retentionDays);
    }

    /**
     * 주기적 상태 체크 (30초마다)
     */
    @Scheduled(fixedRate = 30000)
    public void scheduledStatusCheck() {
        log.debug("주기적 모듈 상태 체크 시작");
        checkAllModulesStatus();
    }

    /**
     * 오래된 로그 정리 (매일 새벽 2시)
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void scheduledLogCleanup() {
        log.info("오래된 로그 정리 스케줄 시작");
        cleanupOldLogs(30);
    }

    /**
     * 모듈 등록
     */
    @Transactional
    public SyncModuleEntity createModule(String moduleId, String moduleName, String moduleDesc,
                                          String moduleUrl, String scheduleCron, String useYn,
                                          String managerName, String managerEmail, Integer timeoutMinutes,
                                          String syncPeriodMode, Integer syncHoursBefore,
                                          LocalDateTime syncStartDt, LocalDateTime syncEndDt) {
        return createModule(moduleId, moduleName, moduleDesc, moduleUrl, scheduleCron, useYn,
                managerName, managerEmail, timeoutMinutes, syncPeriodMode, syncHoursBefore,
                syncStartDt, syncEndDt, null, null);
    }

    /**
     * 모듈 등록 (DB 연결 정보 포함)
     */
    @Transactional
    public SyncModuleEntity createModule(String moduleId, String moduleName, String moduleDesc,
                                          String moduleUrl, String scheduleCron, String useYn,
                                          String managerName, String managerEmail, Integer timeoutMinutes,
                                          String syncPeriodMode, Integer syncHoursBefore,
                                          LocalDateTime syncStartDt, LocalDateTime syncEndDt,
                                          String sourceConnectionId, String targetConnectionId) {
        // 중복 체크
        if (syncModuleRepository.existsById(moduleId)) {
            throw new RuntimeException("이미 존재하는 모듈 ID입니다: " + moduleId);
        }

        SyncModuleEntity module = SyncModuleEntity.builder()
                .moduleId(moduleId)
                .moduleName(moduleName)
                .moduleDesc(moduleDesc)
                .moduleUrl(moduleUrl)
                .scheduleCron(scheduleCron)
                .useYn(useYn != null ? useYn : "Y")
                .managerName(managerName)
                .managerEmail(managerEmail)
                .timeoutMinutes(timeoutMinutes != null ? timeoutMinutes : 60)
                .syncPeriodMode(syncPeriodMode != null ? syncPeriodMode : "RELATIVE")
                .syncHoursBefore(syncHoursBefore != null ? syncHoursBefore : 24)
                .syncStartDt(syncStartDt)
                .syncEndDt(syncEndDt)
                .sourceConnectionId(sourceConnectionId)
                .targetConnectionId(targetConnectionId)
                .build();

        SyncModuleEntity saved = syncModuleRepository.save(module);
        log.info("모듈 등록 완료: moduleId={}, moduleName={}", moduleId, moduleName);
        return saved;
    }

    /**
     * 모듈 정보 수정
     */
    @Transactional
    public SyncModuleEntity updateModule(String moduleId, String moduleName, String moduleDesc,
                                          String moduleUrl, String scheduleCron, String useYn,
                                          String managerName, String managerEmail, Integer timeoutMinutes,
                                          String syncPeriodMode, Integer syncHoursBefore,
                                          LocalDateTime syncStartDt, LocalDateTime syncEndDt) {
        return updateModule(moduleId, moduleName, moduleDesc, moduleUrl, scheduleCron, useYn,
                managerName, managerEmail, timeoutMinutes, syncPeriodMode, syncHoursBefore,
                syncStartDt, syncEndDt, null, null);
    }

    /**
     * 모듈 정보 수정 (DB 연결 정보 포함)
     */
    @Transactional
    public SyncModuleEntity updateModule(String moduleId, String moduleName, String moduleDesc,
                                          String moduleUrl, String scheduleCron, String useYn,
                                          String managerName, String managerEmail, Integer timeoutMinutes,
                                          String syncPeriodMode, Integer syncHoursBefore,
                                          LocalDateTime syncStartDt, LocalDateTime syncEndDt,
                                          String sourceConnectionId, String targetConnectionId) {
        SyncModuleEntity module = syncModuleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("모듈을 찾을 수 없습니다: " + moduleId));

        if (moduleName != null) module.setModuleName(moduleName);
        if (moduleDesc != null) module.setModuleDesc(moduleDesc);
        if (moduleUrl != null) module.setModuleUrl(moduleUrl);
        if (scheduleCron != null) module.setScheduleCron(scheduleCron);
        if (useYn != null) module.setUseYn(useYn);
        if (managerName != null) module.setManagerName(managerName);
        if (managerEmail != null) module.setManagerEmail(managerEmail);
        if (timeoutMinutes != null) module.setTimeoutMinutes(timeoutMinutes);

        // 기간 정보 필드
        if (syncPeriodMode != null) module.setSyncPeriodMode(syncPeriodMode);
        if (syncHoursBefore != null) module.setSyncHoursBefore(syncHoursBefore);
        module.setSyncStartDt(syncStartDt);
        module.setSyncEndDt(syncEndDt);

        // DB 연결 정보
        if (sourceConnectionId != null) module.setSourceConnectionId(sourceConnectionId);
        if (targetConnectionId != null) module.setTargetConnectionId(targetConnectionId);

        SyncModuleEntity saved = syncModuleRepository.save(module);
        log.info("모듈 정보 수정 완료: moduleId={}", moduleId);

        // useYn이 N으로 변경되면 캐시에서 제거
        if ("N".equalsIgnoreCase(useYn)) {
            currentStatusCache.remove(moduleId);
        }

        return saved;
    }

    /**
     * 모듈 삭제
     */
    @Transactional
    public void deleteModule(String moduleId) {
        if (!syncModuleRepository.existsById(moduleId)) {
            throw new RuntimeException("모듈을 찾을 수 없습니다: " + moduleId);
        }

        // 캐시에서 제거
        currentStatusCache.remove(moduleId);

        // 모듈 삭제
        syncModuleRepository.deleteById(moduleId);
        log.info("모듈 삭제 완료: moduleId={}", moduleId);
    }

    /**
     * 모듈 활성화/비활성화
     */
    @Transactional
    public SyncModuleEntity toggleModuleStatus(String moduleId, boolean activate) {
        SyncModuleEntity module = syncModuleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("모듈을 찾을 수 없습니다: " + moduleId));

        module.setUseYn(activate ? "Y" : "N");
        SyncModuleEntity saved = syncModuleRepository.save(module);

        if (!activate) {
            currentStatusCache.remove(moduleId);
        }

        log.info("모듈 {} 완료: moduleId={}", activate ? "활성화" : "비활성화", moduleId);
        return saved;
    }

    /**
     * 모듈 정보 조회
     */
    @Transactional(readOnly = true)
    public SyncModuleEntity getModule(String moduleId) {
        return syncModuleRepository.findById(moduleId).orElse(null);
    }

    /**
     * 전체 모듈 목록 조회
     */
    @Transactional(readOnly = true)
    public List<SyncModuleEntity> getAllModules() {
        return syncModuleRepository.findAll();
    }

    /**
     * 대시보드 통계 조회
     * - 전체: 모든 모듈 (useYn 무관)
     * - 활성: useYn='Y' AND status='CONNECTED'
     * - 비활성화: useYn='N'
     * - 오류: useYn='Y' AND status IN ('DISCONNECTED', 'ERROR')
     */
    @Transactional(readOnly = true)
    public DashboardStatsDto getDashboardStats() {
        // 전체 모듈 수 (ID 기준)
        long totalCount = syncModuleRepository.count();

        // 비활성화 모듈 수 (useYn='N')
        long inactiveCount = syncModuleRepository.countByUseYn("N");

        // 활성 모듈 목록 조회하여 상태별 분류
        List<SyncModuleEntity> activeModules = syncModuleRepository.findByUseYn("Y");
        long activeConnected = 0;
        long errorModules = 0;

        for (SyncModuleEntity module : activeModules) {
            ModuleStatusDto status = currentStatusCache.get(module.getModuleId());
            if (status != null) {
                if ("CONNECTED".equals(status.getStatus())) {
                    activeConnected++;
                } else if ("DISCONNECTED".equals(status.getStatus()) || "ERROR".equals(status.getStatus())) {
                    errorModules++;
                }
            } else {
                // 캐시에 없으면 아직 체크 안된 상태 - 오류로 분류하지 않음
                // 또는 UNKNOWN 상태로 별도 처리 가능
            }
        }

        return DashboardStatsDto.builder()
                .totalCount(totalCount)
                .activeCount(activeConnected)
                .inactiveCount(inactiveCount)
                .errorCount(errorModules)
                .build();
    }

    /**
     * 스택트레이스 문자열로 변환
     */
    private String getStackTrace(Exception e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String stackTrace = sw.toString();
        // 너무 길면 자르기
        return stackTrace.length() > 4000 ? stackTrace.substring(0, 4000) : stackTrace;
    }
}
