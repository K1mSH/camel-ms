package com.gims.camel.dto;

import com.gims.camel.entity.DbConnectionEntity;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DB 연결정보 DTO
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DbConnectionDto {

    private String connectionId;
    private String connectionName;
    private String connectionDesc;
    private String dbType;
    private String host;
    private Integer port;
    private String databaseName;
    private String schemaName;
    private String username;
    private String password;
    private String jdbcUrl;
    private String driverClassName;
    private String connectionProperties;
    private Integer minPoolSize;
    private Integer maxPoolSize;
    private Integer connectionTimeout;
    private Integer idleTimeout;
    private String useYn;
    private String testSuccessYn;
    private LocalDateTime lastTestTime;
    private String lastTestMessage;
    private String isDefault;
    private LocalDateTime regDt;
    private LocalDateTime updDt;

    /**
     * Entity -> DTO 변환
     */
    public static DbConnectionDto fromEntity(DbConnectionEntity entity) {
        return DbConnectionDto.builder()
                .connectionId(entity.getConnectionId())
                .connectionName(entity.getConnectionName())
                .connectionDesc(entity.getConnectionDesc())
                .dbType(entity.getDbType())
                .host(entity.getHost())
                .port(entity.getPort())
                .databaseName(entity.getDatabaseName())
                .schemaName(entity.getSchemaName())
                .username(entity.getUsername())
                .password("********")  // 비밀번호는 마스킹
                .jdbcUrl(entity.getJdbcUrl())
                .driverClassName(entity.getDriverClassName())
                .connectionProperties(entity.getConnectionProperties())
                .minPoolSize(entity.getMinPoolSize())
                .maxPoolSize(entity.getMaxPoolSize())
                .connectionTimeout(entity.getConnectionTimeout())
                .idleTimeout(entity.getIdleTimeout())
                .useYn(entity.getUseYn())
                .testSuccessYn(entity.getTestSuccessYn())
                .lastTestTime(entity.getLastTestTime())
                .lastTestMessage(entity.getLastTestMessage())
                .isDefault(entity.getIsDefault())
                .regDt(entity.getRegDt())
                .updDt(entity.getUpdDt())
                .build();
    }

    /**
     * Entity -> DTO 변환 (비밀번호 포함)
     */
    public static DbConnectionDto fromEntityWithPassword(DbConnectionEntity entity) {
        DbConnectionDto dto = fromEntity(entity);
        dto.setPassword(entity.getPassword());
        return dto;
    }

    /**
     * DTO -> Entity 변환
     */
    public DbConnectionEntity toEntity() {
        return DbConnectionEntity.builder()
                .connectionId(this.connectionId)
                .connectionName(this.connectionName)
                .connectionDesc(this.connectionDesc)
                .dbType(this.dbType)
                .host(this.host)
                .port(this.port)
                .databaseName(this.databaseName)
                .schemaName(this.schemaName)
                .username(this.username)
                .password(this.password)
                .jdbcUrl(this.jdbcUrl)
                .driverClassName(this.driverClassName)
                .connectionProperties(this.connectionProperties)
                .minPoolSize(this.minPoolSize != null ? this.minPoolSize : 1)
                .maxPoolSize(this.maxPoolSize != null ? this.maxPoolSize : 5)
                .connectionTimeout(this.connectionTimeout != null ? this.connectionTimeout : 30)
                .idleTimeout(this.idleTimeout != null ? this.idleTimeout : 600)
                .useYn(this.useYn != null ? this.useYn : "Y")
                .isDefault(this.isDefault != null ? this.isDefault : "N")
                .build();
    }

    /**
     * 활성 상태 확인
     */
    public boolean isActive() {
        return "Y".equalsIgnoreCase(this.useYn);
    }

    /**
     * 테스트 성공 여부
     */
    public boolean isTestSuccess() {
        return "Y".equalsIgnoreCase(this.testSuccessYn);
    }
}
