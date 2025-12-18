package com.gims.camel.repository;

import com.gims.camel.entity.SyncExecutionLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Sync 모듈 실행 로그 Repository
 */
@Repository
public interface SyncExecutionLogRepository extends JpaRepository<SyncExecutionLogEntity, Long> {

    /**
     * 모듈별 실행 로그 조회 (최신순)
     */
    List<SyncExecutionLogEntity> findByModuleIdOrderByStartDtDesc(String moduleId);

    /**
     * 모듈별 최근 N개 실행 로그 조회
     */
    List<SyncExecutionLogEntity> findTop10ByModuleIdOrderByStartDtDesc(String moduleId);

    /**
     * 모듈별 가장 최근 실행 로그 조회
     */
    Optional<SyncExecutionLogEntity> findTopByModuleIdOrderByStartDtDesc(String moduleId);

    /**
     * 상태별 조회
     */
    List<SyncExecutionLogEntity> findByStatus(String status);

    /**
     * 기간별 조회
     */
    @Query("SELECT e FROM SyncExecutionLogEntity e WHERE e.startDt BETWEEN :startDt AND :endDt ORDER BY e.startDt DESC")
    List<SyncExecutionLogEntity> findByPeriod(@Param("startDt") LocalDateTime startDt, @Param("endDt") LocalDateTime endDt);

    /**
     * 실행 중인 로그 조회
     */
    List<SyncExecutionLogEntity> findByStatusOrderByStartDtDesc(String status);
}
