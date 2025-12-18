package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 동기화 모듈 정보 Entity
 */
@Entity
@Table(name = "SYNC_MODULE_TB")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncModuleEntity {

    @Id
    @Column(name = "MODULE_ID", length = 50)
    private String moduleId;

    @Column(name = "MODULE_NAME", length = 200, nullable = false)
    private String moduleName;

    @Column(name = "MODULE_DESC", length = 1000)
    private String moduleDesc;

    @Column(name = "SCHEDULE_CRON", length = 100)
    private String scheduleCron;

    @Column(name = "MODULE_TYPE", length = 20)
    @Builder.Default
    private String moduleType = "EXTERNAL";

    @Column(name = "MODULE_URL", length = 500)
    private String moduleUrl;

    /**
     * Source DB 연결 ID (검증용)
     */
    @Column(name = "SOURCE_CONNECTION_ID", length = 50)
    private String sourceConnectionId;

    /**
     * Target DB 연결 ID (검증용)
     */
    @Column(name = "TARGET_CONNECTION_ID", length = 50)
    private String targetConnectionId;

    @Column(name = "USE_YN", length = 1)
    @Builder.Default
    private String useYn = "Y";

    @Column(name = "MANAGER_NAME", length = 50)
    private String managerName;

    @Column(name = "MANAGER_EMAIL", length = 100)
    private String managerEmail;

    @Lob
    @Column(name = "CONFIG_JSON")
    private String configJson;

    @Column(name = "TIMEOUT_MINUTES")
    @Builder.Default
    private Integer timeoutMinutes = 60;

    /**
     * 동기화 기간 모드: RELATIVE (상대적, 현재 기준 N시간 전) / ABSOLUTE (절대적, 특정 기간)
     */
    @Column(name = "SYNC_PERIOD_MODE", length = 20)
    @Builder.Default
    private String syncPeriodMode = "RELATIVE";

    /**
     * 상대적 시간: 현재시간 기준 N시간 전 데이터 동기화
     */
    @Column(name = "SYNC_HOURS_BEFORE")
    @Builder.Default
    private Integer syncHoursBefore = 24;

    /**
     * 절대적 기간: 시작일시 (수동 실행용)
     */
    @Column(name = "SYNC_START_DT")
    private LocalDateTime syncStartDt;

    /**
     * 절대적 기간: 종료일시 (수동 실행용)
     */
    @Column(name = "SYNC_END_DT")
    private LocalDateTime syncEndDt;

    @Column(name = "LAST_EXEC_TIME")
    private LocalDateTime lastExecTime;

    @Column(name = "LAST_EXEC_STATUS", length = 20)
    private String lastExecStatus;

    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;

    public boolean isUseYn() {
        return "Y".equalsIgnoreCase(this.useYn);
    }

    public boolean isExternalModule() {
        return "EXTERNAL".equalsIgnoreCase(this.moduleType);
    }

    /**
     * 상대적 기간 모드인지 확인
     */
    public boolean isRelativeMode() {
        return "RELATIVE".equalsIgnoreCase(this.syncPeriodMode);
    }

    /**
     * 실제 동기화 시작일시 반환
     * - RELATIVE 모드: 현재시간 - N시간
     * - ABSOLUTE 모드: 설정된 syncStartDt
     */
    public LocalDateTime getEffectiveStartDt() {
        if (isRelativeMode()) {
            int hours = syncHoursBefore != null ? syncHoursBefore : 24;
            return LocalDateTime.now().minusHours(hours);
        }
        return syncStartDt;
    }

    /**
     * 실제 동기화 종료일시 반환
     * - RELATIVE 모드: 현재시간
     * - ABSOLUTE 모드: 설정된 syncEndDt
     */
    public LocalDateTime getEffectiveEndDt() {
        if (isRelativeMode()) {
            return LocalDateTime.now();
        }
        return syncEndDt;
    }
}
