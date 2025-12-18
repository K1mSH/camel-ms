package com.gims.camel.repository;

import com.gims.camel.entity.SyncValidationLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SyncValidationLogRepository extends JpaRepository<SyncValidationLogEntity, Long> {

    /**
     * 모듈별 검증 로그 조회 (최신순)
     */
    List<SyncValidationLogEntity> findByModuleIdOrderByValidationDtDesc(String moduleId);

    /**
     * 실행 ID별 검증 로그 조회
     */
    List<SyncValidationLogEntity> findByExecIdOrderByValidationDtDesc(Long execId);

    /**
     * 모듈별 최근 검증 로그 조회
     */
    Optional<SyncValidationLogEntity> findTopByModuleIdOrderByValidationDtDesc(String moduleId);

    /**
     * 실패한 검증 로그 조회
     */
    @Query("SELECT v FROM SyncValidationLogEntity v WHERE v.validationResult != 'SUCCESS' ORDER BY v.validationDt DESC")
    List<SyncValidationLogEntity> findFailedValidations();

    /**
     * 모듈별 최근 N개 검증 로그 조회
     */
    List<SyncValidationLogEntity> findTop10ByModuleIdOrderByValidationDtDesc(String moduleId);
}
