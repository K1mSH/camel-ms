package com.gims.camel.entity;

import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * DB 연결정보 Entity
 * 동적으로 여러 데이터베이스에 연결하기 위한 연결정보 관리
 */
@Entity
@Table(name = "DB_CONNECTION_TB")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DbConnectionEntity {

    /**
     * 연결 ID (PK)
     */
    @Id
    @Column(name = "CONNECTION_ID", length = 50)
    private String connectionId;

    /**
     * 연결 이름
     */
    @Column(name = "CONNECTION_NAME", length = 200, nullable = false)
    private String connectionName;

    /**
     * 연결 설명
     */
    @Column(name = "CONNECTION_DESC", length = 500)
    private String connectionDesc;

    /**
     * DB 유형 (POSTGRESQL, ORACLE, MYSQL, MSSQL, H2 등)
     */
    @Column(name = "DB_TYPE", length = 50, nullable = false)
    private String dbType;

    /**
     * 호스트 주소
     */
    @Column(name = "HOST", length = 200, nullable = false)
    private String host;

    /**
     * 포트 번호
     */
    @Column(name = "PORT", nullable = false)
    private Integer port;

    /**
     * 데이터베이스명 (또는 서비스명/SID)
     */
    @Column(name = "DATABASE_NAME", length = 200, nullable = false)
    private String databaseName;

    /**
     * 스키마명 (옵션)
     */
    @Column(name = "SCHEMA_NAME", length = 100)
    private String schemaName;

    /**
     * 사용자명
     */
    @Column(name = "USERNAME", length = 100, nullable = false)
    private String username;

    /**
     * 비밀번호 (암호화 저장 권장)
     */
    @Column(name = "PASSWORD", length = 500, nullable = false)
    private String password;

    /**
     * JDBC URL (자동생성 또는 직접 입력)
     */
    @Column(name = "JDBC_URL", length = 500)
    private String jdbcUrl;

    /**
     * JDBC 드라이버 클래스명
     */
    @Column(name = "DRIVER_CLASS_NAME", length = 200)
    private String driverClassName;

    /**
     * 추가 연결 속성 (JSON 형태)
     * 예: {"connectTimeout": 30, "socketTimeout": 60}
     */
    @Column(name = "CONNECTION_PROPERTIES", length = 1000)
    private String connectionProperties;

    /**
     * 최소 커넥션 풀 크기
     */
    @Column(name = "MIN_POOL_SIZE")
    @Builder.Default
    private Integer minPoolSize = 1;

    /**
     * 최대 커넥션 풀 크기
     */
    @Column(name = "MAX_POOL_SIZE")
    @Builder.Default
    private Integer maxPoolSize = 5;

    /**
     * 연결 타임아웃 (초)
     */
    @Column(name = "CONNECTION_TIMEOUT")
    @Builder.Default
    private Integer connectionTimeout = 30;

    /**
     * 유휴 타임아웃 (초)
     */
    @Column(name = "IDLE_TIMEOUT")
    @Builder.Default
    private Integer idleTimeout = 600;

    /**
     * 사용 여부 (Y/N)
     */
    @Column(name = "USE_YN", length = 1)
    @Builder.Default
    private String useYn = "Y";

    /**
     * 연결 테스트 성공 여부
     */
    @Column(name = "TEST_SUCCESS_YN", length = 1)
    private String testSuccessYn;

    /**
     * 마지막 연결 테스트 시간
     */
    @Column(name = "LAST_TEST_TIME")
    private LocalDateTime lastTestTime;

    /**
     * 마지막 테스트 결과 메시지
     */
    @Column(name = "LAST_TEST_MESSAGE", length = 1000)
    private String lastTestMessage;

    /**
     * 기본 연결 여부 (시스템이 사용하는 기본 DataSource)
     */
    @Column(name = "IS_DEFAULT", length = 1)
    @Builder.Default
    private String isDefault = "N";

    /**
     * 등록일시
     */
    @CreationTimestamp
    @Column(name = "REG_DT", updatable = false)
    private LocalDateTime regDt;

    /**
     * 수정일시
     */
    @UpdateTimestamp
    @Column(name = "UPD_DT")
    private LocalDateTime updDt;

    /**
     * JDBC URL 자동 생성
     */
    public String buildJdbcUrl() {
        if (jdbcUrl != null && !jdbcUrl.isEmpty()) {
            return jdbcUrl;
        }

        switch (dbType.toUpperCase()) {
            case "POSTGRESQL":
                return String.format("jdbc:postgresql://%s:%d/%s", host, port, databaseName);
            case "ORACLE":
                // SID 방식
                return String.format("jdbc:oracle:thin:@%s:%d:%s", host, port, databaseName);
            case "ORACLE_SERVICE":
                // 서비스명 방식
                return String.format("jdbc:oracle:thin:@//%s:%d/%s", host, port, databaseName);
            case "MYSQL":
                return String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Seoul", host, port, databaseName);
            case "MSSQL":
                return String.format("jdbc:sqlserver://%s:%d;databaseName=%s", host, port, databaseName);
            case "H2":
                return String.format("jdbc:h2:tcp://%s:%d/%s", host, port, databaseName);
            case "H2_MEM":
                return String.format("jdbc:h2:mem:%s;DB_CLOSE_DELAY=-1", databaseName);
            default:
                throw new IllegalArgumentException("지원하지 않는 DB 유형: " + dbType);
        }
    }

    /**
     * JDBC 드라이버 클래스 자동 결정
     */
    public String resolveDriverClassName() {
        if (driverClassName != null && !driverClassName.isEmpty()) {
            return driverClassName;
        }

        switch (dbType.toUpperCase()) {
            case "POSTGRESQL":
                return "org.postgresql.Driver";
            case "ORACLE":
            case "ORACLE_SERVICE":
                return "oracle.jdbc.OracleDriver";
            case "MYSQL":
                return "com.mysql.cj.jdbc.Driver";
            case "MSSQL":
                return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            case "H2":
            case "H2_MEM":
                return "org.h2.Driver";
            default:
                throw new IllegalArgumentException("지원하지 않는 DB 유형: " + dbType);
        }
    }

    /**
     * 활성 상태인지 확인
     */
    public boolean isActive() {
        return "Y".equalsIgnoreCase(useYn);
    }

    /**
     * 테스트 성공 여부 확인
     */
    public boolean isTestSuccess() {
        return "Y".equalsIgnoreCase(testSuccessYn);
    }
}
