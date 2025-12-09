package com.gims.camel.repository;

import com.gims.camel.entity.DbProcedureEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DbProcedureRepository extends JpaRepository<DbProcedureEntity, String> {

    /**
     * 사용 여부로 프로시저 조회
     */
    List<DbProcedureEntity> findByUseYn(String useYn);

    /**
     * 활성화된 프로시저 조회
     */
    @Query("SELECT p FROM DbProcedureEntity p WHERE p.useYn = 'Y' ORDER BY p.execPriority")
    List<DbProcedureEntity> findActiveProcedures();

    /**
     * 스케줄이 설정된 활성 프로시저 조회
     */
    @Query("SELECT p FROM DbProcedureEntity p WHERE p.useYn = 'Y' AND p.scheduleCron IS NOT NULL ORDER BY p.execPriority")
    List<DbProcedureEntity> findActiveProceduresWithSchedule();

    /**
     * 마지막 실행 시간 및 상태 업데이트
     */
    @Modifying
    @Query("UPDATE DbProcedureEntity p SET p.lastExecTime = :execTime, p.lastExecStatus = :status, p.lastExecResult = :result WHERE p.procedureId = :procedureId")
    int updateLastExecution(@Param("procedureId") String procedureId,
                           @Param("execTime") LocalDateTime execTime,
                           @Param("status") String status,
                           @Param("result") String result);

    /**
     * 연속 실패 횟수 증가
     */
    @Modifying
    @Query("UPDATE DbProcedureEntity p SET p.consecutiveFailures = p.consecutiveFailures + 1 WHERE p.procedureId = :procedureId")
    int incrementFailureCount(@Param("procedureId") String procedureId);

    /**
     * 연속 실패 횟수 초기화
     */
    @Modifying
    @Query("UPDATE DbProcedureEntity p SET p.consecutiveFailures = 0 WHERE p.procedureId = :procedureId")
    int resetFailureCount(@Param("procedureId") String procedureId);

    /**
     * 프로시저 비활성화
     */
    @Modifying
    @Query("UPDATE DbProcedureEntity p SET p.useYn = 'N' WHERE p.procedureId = :procedureId")
    int deactivateProcedure(@Param("procedureId") String procedureId);

    /**
     * 프로시저 활성화
     */
    @Modifying
    @Query("UPDATE DbProcedureEntity p SET p.useYn = 'Y', p.consecutiveFailures = 0 WHERE p.procedureId = :procedureId")
    int activateProcedure(@Param("procedureId") String procedureId);

    /**
     * 특정 상태의 프로시저 조회
     */
    List<DbProcedureEntity> findByLastExecStatus(String status);

    /**
     * 실패한 프로시저 조회
     */
    @Query("SELECT p FROM DbProcedureEntity p WHERE p.lastExecStatus = 'FAILED' AND p.useYn = 'Y'")
    List<DbProcedureEntity> findFailedProcedures();
}
