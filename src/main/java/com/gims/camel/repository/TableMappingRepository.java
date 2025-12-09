package com.gims.camel.repository;

import com.gims.camel.entity.TableMappingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 테이블 매핑 Repository
 */
@Repository
public interface TableMappingRepository extends JpaRepository<TableMappingEntity, Long> {

    /**
     * 모듈별 테이블 매핑 조회
     */
    List<TableMappingEntity> findByModuleId(String moduleId);

    /**
     * 모듈 및 소스/타겟 테이블로 조회
     */
    Optional<TableMappingEntity> findByModuleIdAndSourceTableAndTargetTable(
            String moduleId, String sourceTable, String targetTable);

    /**
     * 모듈별 매핑 삭제
     */
    void deleteByModuleId(String moduleId);
}
