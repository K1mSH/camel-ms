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
}
