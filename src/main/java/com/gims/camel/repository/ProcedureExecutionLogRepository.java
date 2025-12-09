package com.gims.camel.repository;

import com.gims.camel.entity.ProcedureExecutionLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProcedureExecutionLogRepository extends JpaRepository<ProcedureExecutionLogEntity, Long> {

    /**
     * 모든 로그 조회 (최신순)
     */
    Page<ProcedureExecutionLogEntity> findAllByOrderByExecStartDtDesc(Pageable pageable);

    /**
     * 프로시저별 로그 조회 (최신순)
     */
    Page<ProcedureExecutionLogEntity> findByProcedureIdOrderByExecStartDtDesc(String procedureId, Pageable pageable);

    /**
     * 프로시저별 최근 로그 조회
     */
    List<ProcedureExecutionLogEntity> findTop10ByProcedureIdOrderByExecStartDtDesc(String procedureId);

    /**
     * 프로시저별 마지막 실행 로그 조회
     */
    Optional<ProcedureExecutionLogEntity> findFirstByProcedureIdOrderByExecStartDtDesc(String procedureId);

    /**
     * 실패 로그만 조회
     */
    @Query("SELECT l FROM ProcedureExecutionLogEntity l WHERE l.execStatus = 'FAILED' ORDER BY l.execStartDt DESC")
    List<ProcedureExecutionLogEntity> findAllFailedLogs();

    /**
     * 프로시저별 실패 로그 조회
     */
    @Query("SELECT l FROM ProcedureExecutionLogEntity l WHERE l.procedureId = :procedureId AND l.execStatus = 'FAILED' ORDER BY l.execStartDt DESC")
    List<ProcedureExecutionLogEntity> findFailedLogsByProcedureId(@Param("procedureId") String procedureId);

    /**
     * 현재 실행 중인 로그 조회
     */
    @Query("SELECT l FROM ProcedureExecutionLogEntity l WHERE l.execStatus = 'RUNNING'")
    List<ProcedureExecutionLogEntity> findRunningLogs();

    /**
     * 프로시저별 현재 실행 중인 로그 조회
     */
    Optional<ProcedureExecutionLogEntity> findByProcedureIdAndExecStatus(String procedureId, String execStatus);

    /**
     * 기간별 로그 조회
     */
    List<ProcedureExecutionLogEntity> findByExecStartDtBetweenOrderByExecStartDtDesc(LocalDateTime startDt, LocalDateTime endDt);

    /**
     * 오래된 로그 삭제
     */
    @Modifying
    @Query("DELETE FROM ProcedureExecutionLogEntity l WHERE l.execStartDt < :beforeDt")
    int deleteByExecStartDtBefore(@Param("beforeDt") LocalDateTime beforeDt);

    /**
     * 통계: 상태별 실행 횟수
     */
    @Query("SELECT l.execStatus, COUNT(l) FROM ProcedureExecutionLogEntity l WHERE l.execStartDt >= :startDt GROUP BY l.execStatus")
    List<Object[]> countByStatusSince(@Param("startDt") LocalDateTime startDt);

    /**
     * 통계: 프로시저별 평균 실행 시간
     */
    @Query("SELECT l.procedureId, AVG(l.execDurationMs) FROM ProcedureExecutionLogEntity l WHERE l.execStatus = 'SUCCESS' AND l.execStartDt >= :startDt GROUP BY l.procedureId")
    List<Object[]> avgDurationByProcedureSince(@Param("startDt") LocalDateTime startDt);

    /**
     * 통계: 프로시저별 실행 횟수
     */
    @Query("SELECT l.procedureId, l.procedureName, COUNT(l), " +
           "SUM(CASE WHEN l.execStatus = 'SUCCESS' THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN l.execStatus = 'FAILED' THEN 1 ELSE 0 END) " +
           "FROM ProcedureExecutionLogEntity l WHERE l.execStartDt >= :startDt " +
           "GROUP BY l.procedureId, l.procedureName")
    List<Object[]> getExecutionStatsSince(@Param("startDt") LocalDateTime startDt);
}
