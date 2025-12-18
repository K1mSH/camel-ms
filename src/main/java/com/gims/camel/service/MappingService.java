package com.gims.camel.service;

import com.gims.camel.dto.ColumnMappingDto;
import com.gims.camel.dto.MappingConfigDto;
import com.gims.camel.dto.TableMappingDto;
import com.gims.camel.entity.ColumnMappingEntity;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.entity.TableMappingEntity;
import com.gims.camel.repository.ColumnMappingRepository;
import com.gims.camel.repository.SyncModuleRepository;
import com.gims.camel.repository.TableMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 매핑 관리 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MappingService {

    private final TableMappingRepository tableMappingRepository;
    private final ColumnMappingRepository columnMappingRepository;
    private final SyncModuleRepository syncModuleRepository;
    private final SubModuleMetadataService subModuleMetadataService;

    // ==================== 테이블 매핑 ====================

    /**
     * 모듈별 테이블 매핑 목록 조회
     */
    @Transactional(readOnly = true)
    public List<TableMappingDto> getTableMappings(String moduleId) {
        List<TableMappingEntity> entities = tableMappingRepository.findByModuleId(moduleId);
        return entities.stream()
                .map(entity -> {
                    TableMappingDto dto = TableMappingDto.fromEntity(entity);
                    // 해당 테이블 매핑의 컬럼 매핑 포함
                    List<ColumnMappingDto> columnMappings = getColumnMappings(
                            moduleId, entity.getSourceTable(), entity.getTargetTable());
                    dto.setColumnMappings(columnMappings);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * 테이블 매핑 상세 조회
     */
    @Transactional(readOnly = true)
    public Optional<TableMappingDto> getTableMapping(Long tableMappingId) {
        return tableMappingRepository.findById(tableMappingId)
                .map(entity -> {
                    TableMappingDto dto = TableMappingDto.fromEntity(entity);
                    List<ColumnMappingDto> columnMappings = getColumnMappings(
                            entity.getModuleId(), entity.getSourceTable(), entity.getTargetTable());
                    dto.setColumnMappings(columnMappings);
                    return dto;
                });
    }

    /**
     * 테이블 매핑 저장
     * PK 컬럼은 자동으로 감지하여 설정
     */
    @Transactional
    public TableMappingDto saveTableMapping(TableMappingDto dto) {
        // PK 컬럼 자동 감지
        if (dto.getPkColumn() == null || dto.getPkColumn().isEmpty()) {
            try {
                String sourcePk = subModuleMetadataService.getPkColumn(dto.getModuleId(), "source", dto.getSourceTable());
                dto.setPkColumn(sourcePk);
                log.info("Source PK 자동 감지: {} -> {}", dto.getSourceTable(), sourcePk);
            } catch (Exception e) {
                log.warn("Source PK 자동 감지 실패: {}", e.getMessage());
            }
        }

        if (dto.getTargetPkColumn() == null || dto.getTargetPkColumn().isEmpty()) {
            try {
                String targetPk = subModuleMetadataService.getPkColumn(dto.getModuleId(), "target", dto.getTargetTable());
                dto.setTargetPkColumn(targetPk);
                log.info("Target PK 자동 감지: {} -> {}", dto.getTargetTable(), targetPk);
            } catch (Exception e) {
                log.warn("Target PK 자동 감지 실패: {}", e.getMessage());
            }
        }

        TableMappingEntity entity = dto.toEntity();
        TableMappingEntity saved = tableMappingRepository.save(entity);
        log.info("테이블 매핑 저장 완료: {} -> {}, PK: {} -> {}",
                saved.getSourceTable(), saved.getTargetTable(),
                saved.getPkColumn(), saved.getTargetPkColumn());
        return TableMappingDto.fromEntity(saved);
    }

    /**
     * 테이블 매핑 삭제
     */
    @Transactional
    public void deleteTableMapping(Long tableMappingId) {
        tableMappingRepository.findById(tableMappingId).ifPresent(entity -> {
            tableMappingRepository.delete(entity);
            log.info("테이블 매핑 삭제 완료: id={}", tableMappingId);
        });
    }

    // ==================== 컬럼 매핑 ====================

    /**
     * 테이블별 컬럼 매핑 목록 조회
     */
    @Transactional(readOnly = true)
    public List<ColumnMappingDto> getColumnMappings(String moduleId, String sourceTable, String targetTable) {
        List<ColumnMappingEntity> entities = columnMappingRepository
                .findByModuleIdAndSourceTableAndTargetTable(moduleId, sourceTable, targetTable);
        return entities.stream()
                .map(ColumnMappingDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 모듈별 전체 컬럼 매핑 조회
     */
    @Transactional(readOnly = true)
    public List<ColumnMappingDto> getAllColumnMappings(String moduleId) {
        List<ColumnMappingEntity> entities = columnMappingRepository.findByModuleId(moduleId);
        return entities.stream()
                .map(ColumnMappingDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 컬럼 매핑 상세 조회
     */
    @Transactional(readOnly = true)
    public Optional<ColumnMappingDto> getColumnMapping(Long mappingId) {
        return columnMappingRepository.findById(mappingId)
                .map(ColumnMappingDto::fromEntity);
    }

    /**
     * 컬럼 매핑 저장
     */
    @Transactional
    public ColumnMappingDto saveColumnMapping(ColumnMappingDto dto) {
        ColumnMappingEntity entity = dto.toEntity();
        ColumnMappingEntity saved = columnMappingRepository.save(entity);
        log.info("컬럼 매핑 저장 완료: {}.{} -> {}.{}",
                saved.getSourceTable(), saved.getSourceColumn(),
                saved.getTargetTable(), saved.getTargetColumn());
        return ColumnMappingDto.fromEntity(saved);
    }

    /**
     * 컬럼 매핑 일괄 저장 (기존 매핑 삭제 후 저장)
     */
    @Transactional
    public List<ColumnMappingDto> saveColumnMappings(List<ColumnMappingDto> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return List.of();
        }

        // 첫 번째 항목에서 moduleId 추출
        String moduleId = dtoList.get(0).getModuleId();

        // 기존 매핑 삭제
        columnMappingRepository.deleteByModuleId(moduleId);
        log.info("기존 컬럼 매핑 삭제 완료: moduleId={}", moduleId);

        // 새 매핑 저장
        List<ColumnMappingEntity> entities = dtoList.stream()
                .map(ColumnMappingDto::toEntity)
                .collect(Collectors.toList());
        List<ColumnMappingEntity> savedList = columnMappingRepository.saveAll(entities);
        log.info("컬럼 매핑 일괄 저장 완료: {} 건", savedList.size());
        return savedList.stream()
                .map(ColumnMappingDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 컬럼 매핑 삭제
     */
    @Transactional
    public void deleteColumnMapping(Long mappingId) {
        columnMappingRepository.deleteById(mappingId);
        log.info("컬럼 매핑 삭제 완료: id={}", mappingId);
    }

    // ==================== 전체 매핑 설정 ====================

    /**
     * 모듈에 전송할 전체 매핑 설정 조회
     *
     * ColumnMapping만 저장된 경우에도 테이블 매핑 구조로 변환하여 반환
     */
    @Transactional(readOnly = true)
    public MappingConfigDto getMappingConfig(String moduleId) {
        Optional<SyncModuleEntity> moduleOpt = syncModuleRepository.findById(moduleId);
        if (moduleOpt.isEmpty()) {
            log.warn("모듈을 찾을 수 없습니다: {}", moduleId);
            return null;
        }

        SyncModuleEntity module = moduleOpt.get();

        // 먼저 TableMapping 조회
        List<TableMappingDto> tableMappings = getTableMappings(moduleId);

        // TableMapping이 없으면 ColumnMapping에서 테이블 매핑 구조 생성
        if (tableMappings.isEmpty()) {
            tableMappings = buildTableMappingsFromColumnMappings(moduleId);
        }

        log.info("매핑 설정 조회: moduleId={}, tableMappings={}", moduleId, tableMappings.size());

        return MappingConfigDto.builder()
                .moduleId(moduleId)
                .moduleName(module.getModuleName())
                .tableMappings(tableMappings)
                .build();
    }

    /**
     * ColumnMapping 데이터로부터 TableMapping 구조 생성
     */
    private List<TableMappingDto> buildTableMappingsFromColumnMappings(String moduleId) {
        List<ColumnMappingEntity> columnMappings = columnMappingRepository.findByModuleId(moduleId);

        if (columnMappings.isEmpty()) {
            log.info("컬럼 매핑 데이터 없음: moduleId={}", moduleId);
            return List.of();
        }

        // sourceTable-targetTable 조합별로 그룹핑
        return columnMappings.stream()
                .collect(Collectors.groupingBy(
                        cm -> cm.getSourceTable() + "::" + cm.getTargetTable()
                ))
                .entrySet().stream()
                .map(entry -> {
                    String[] tables = entry.getKey().split("::");
                    String sourceTable = tables[0];
                    String targetTable = tables.length > 1 ? tables[1] : "";

                    List<ColumnMappingDto> colMappings = entry.getValue().stream()
                            .map(ColumnMappingDto::fromEntity)
                            .collect(Collectors.toList());

                    TableMappingDto tableMapping = new TableMappingDto();
                    tableMapping.setModuleId(moduleId);
                    tableMapping.setSourceTable(sourceTable);
                    tableMapping.setTargetTable(targetTable);
                    tableMapping.setColumnMappings(colMappings);

                    log.info("테이블 매핑 생성: {} -> {}, 컬럼 수={}",
                            sourceTable, targetTable, colMappings.size());

                    return tableMapping;
                })
                .collect(Collectors.toList());
    }

    /**
     * 전체 매핑 설정 저장 (테이블 매핑 + 컬럼 매핑)
     */
    @Transactional
    public void saveMappingConfig(MappingConfigDto config) {
        String moduleId = config.getModuleId();

        if (config.getTableMappings() != null) {
            for (TableMappingDto tableMapping : config.getTableMappings()) {
                tableMapping.setModuleId(moduleId);
                TableMappingDto savedTable = saveTableMapping(tableMapping);

                if (tableMapping.getColumnMappings() != null) {
                    for (ColumnMappingDto columnMapping : tableMapping.getColumnMappings()) {
                        columnMapping.setModuleId(moduleId);
                        columnMapping.setSourceTable(tableMapping.getSourceTable());
                        columnMapping.setTargetTable(tableMapping.getTargetTable());
                        saveColumnMapping(columnMapping);
                    }
                }
            }
        }

        log.info("전체 매핑 설정 저장 완료: moduleId={}", moduleId);
    }
}
