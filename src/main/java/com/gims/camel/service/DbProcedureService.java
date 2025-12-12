package com.gims.camel.service;

import com.gims.camel.dto.DbProcedureDto;
import com.gims.camel.dto.ProcedureExecutionLogDto;
import com.gims.camel.dto.ProcedureStatsDto;
import com.gims.camel.entity.DbProcedureEntity;
import com.gims.camel.entity.ProcedureExecutionLogEntity;
import com.gims.camel.repository.DbProcedureRepository;
import com.gims.camel.repository.ProcedureExecutionLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * DB 프로시저 관리 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DbProcedureService {

    private final DbProcedureRepository procedureRepository;
    private final ProcedureExecutionLogRepository executionLogRepository;
    private final JdbcTemplate jdbcTemplate;  // 기본 DataSource용
    private final DynamicDataSourceService dynamicDataSourceService;  // 동적 DB 연결용

    // 현재 실행 중인 프로시저 추적
    private final Map<String, Long> runningProcedures = new ConcurrentHashMap<>();

    // ==================== 프로시저 CRUD ====================

    /**
     * 모든 프로시저 조회
     */
    @Transactional(readOnly = true)
    public List<DbProcedureDto> getAllProcedures() {
        return procedureRepository.findAll().stream()
                .map(DbProcedureDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 활성화된 프로시저 조회
     */
    @Transactional(readOnly = true)
    public List<DbProcedureDto> getActiveProcedures() {
        return procedureRepository.findActiveProcedures().stream()
                .map(DbProcedureDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 스케줄이 설정된 활성 프로시저 조회
     */
    @Transactional(readOnly = true)
    public List<DbProcedureEntity> getScheduledProcedures() {
        return procedureRepository.findActiveProceduresWithSchedule();
    }

    /**
     * 프로시저 단건 조회
     */
    @Transactional(readOnly = true)
    public Optional<DbProcedureDto> getProcedure(String procedureId) {
        return procedureRepository.findById(procedureId)
                .map(DbProcedureDto::fromEntity);
    }

    /**
     * 프로시저 저장
     */
    @Transactional
    public DbProcedureDto saveProcedure(DbProcedureDto dto) {
        DbProcedureEntity entity = dto.toEntity();
        DbProcedureEntity saved = procedureRepository.save(entity);
        log.info("프로시저 저장: procedureId={}", saved.getProcedureId());
        return DbProcedureDto.fromEntity(saved);
    }

    /**
     * 프로시저 삭제
     */
    @Transactional
    public void deleteProcedure(String procedureId) {
        procedureRepository.deleteById(procedureId);
        log.info("프로시저 삭제: procedureId={}", procedureId);
    }

    /**
     * 프로시저 활성화/비활성화
     */
    @Transactional
    public void toggleProcedure(String procedureId, boolean activate) {
        if (activate) {
            procedureRepository.activateProcedure(procedureId);
            log.info("프로시저 활성화: procedureId={}", procedureId);
        } else {
            procedureRepository.deactivateProcedure(procedureId);
            log.info("프로시저 비활성화: procedureId={}", procedureId);
        }
    }

    // ==================== 프로시저 실행 ====================

    /**
     * 프로시저 실행 (수동)
     */
    @Transactional
    public ProcedureExecutionLogDto executeManually(String procedureId, String executedBy) {
        return execute(procedureId, "MANUAL", executedBy);
    }

    /**
     * 프로시저 실행 (스케줄)
     */
    @Transactional
    public ProcedureExecutionLogDto executeBySchedule(String procedureId) {
        return execute(procedureId, "SCHEDULED", "SYSTEM");
    }

    /**
     * 프로시저 실행 (공통)
     */
    private ProcedureExecutionLogDto execute(String procedureId, String execType, String executedBy) {
        // 프로시저 조회
        DbProcedureEntity procedure = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new RuntimeException("프로시저를 찾을 수 없습니다: " + procedureId));

        // 이미 실행 중인지 확인
        if (runningProcedures.containsKey(procedureId)) {
            throw new RuntimeException("이미 실행 중인 프로시저입니다: " + procedureId);
        }

        LocalDateTime startTime = LocalDateTime.now();
        Long logId = null;

        // 실행 로그 생성 (RUNNING 상태)
        ProcedureExecutionLogEntity logEntity = ProcedureExecutionLogEntity.builder()
                .procedureId(procedureId)
                .procedureName(procedure.getProcedureName())
                .execType(execType)
                .executedSql(procedure.getSqlQuery())
                .execStatus("RUNNING")
                .execStartDt(startTime)
                .executedBy(executedBy)
                .build();

        logEntity = executionLogRepository.save(logEntity);
        logId = logEntity.getLogId();
        runningProcedures.put(procedureId, logId);

        // 대상 DB 연결 결정 (connectionId가 있으면 동적 DataSource, 없으면 기본 DataSource)
        String connectionId = procedure.getConnectionId();
        JdbcTemplate targetJdbcTemplate = resolveJdbcTemplate(connectionId);

        log.info("프로시저 실행 시작: procedureId={}, execType={}, logId={}, connectionId={}",
                procedureId, execType, logId, connectionId != null ? connectionId : "DEFAULT");

        try {
            // SQL 실행
            String sql = procedure.getSqlQuery();
            String queryType = procedure.getQueryType().toUpperCase();

            int affectedRows = 0;
            int resultRows = 0;

            long execStart = System.currentTimeMillis();

            switch (queryType) {
                case "SELECT":
                    List<Map<String, Object>> results = targetJdbcTemplate.queryForList(sql);
                    resultRows = results.size();
                    log.info("SELECT 실행 완료: {} 건 조회", resultRows);
                    break;
                case "INSERT":
                case "UPDATE":
                case "DELETE":
                    affectedRows = targetJdbcTemplate.update(sql);
                    log.info("{} 실행 완료: {} 건 처리", queryType, affectedRows);
                    break;
                case "CALL":
                    // 저장 프로시저 호출
                    targetJdbcTemplate.execute(sql);
                    log.info("저장 프로시저 호출 완료");
                    break;
                case "BLOCK":
                case "PLSQL":
                case "PLPGSQL":
                    // PL/SQL 또는 PL/pgSQL 익명 블록 실행
                    // DO $$ ... $$ 형태 또는 DECLARE BEGIN END 블록 실행
                    executeAnonymousBlock(targetJdbcTemplate, sql);
                    log.info("익명 블록(PL/SQL, PL/pgSQL) 실행 완료");
                    break;
                case "SCRIPT":
                    // 여러 SQL 문을 순차적으로 실행 (세미콜론으로 구분)
                    affectedRows = executeScript(targetJdbcTemplate, sql);
                    log.info("스크립트 실행 완료: 총 {} 건 처리", affectedRows);
                    break;
                default:
                    // 기본: 단순 실행
                    targetJdbcTemplate.execute(sql);
                    log.info("SQL 실행 완료");
            }

            long execEnd = System.currentTimeMillis();
            long duration = execEnd - execStart;
            LocalDateTime endTime = LocalDateTime.now();

            // 성공 로그 업데이트
            logEntity.setExecStatus("SUCCESS");
            logEntity.setExecEndDt(endTime);
            logEntity.setExecDurationMs(duration);
            logEntity.setAffectedRows(affectedRows);
            logEntity.setResultRows(resultRows);
            executionLogRepository.save(logEntity);

            // 프로시저 상태 업데이트
            String resultMsg = String.format("성공 - %s: %d건, 소요시간: %dms",
                    queryType, queryType.equals("SELECT") ? resultRows : affectedRows, duration);
            procedureRepository.updateLastExecution(procedureId, endTime, "SUCCESS", resultMsg);
            procedureRepository.resetFailureCount(procedureId);

            log.info("프로시저 실행 완료: procedureId={}, duration={}ms", procedureId, duration);

            return ProcedureExecutionLogDto.fromEntity(logEntity);

        } catch (Exception e) {
            long execEnd = System.currentTimeMillis();
            long duration = execEnd - startTime.getNano() / 1_000_000;
            LocalDateTime endTime = LocalDateTime.now();

            String errorMsg = e.getMessage();
            String errorDetail = getStackTrace(e);

            // 실패 로그 업데이트
            logEntity.setExecStatus("FAILED");
            logEntity.setExecEndDt(endTime);
            logEntity.setExecDurationMs(duration);
            logEntity.setErrorMessage(errorMsg != null && errorMsg.length() > 2000 ? errorMsg.substring(0, 2000) : errorMsg);
            logEntity.setErrorDetail(errorDetail);
            executionLogRepository.save(logEntity);

            // 프로시저 상태 업데이트
            procedureRepository.updateLastExecution(procedureId, endTime, "FAILED", errorMsg);
            procedureRepository.incrementFailureCount(procedureId);

            log.error("프로시저 실행 실패: procedureId={}, error={}", procedureId, errorMsg, e);

            return ProcedureExecutionLogDto.fromEntity(logEntity);

        } finally {
            runningProcedures.remove(procedureId);
        }
    }

    /**
     * JdbcTemplate 결정 (connectionId 기반)
     */
    private JdbcTemplate resolveJdbcTemplate(String connectionId) {
        if (connectionId == null || connectionId.isEmpty()) {
            return jdbcTemplate;  // 기본 DataSource
        }
        return dynamicDataSourceService.getJdbcTemplate(connectionId);
    }

    /**
     * PL/pgSQL 또는 PL/SQL 익명 블록 실행
     * PostgreSQL: DO $$ DECLARE ... BEGIN ... END $$;
     * Oracle: DECLARE ... BEGIN ... END;
     */
    private void executeAnonymousBlock(JdbcTemplate targetJdbcTemplate, String sql) {
        String trimmedSql = sql.trim();

        // PostgreSQL DO 블록이 아니면 DO $$ ... $$ 로 감싸기
        if (!trimmedSql.toUpperCase().startsWith("DO")) {
            // DECLARE나 BEGIN으로 시작하면 DO 블록으로 감싸기
            if (trimmedSql.toUpperCase().startsWith("DECLARE") ||
                trimmedSql.toUpperCase().startsWith("BEGIN")) {
                sql = "DO $$\n" + trimmedSql + "\n$$;";
            }
        }

        log.debug("익명 블록 실행: \n{}", sql);
        targetJdbcTemplate.execute(sql);
    }

    /**
     * 여러 SQL 문을 순차적으로 실행 (스크립트 모드)
     * 세미콜론으로 구분된 각 SQL을 개별 실행
     */
    private int executeScript(JdbcTemplate targetJdbcTemplate, String sql) {
        int totalAffected = 0;

        // 세미콜론으로 분리하되, 문자열 내부의 세미콜론은 제외
        String[] statements = splitSqlStatements(sql);

        for (String statement : statements) {
            String trimmed = statement.trim();
            if (trimmed.isEmpty()) continue;

            log.debug("스크립트 SQL 실행: {}", trimmed);

            String upper = trimmed.toUpperCase();
            if (upper.startsWith("SELECT")) {
                targetJdbcTemplate.queryForList(trimmed);
            } else if (upper.startsWith("INSERT") || upper.startsWith("UPDATE") || upper.startsWith("DELETE")) {
                totalAffected += targetJdbcTemplate.update(trimmed);
            } else {
                targetJdbcTemplate.execute(trimmed);
            }
        }

        return totalAffected;
    }

    /**
     * SQL 문을 세미콜론으로 분리 (문자열 내부 세미콜론 제외)
     */
    private String[] splitSqlStatements(String sql) {
        // 간단한 구현: $$ 블록 내부는 분리하지 않음
        if (sql.contains("$$")) {
            // PL/pgSQL 블록이 포함된 경우 단일 실행
            return new String[] { sql };
        }
        return sql.split(";(?=(?:[^']*'[^']*')*[^']*$)");
    }

    /**
     * 프로시저가 현재 실행 중인지 확인
     */
    public boolean isRunning(String procedureId) {
        return runningProcedures.containsKey(procedureId);
    }

    /**
     * 현재 실행 중인 프로시저 목록
     */
    public List<String> getRunningProcedures() {
        return List.copyOf(runningProcedures.keySet());
    }

    // ==================== 실행 로그 조회 ====================

    /**
     * 실행 로그 목록 조회 (페이징)
     */
    @Transactional(readOnly = true)
    public Page<ProcedureExecutionLogDto> getExecutionLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return executionLogRepository.findAllByOrderByExecStartDtDesc(pageable)
                .map(ProcedureExecutionLogDto::fromEntity);
    }

    /**
     * 프로시저별 실행 로그 조회 (페이징)
     */
    @Transactional(readOnly = true)
    public Page<ProcedureExecutionLogDto> getExecutionLogsByProcedure(String procedureId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return executionLogRepository.findByProcedureIdOrderByExecStartDtDesc(procedureId, pageable)
                .map(ProcedureExecutionLogDto::fromEntity);
    }

    /**
     * 프로시저별 최근 로그 조회
     */
    @Transactional(readOnly = true)
    public List<ProcedureExecutionLogDto> getRecentLogs(String procedureId) {
        return executionLogRepository.findTop10ByProcedureIdOrderByExecStartDtDesc(procedureId).stream()
                .map(ProcedureExecutionLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 실패 로그 조회
     */
    @Transactional(readOnly = true)
    public List<ProcedureExecutionLogDto> getFailedLogs() {
        return executionLogRepository.findAllFailedLogs().stream()
                .map(ProcedureExecutionLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 실행 중인 로그 조회
     */
    @Transactional(readOnly = true)
    public List<ProcedureExecutionLogDto> getRunningLogs() {
        return executionLogRepository.findRunningLogs().stream()
                .map(ProcedureExecutionLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    // ==================== 통계 ====================

    /**
     * 실행 통계 조회
     */
    @Transactional(readOnly = true)
    public List<ProcedureStatsDto> getExecutionStats(int days) {
        LocalDateTime startDt = LocalDateTime.now().minusDays(days);
        List<Object[]> stats = executionLogRepository.getExecutionStatsSince(startDt);

        return stats.stream()
                .map(row -> {
                    String procedureId = (String) row[0];
                    String procedureName = (String) row[1];
                    Long total = (Long) row[2];
                    Long success = (Long) row[3];
                    Long failed = (Long) row[4];
                    Double successRate = total > 0 ? (success * 100.0 / total) : 0.0;

                    return ProcedureStatsDto.builder()
                            .procedureId(procedureId)
                            .procedureName(procedureName)
                            .totalExecutions(total)
                            .successCount(success)
                            .failedCount(failed)
                            .successRate(successRate)
                            .build();
                })
                .collect(Collectors.toList());
    }

    // ==================== 유틸리티 ====================

    /**
     * 오래된 로그 정리
     */
    @Transactional
    public void cleanupOldLogs(int retentionDays) {
        LocalDateTime beforeDt = LocalDateTime.now().minusDays(retentionDays);
        int deleted = executionLogRepository.deleteByExecStartDtBefore(beforeDt);
        log.info("오래된 실행 로그 삭제: {} 건 ({}일 이전)", deleted, retentionDays);
    }

    private String getStackTrace(Exception e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String stackTrace = sw.toString();
        return stackTrace.length() > 4000 ? stackTrace.substring(0, 4000) : stackTrace;
    }
}
