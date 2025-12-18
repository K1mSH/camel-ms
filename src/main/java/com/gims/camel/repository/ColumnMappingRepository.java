package com.gims.camel.repository;

import com.gims.camel.entity.ColumnMappingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 컬럼 매핑 Repository
 */
@Repository
public interface ColumnMappingRepository extends JpaRepository<ColumnMappingEntity, Long> {

    /**
     * 모듈별 컬럼 매핑 조회
     */
    List<ColumnMappingEntity> findByModuleId(String moduleId);

    /**
     * 모듈 및 테이블별 컬럼 매핑 조회
     */
    List<ColumnMappingEntity> findByModuleIdAndSourceTableAndTargetTable(
            String moduleId, String sourceTable, String targetTable);

    /**
     * 모듈별 매핑 삭제
     */
    void deleteByModuleId(String moduleId);

    /**
     * 모듈 및 테이블별 PK 매핑 조회 (검증용)
     */
    List<ColumnMappingEntity> findByModuleIdAndSourceTableAndTargetTableAndIsPrimaryKey(
            String moduleId, String sourceTable, String targetTable, String isPrimaryKey);

    /**
     * 테이블별 활성화된 컬럼 매핑 조회
     */
    List<ColumnMappingEntity> findByModuleIdAndSourceTableAndTargetTableAndUseYn(
            String moduleId, String sourceTable, String targetTable, String useYn);
}
