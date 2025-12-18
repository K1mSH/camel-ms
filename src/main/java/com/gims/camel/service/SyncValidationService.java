package com.gims.camel.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gims.camel.dto.SyncValidationDto;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.entity.SyncValidationLogEntity;
import com.gims.camel.entity.TableMappingEntity;
import com.gims.camel.repository.SyncModuleRepository;
import com.gims.camel.repository.SyncValidationLogRepository;
import com.gims.camel.repository.TableMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Sync 검증 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncValidationService {

    private final SyncValidationLogRepository validationLogRepository;
    private final SyncModuleRepository moduleRepository;
    private final TableMappingRepository tableMappingRepository;
    private final DynamicDataSourceService dynamicDataSourceService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 모듈의 모든 테이블 매핑에 대해 검증 수행
     */
    @Transactional
    public List<SyncValidationDto> validateModule(String moduleId) {
        log.info("모듈 전체 검증 시작: moduleId={}", moduleId);

        SyncModuleEntity module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("모듈을 찾을 수 없습니다: " + moduleId));

        if (module.getSourceConnectionId() == null || module.getTargetConnectionId() == null) {
            throw new RuntimeException("Source/Target DB 연결 설정이 필요합니다.");
        }

        List<TableMappingEntity> mappings = tableMappingRepository.findByModuleId(moduleId);
        if (mappings.isEmpty()) {
            throw new RuntimeException("테이블 매핑이 없습니다.");
        }

        List<SyncValidationDto> results = new ArrayList<>();
        for (TableMappingEntity mapping : mappings) {
            if (!"Y".equals(mapping.getUseYn())) continue;

            SyncValidationDto result = validateTableMapping(
                    moduleId,
                    module.getSourceConnectionId(),
                    module.getTargetConnectionId(),
                    mapping
            );
            results.add(result);
        }

        log.info("모듈 전체 검증 완료: moduleId={}, 테이블 수={}", moduleId, results.size());
        return results;
    }

    /**
     * 단일 테이블 매핑에 대해 검증 수행
     * PK는 TableMapping에 저장된 pkColumn/targetPkColumn 사용 (자동 감지됨)
     */
    @Transactional
    public SyncValidationDto validateTableMapping(String moduleId,
                                                   String sourceConnectionId,
                                                   String targetConnectionId,
                                                   TableMappingEntity mapping) {
        String sourceTable = mapping.getSourceTable();
        String targetTable = mapping.getTargetTable();

        // TableMapping에서 PK 컬럼 정보 조회 (자동 감지된 값)
        String sourcePkColumn = mapping.getPkColumn();
        String targetPkColumn = mapping.getTargetPkColumn();

        log.info("테이블 검증 시작: {} -> {}, SourcePK={}, TargetPK={}",
                sourceTable, targetTable, sourcePkColumn, targetPkColumn);

        Long sourceCount = 0L;
        Long targetCount = 0L;
        List<String> missingIds = new ArrayList<>();
        String errorMessage = null;

        try {
            // 1. Source 건수 조회
            sourceCount = dynamicDataSourceService.countTableRecords(sourceConnectionId, sourceTable);
            log.debug("Source 건수: {}", sourceCount);

            // 2. Target 건수 조회
            targetCount = dynamicDataSourceService.countTableRecords(targetConnectionId, targetTable);
            log.debug("Target 건수: {}", targetCount);

            // 3. ID 비교 (PK 매핑이 설정된 경우에만)
            if (sourcePkColumn != null && targetPkColumn != null) {
                missingIds = findMissingIds(
                        sourceConnectionId, sourceTable, sourcePkColumn,
                        targetConnectionId, targetTable, targetPkColumn
                );
                log.debug("누락된 ID 개수: {}", missingIds.size());
            } else {
                log.warn("PK 매핑이 설정되지 않아 ID 비교를 건너뜁니다: {} -> {}", sourceTable, targetTable);
            }

        } catch (Exception e) {
            log.error("테이블 검증 중 오류: {} -> {}", sourceTable, targetTable, e);
            errorMessage = e.getMessage();
        }

        // 4. 결과 판정
        boolean countMatch = sourceCount.equals(targetCount);
        boolean idMatch = sourcePkColumn == null || missingIds.isEmpty(); // PK 미설정 시 ID 검증 통과
        String validationResult = determineResult(errorMessage, countMatch, idMatch);

        // 5. 결과 저장
        SyncValidationLogEntity logEntity = buildValidationLog(
                moduleId, sourceTable, targetTable,
                sourceCount, targetCount, countMatch,
                missingIds, idMatch, validationResult, errorMessage
        );

        SyncValidationLogEntity saved = validationLogRepository.save(logEntity);
        log.info("테이블 검증 완료: {} -> {}, result={}, source={}, target={}, missing={}",
                sourceTable, targetTable, validationResult, sourceCount, targetCount, missingIds.size());

        return SyncValidationDto.fromEntity(saved);
    }

    /**
     * Source에 있고 Target에 없는 ID 찾기
     */
    private List<String> findMissingIds(String sourceConnId, String sourceTable, String sourcePkCol,
                                         String targetConnId, String targetTable, String targetPkCol) {
        // Source ID 목록 조회
        List<String> sourceIds = dynamicDataSourceService.getIdList(sourceConnId, sourceTable, sourcePkCol);
        log.debug("Source ID 개수: {}", sourceIds.size());

        // Target ID 목록 조회
        List<String> targetIds = dynamicDataSourceService.getIdList(targetConnId, targetTable, targetPkCol);
        log.debug("Target ID 개수: {}", targetIds.size());

        // Source에 있고 Target에 없는 ID
        Set<String> targetIdSet = new HashSet<>(targetIds);
        return sourceIds.stream()
                .filter(id -> id != null && !targetIdSet.contains(id))
                .collect(Collectors.toList());
    }

    /**
     * 검증 결과 판정
     */
    private String determineResult(String errorMessage, boolean countMatch, boolean idMatch) {
        if (errorMessage != null) {
            return "FAILED";
        } else if (countMatch && idMatch) {
            return "SUCCESS";
        } else if (countMatch || idMatch) {
            return "PARTIAL";
        } else {
            return "FAILED";
        }
    }

    /**
     * 검증 로그 Entity 생성
     */
    private SyncValidationLogEntity buildValidationLog(String moduleId, String sourceTable, String targetTable,
                                                        Long sourceCount, Long targetCount, boolean countMatch,
                                                        List<String> missingIds, boolean idMatch,
                                                        String validationResult, String errorMessage) {
        String missingIdsJson = null;
        try {
            if (!missingIds.isEmpty()) {
                // 최대 500개까지 저장
                List<String> limitedIds = missingIds.size() > 500
                        ? missingIds.subList(0, 500)
                        : missingIds;
                missingIdsJson = objectMapper.writeValueAsString(limitedIds);
            }
        } catch (Exception e) {
            log.warn("누락 ID JSON 변환 실패", e);
        }

        return SyncValidationLogEntity.builder()
                .moduleId(moduleId)
                .sourceTable(sourceTable)
                .targetTable(targetTable)
                .sourceCount(sourceCount)
                .targetCount(targetCount)
                .countMatch(countMatch)
                .missingIdsCount(missingIds.size())
                .missingIdsJson(missingIdsJson)
                .idMatch(idMatch)
                .validationResult(validationResult)
                .errorMessage(errorMessage)
                .build();
    }

    /**
     * Sync 검증 수행 및 결과 저장 (기존 호환용)
     */
    @Transactional
    public SyncValidationDto validateSync(String moduleId, Long execId,
                                           String sourceTable, String targetTable,
                                           String sourceConnectionId, String targetConnectionId,
                                           String pkColumn,
                                           LocalDateTime syncStartDt, LocalDateTime syncEndDt) {
        log.info("Sync 검증 시작: moduleId={}, sourceTable={}, targetTable={}", moduleId, sourceTable, targetTable);

        Long sourceCount = 0L;
        Long targetCount = 0L;
        List<String> missingIds = new ArrayList<>();
        String errorMessage = null;

        try {
            // 1. Source 건수 조회
            sourceCount = dynamicDataSourceService.countTableRecords(sourceConnectionId, sourceTable);
            log.debug("Source 건수: {}", sourceCount);

            // 2. Target 건수 조회
            targetCount = dynamicDataSourceService.countTableRecords(targetConnectionId, targetTable);
            log.debug("Target 건수: {}", targetCount);

            // 3. ID 비교 (Source에 있고 Target에 없는 ID 찾기)
            if (pkColumn != null && !pkColumn.isEmpty()) {
                missingIds = findMissingIds(sourceConnectionId, sourceTable, pkColumn,
                        targetConnectionId, targetTable, pkColumn);
                log.debug("누락된 ID 개수: {}", missingIds.size());
            }

        } catch (Exception e) {
            log.error("Sync 검증 중 오류 발생: moduleId={}", moduleId, e);
            errorMessage = e.getMessage();
        }

        // 4. 결과 판정
        boolean countMatch = sourceCount.equals(targetCount);
        boolean idMatch = missingIds.isEmpty();
        String validationResult = determineResult(errorMessage, countMatch, idMatch);

        // 5. 결과 저장
        SyncValidationLogEntity logEntity = buildValidationLog(
                moduleId, sourceTable, targetTable,
                sourceCount, targetCount, countMatch,
                missingIds, idMatch, validationResult, errorMessage
        );
        logEntity.setExecId(execId);
        logEntity.setSyncStartDt(syncStartDt);
        logEntity.setSyncEndDt(syncEndDt);

        SyncValidationLogEntity saved = validationLogRepository.save(logEntity);
        log.info("Sync 검증 완료: moduleId={}, result={}, sourceCount={}, targetCount={}",
                moduleId, validationResult, sourceCount, targetCount);

        return SyncValidationDto.fromEntity(saved);
    }

    /**
     * 검증 결과 직접 저장 (외부 모듈에서 검증 결과를 받는 경우)
     */
    @Transactional
    public SyncValidationDto saveValidationResult(String moduleId, Long execId,
                                                   String sourceTable, String targetTable,
                                                   Long sourceCount, Long targetCount,
                                                   List<String> missingIds,
                                                   LocalDateTime syncStartDt, LocalDateTime syncEndDt) {
        boolean countMatch = sourceCount != null && targetCount != null && sourceCount.equals(targetCount);
        boolean idMatch = missingIds == null || missingIds.isEmpty();

        String validationResult;
        if (countMatch && idMatch) {
            validationResult = "SUCCESS";
        } else if (countMatch || idMatch) {
            validationResult = "PARTIAL";
        } else {
            validationResult = "FAILED";
        }

        String missingIdsJson = null;
        try {
            if (missingIds != null && !missingIds.isEmpty()) {
                List<String> limitedIds = missingIds.size() > 100
                    ? missingIds.subList(0, 100)
                    : missingIds;
                missingIdsJson = objectMapper.writeValueAsString(limitedIds);
            }
        } catch (Exception e) {
            log.warn("누락 ID JSON 변환 실패", e);
        }

        SyncValidationLogEntity logEntity = SyncValidationLogEntity.builder()
                .execId(execId)
                .moduleId(moduleId)
                .sourceTable(sourceTable)
                .targetTable(targetTable)
                .sourceCount(sourceCount)
                .targetCount(targetCount)
                .countMatch(countMatch)
                .missingIdsCount(missingIds != null ? missingIds.size() : 0)
                .missingIdsJson(missingIdsJson)
                .idMatch(idMatch)
                .validationResult(validationResult)
                .syncStartDt(syncStartDt)
                .syncEndDt(syncEndDt)
                .build();

        SyncValidationLogEntity saved = validationLogRepository.save(logEntity);
        return SyncValidationDto.fromEntity(saved);
    }

    /**
     * 모듈별 최근 검증 결과 조회
     */
    @Transactional(readOnly = true)
    public SyncValidationDto getLatestValidation(String moduleId) {
        return validationLogRepository.findTopByModuleIdOrderByValidationDtDesc(moduleId)
                .map(SyncValidationDto::fromEntity)
                .orElse(null);
    }

    /**
     * 모듈별 검증 이력 조회
     */
    @Transactional(readOnly = true)
    public List<SyncValidationDto> getValidationHistory(String moduleId) {
        return validationLogRepository.findTop10ByModuleIdOrderByValidationDtDesc(moduleId)
                .stream()
                .map(SyncValidationDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 실패한 검증 목록 조회
     */
    @Transactional(readOnly = true)
    public List<SyncValidationDto> getFailedValidations() {
        return validationLogRepository.findFailedValidations()
                .stream()
                .map(SyncValidationDto::fromEntity)
                .collect(Collectors.toList());
    }
}
