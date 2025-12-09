package com.gims.camel.service;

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
     * 현재 모든 모듈 상태 조회 (캐시)
     */
    public List<ModuleStatusDto> getAllCurrentStatus() {
        // 캐시가 비어있으면 체크 수행
        if (currentStatusCache.isEmpty()) {
            return checkAllModulesStatus();
        }
        return new ArrayList<>(currentStatusCache.values());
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
