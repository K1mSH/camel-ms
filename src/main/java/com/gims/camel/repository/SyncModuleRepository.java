package com.gims.camel.repository;

import com.gims.camel.entity.SyncModuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SyncModuleRepository extends JpaRepository<SyncModuleEntity, String> {

    /**
     * 사용여부로 모듈 조회
     */
    List<SyncModuleEntity> findByUseYn(String useYn);

    /**
     * 사용여부별 모듈 수 조회
     */
    long countByUseYn(String useYn);

    /**
     * 활성화된 외부 모듈 조회
     */
    @Query("SELECT m FROM SyncModuleEntity m WHERE m.useYn = 'Y' AND m.moduleType = 'EXTERNAL'")
    List<SyncModuleEntity> findActiveExternalModules();

    /**
     * 스케줄이 설정된 활성 모듈 조회
     */
    @Query("SELECT m FROM SyncModuleEntity m WHERE m.useYn = 'Y' AND m.scheduleCron IS NOT NULL")
    List<SyncModuleEntity> findActiveModulesWithSchedule();
}
