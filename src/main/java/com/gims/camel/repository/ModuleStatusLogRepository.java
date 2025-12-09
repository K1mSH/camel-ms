package com.gims.camel.repository;

import com.gims.camel.entity.ModuleStatusLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 모듈 상태 로그 Repository
 */
@Repository
public interface ModuleStatusLogRepository extends JpaRepository<ModuleStatusLogEntity, Long> {

    /**
     * 모듈별 로그 조회 (최신순)
     */
    List<ModuleStatusLogEntity> findByModuleIdOrderByCheckDtDesc(String moduleId);

    /**
     * 모듈별 로그 조회 (페이징)
     */
    Page<ModuleStatusLogEntity> findByModuleIdOrderByCheckDtDesc(String moduleId, Pageable pageable);

    /**
     * 모듈별 최근 로그 조회
     */
    Optional<ModuleStatusLogEntity> findFirstByModuleIdOrderByCheckDtDesc(String moduleId);

    /**
     * 모듈별 특정 상태 로그 조회
     */
    List<ModuleStatusLogEntity> findByModuleIdAndStatusOrderByCheckDtDesc(String moduleId, String status);

    /**
     * 기간별 로그 조회
     */
    List<ModuleStatusLogEntity> findByCheckDtBetweenOrderByCheckDtDesc(
            LocalDateTime startDt, LocalDateTime endDt);

    /**
     * 모듈별 기간별 로그 조회
     */
    List<ModuleStatusLogEntity> findByModuleIdAndCheckDtBetweenOrderByCheckDtDesc(
            String moduleId, LocalDateTime startDt, LocalDateTime endDt);

    /**
     * 장애 로그만 조회 (DISCONNECTED, ERROR)
     */
    @Query("SELECT l FROM ModuleStatusLogEntity l WHERE l.status IN ('DISCONNECTED', 'ERROR') ORDER BY l.checkDt DESC")
    List<ModuleStatusLogEntity> findAllErrorLogs();

    /**
     * 모듈별 장애 로그만 조회
     */
    @Query("SELECT l FROM ModuleStatusLogEntity l WHERE l.moduleId = :moduleId AND l.status IN ('DISCONNECTED', 'ERROR') ORDER BY l.checkDt DESC")
    List<ModuleStatusLogEntity> findErrorLogsByModuleId(@Param("moduleId") String moduleId);

    /**
     * 전체 로그 조회 (페이징, 최신순)
     */
    Page<ModuleStatusLogEntity> findAllByOrderByCheckDtDesc(Pageable pageable);

    /**
     * 상태별 로그 조회 (페이징)
     */
    Page<ModuleStatusLogEntity> findByStatusOrderByCheckDtDesc(String status, Pageable pageable);

    /**
     * 오래된 로그 삭제 (보관 기간 초과)
     */
    void deleteByCheckDtBefore(LocalDateTime beforeDt);
}
