package com.gims.camel.repository;

import com.gims.camel.entity.DbConnectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * DB 연결정보 Repository
 */
@Repository
public interface DbConnectionRepository extends JpaRepository<DbConnectionEntity, String> {

    /**
     * 활성 연결 목록 조회
     */
    @Query("SELECT c FROM DbConnectionEntity c WHERE c.useYn = 'Y' ORDER BY c.connectionName")
    List<DbConnectionEntity> findActiveConnections();

    /**
     * DB 유형별 연결 목록 조회
     */
    List<DbConnectionEntity> findByDbTypeAndUseYnOrderByConnectionName(String dbType, String useYn);

    /**
     * 연결명으로 검색
     */
    List<DbConnectionEntity> findByConnectionNameContainingIgnoreCase(String connectionName);

    /**
     * 연결 활성화
     */
    @Modifying
    @Query("UPDATE DbConnectionEntity c SET c.useYn = 'Y', c.updDt = CURRENT_TIMESTAMP WHERE c.connectionId = :connectionId")
    int activateConnection(@Param("connectionId") String connectionId);

    /**
     * 연결 비활성화
     */
    @Modifying
    @Query("UPDATE DbConnectionEntity c SET c.useYn = 'N', c.updDt = CURRENT_TIMESTAMP WHERE c.connectionId = :connectionId")
    int deactivateConnection(@Param("connectionId") String connectionId);

    /**
     * 연결 테스트 결과 업데이트
     */
    @Modifying
    @Query("UPDATE DbConnectionEntity c SET c.testSuccessYn = :success, c.lastTestTime = :testTime, c.lastTestMessage = :message, c.updDt = CURRENT_TIMESTAMP WHERE c.connectionId = :connectionId")
    int updateTestResult(@Param("connectionId") String connectionId,
                         @Param("success") String success,
                         @Param("testTime") LocalDateTime testTime,
                         @Param("message") String message);

    /**
     * 특정 호스트의 연결 조회
     */
    List<DbConnectionEntity> findByHostAndPort(String host, Integer port);

    /**
     * 테스트 성공한 활성 연결만 조회
     */
    @Query("SELECT c FROM DbConnectionEntity c WHERE c.useYn = 'Y' AND c.testSuccessYn = 'Y' ORDER BY c.connectionName")
    List<DbConnectionEntity> findActiveAndTestedConnections();

    /**
     * 기본 연결 조회
     */
    @Query("SELECT c FROM DbConnectionEntity c WHERE c.isDefault = 'Y'")
    Optional<DbConnectionEntity> findDefaultConnection();

    /**
     * 기본 연결 해제 (모든 연결의 isDefault를 N으로)
     */
    @Modifying
    @Query("UPDATE DbConnectionEntity c SET c.isDefault = 'N' WHERE c.isDefault = 'Y'")
    int clearDefaultConnection();

    /**
     * 기본 연결 설정
     */
    @Modifying
    @Query("UPDATE DbConnectionEntity c SET c.isDefault = 'Y', c.updDt = CURRENT_TIMESTAMP WHERE c.connectionId = :connectionId")
    int setDefaultConnection(@Param("connectionId") String connectionId);
}
