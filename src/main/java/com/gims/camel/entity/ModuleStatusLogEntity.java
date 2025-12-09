package com.gims.camel.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 모듈 연결 상태 로그 Entity
 */
@Entity
@Table(name = "MODULE_STATUS_LOG_TB")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ModuleStatusLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LOG_ID")
    private Long logId;

    @Column(name = "MODULE_ID", nullable = false, length = 50)
    private String moduleId;

    @Column(name = "MODULE_NAME", length = 100)
    private String moduleName;

    @Column(name = "MODULE_URL", length = 255)
    private String moduleUrl;

    /**
     * 상태: CONNECTED, DISCONNECTED, ERROR
     */
    @Column(name = "STATUS", nullable = false, length = 20)
    private String status;

    /**
     * 이전 상태 (상태 변경 추적용)
     */
    @Column(name = "PREV_STATUS", length = 20)
    private String prevStatus;

    /**
     * 응답 시간 (ms)
     */
    @Column(name = "RESPONSE_TIME_MS")
    private Long responseTimeMs;

    /**
     * HTTP 상태 코드
     */
    @Column(name = "HTTP_STATUS_CODE")
    private Integer httpStatusCode;

    /**
     * 에러 메시지
     */
    @Column(name = "ERROR_MESSAGE", length = 1000)
    private String errorMessage;

    /**
     * 상세 에러 (스택트레이스 등)
     */
    @Column(name = "ERROR_DETAIL", columnDefinition = "TEXT")
    private String errorDetail;

    /**
     * 체크 시간
     */
    @CreationTimestamp
    @Column(name = "CHECK_DT", nullable = false)
    private LocalDateTime checkDt;
}
