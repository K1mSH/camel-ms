package com.gims.camel.service;

import com.gims.camel.dto.DbConnectionDto;
import com.gims.camel.entity.DbConnectionEntity;
import com.gims.camel.repository.DbConnectionRepository;
import com.gims.camel.util.EncryptionUtil;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PreDestroy;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 동적 DataSource 관리 서비스
 * DB 연결정보를 테이블에서 읽어 동적으로 DataSource 생성 및 관리
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicDataSourceService {

    private final DbConnectionRepository connectionRepository;
    private final EncryptionUtil encryptionUtil;

    /**
     * 캐싱된 DataSource 맵 (connectionId -> HikariDataSource)
     */
    private final Map<String, HikariDataSource> dataSourceCache = new ConcurrentHashMap<>();

    /**
     * 캐싱된 JdbcTemplate 맵 (connectionId -> JdbcTemplate)
     */
    private final Map<String, JdbcTemplate> jdbcTemplateCache = new ConcurrentHashMap<>();

    // ==================== 연결정보 CRUD ====================

    /**
     * 모든 연결정보 조회
     */
    @Transactional(readOnly = true)
    public List<DbConnectionDto> getAllConnections() {
        return connectionRepository.findAll().stream()
                .map(DbConnectionDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 활성 연결정보 조회
     */
    @Transactional(readOnly = true)
    public List<DbConnectionDto> getActiveConnections() {
        return connectionRepository.findActiveConnections().stream()
                .map(DbConnectionDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 연결정보 단건 조회
     */
    @Transactional(readOnly = true)
    public Optional<DbConnectionDto> getConnection(String connectionId) {
        return connectionRepository.findById(connectionId)
                .map(DbConnectionDto::fromEntity);
    }

    /**
     * 연결정보 저장 (비밀번호 암호화)
     */
    @Transactional
    public DbConnectionDto saveConnection(DbConnectionDto dto) {
        // 기존 연결이 있으면 DataSource 캐시 제거
        if (dto.getConnectionId() != null) {
            closeDataSource(dto.getConnectionId());
        }

        DbConnectionEntity entity = dto.toEntity();

        // 비밀번호 처리
        if ("********".equals(dto.getPassword()) && dto.getConnectionId() != null) {
            // 마스킹된 경우 기존 암호화된 비밀번호 유지
            connectionRepository.findById(dto.getConnectionId())
                    .ifPresent(existing -> entity.setPassword(existing.getPassword()));
        } else if (dto.getPassword() != null && !dto.getPassword().isEmpty()) {
            // 새 비밀번호는 암호화하여 저장
            String encryptedPassword = encryptionUtil.encrypt(dto.getPassword());
            entity.setPassword(encryptedPassword);
            log.debug("비밀번호 암호화 완료: connectionId={}", dto.getConnectionId());
        }

        DbConnectionEntity saved = connectionRepository.save(entity);
        log.info("DB 연결정보 저장: connectionId={}, dbType={}", saved.getConnectionId(), saved.getDbType());
        return DbConnectionDto.fromEntity(saved);
    }

    /**
     * 연결정보 삭제
     */
    @Transactional
    public void deleteConnection(String connectionId) {
        closeDataSource(connectionId);
        connectionRepository.deleteById(connectionId);
        log.info("DB 연결정보 삭제: connectionId={}", connectionId);
    }

    /**
     * 연결 활성화/비활성화
     */
    @Transactional
    public void toggleConnection(String connectionId, boolean activate) {
        if (activate) {
            connectionRepository.activateConnection(connectionId);
            log.info("DB 연결 활성화: connectionId={}", connectionId);
        } else {
            closeDataSource(connectionId);
            connectionRepository.deactivateConnection(connectionId);
            log.info("DB 연결 비활성화: connectionId={}", connectionId);
        }
    }

    // ==================== DataSource 관리 ====================

    /**
     * 연결 ID로 JdbcTemplate 획득
     */
    public JdbcTemplate getJdbcTemplate(String connectionId) {
        return jdbcTemplateCache.computeIfAbsent(connectionId, this::createJdbcTemplate);
    }

    /**
     * 연결 ID로 DataSource 획득
     */
    public HikariDataSource getDataSource(String connectionId) {
        return dataSourceCache.computeIfAbsent(connectionId, this::createDataSource);
    }

    /**
     * JdbcTemplate 생성
     */
    private JdbcTemplate createJdbcTemplate(String connectionId) {
        HikariDataSource dataSource = getDataSource(connectionId);
        return new JdbcTemplate(dataSource);
    }

    /**
     * DataSource 생성 (비밀번호 복호화)
     */
    private HikariDataSource createDataSource(String connectionId) {
        DbConnectionEntity connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new RuntimeException("DB 연결정보를 찾을 수 없습니다: " + connectionId));

        if (!connection.isActive()) {
            throw new RuntimeException("비활성화된 DB 연결입니다: " + connectionId);
        }

        log.info("DataSource 생성: connectionId={}, dbType={}, host={}:{}",
                connectionId, connection.getDbType(), connection.getHost(), connection.getPort());

        // 비밀번호 복호화
        String decryptedPassword = decryptPassword(connection.getPassword());

        HikariConfig config = new HikariConfig();
        config.setPoolName("HikariPool-" + connectionId);
        config.setJdbcUrl(connection.buildJdbcUrl());
        config.setDriverClassName(connection.resolveDriverClassName());
        config.setUsername(connection.getUsername());
        config.setPassword(decryptedPassword);

        // 풀 설정
        config.setMinimumIdle(connection.getMinPoolSize() != null ? connection.getMinPoolSize() : 1);
        config.setMaximumPoolSize(connection.getMaxPoolSize() != null ? connection.getMaxPoolSize() : 5);
        config.setConnectionTimeout(connection.getConnectionTimeout() != null ?
                connection.getConnectionTimeout() * 1000L : 30000L);
        config.setIdleTimeout(connection.getIdleTimeout() != null ?
                connection.getIdleTimeout() * 1000L : 600000L);
        config.setMaxLifetime(1800000L); // 30분

        // 스키마 설정 (있는 경우)
        if (connection.getSchemaName() != null && !connection.getSchemaName().isEmpty()) {
            config.setSchema(connection.getSchemaName());
        }

        // 연결 검증
        config.setConnectionTestQuery(getValidationQuery(connection.getDbType()));

        return new HikariDataSource(config);
    }

    /**
     * DB 유형별 연결 검증 쿼리
     */
    private String getValidationQuery(String dbType) {
        switch (dbType.toUpperCase()) {
            case "ORACLE":
            case "ORACLE_SERVICE":
                return "SELECT 1 FROM DUAL";
            case "MSSQL":
                return "SELECT 1";
            default:
                return "SELECT 1";
        }
    }

    /**
     * DataSource 닫기
     */
    public void closeDataSource(String connectionId) {
        jdbcTemplateCache.remove(connectionId);
        HikariDataSource dataSource = dataSourceCache.remove(connectionId);
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("DataSource 닫음: connectionId={}", connectionId);
        }
    }

    /**
     * 모든 DataSource 닫기
     */
    @PreDestroy
    public void closeAllDataSources() {
        log.info("모든 DataSource 닫기 시작");
        dataSourceCache.forEach((id, ds) -> {
            if (ds != null && !ds.isClosed()) {
                ds.close();
                log.info("DataSource 닫음: connectionId={}", id);
            }
        });
        dataSourceCache.clear();
        jdbcTemplateCache.clear();
        log.info("모든 DataSource 닫기 완료");
    }

    /**
     * DataSource 캐시 갱신 (연결정보 변경 시)
     */
    public void refreshDataSource(String connectionId) {
        closeDataSource(connectionId);
        // 다음 요청 시 자동 재생성
        log.info("DataSource 캐시 갱신 예약: connectionId={}", connectionId);
    }

    // ==================== 연결 테스트 ====================

    /**
     * 연결 테스트 (저장된 연결정보 기반)
     */
    @Transactional
    public DbConnectionDto testConnection(String connectionId) {
        DbConnectionEntity connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new RuntimeException("DB 연결정보를 찾을 수 없습니다: " + connectionId));

        return testConnectionInternal(connection, true);
    }

    /**
     * 연결 테스트 (DTO 기반 - 저장 전 테스트)
     */
    public DbConnectionDto testConnectionWithDto(DbConnectionDto dto) {
        DbConnectionEntity entity = dto.toEntity();
        return testConnectionInternal(entity, false);
    }

    /**
     * 연결 테스트 내부 로직 (비밀번호 복호화)
     */
    private DbConnectionDto testConnectionInternal(DbConnectionEntity connection, boolean updateDb) {
        String connectionId = connection.getConnectionId();
        LocalDateTime testTime = LocalDateTime.now();
        String success;
        String message;

        HikariDataSource testDs = null;
        Connection conn = null;

        try {
            // 비밀번호 복호화 (저장된 연결정보인 경우에만)
            String passwordToUse = updateDb ? decryptPassword(connection.getPassword()) : connection.getPassword();

            // 테스트용 DataSource 생성
            HikariConfig config = new HikariConfig();
            config.setPoolName("TestPool-" + connectionId);
            config.setJdbcUrl(connection.buildJdbcUrl());
            config.setDriverClassName(connection.resolveDriverClassName());
            config.setUsername(connection.getUsername());
            config.setPassword(passwordToUse);
            config.setMaximumPoolSize(1);
            config.setConnectionTimeout(10000L); // 10초 타임아웃

            testDs = new HikariDataSource(config);
            conn = testDs.getConnection();

            // 간단한 쿼리 실행
            String validationQuery = getValidationQuery(connection.getDbType());
            conn.createStatement().execute(validationQuery);

            success = "Y";
            message = "연결 성공";
            log.info("DB 연결 테스트 성공: connectionId={}, host={}:{}",
                    connectionId, connection.getHost(), connection.getPort());

        } catch (Exception e) {
            success = "N";
            message = "연결 실패: " + e.getMessage();
            log.error("DB 연결 테스트 실패: connectionId={}, error={}", connectionId, e.getMessage());

        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {}
            }
            if (testDs != null && !testDs.isClosed()) {
                testDs.close();
            }
        }

        // DB 업데이트 (저장된 연결인 경우)
        if (updateDb && connectionId != null) {
            connectionRepository.updateTestResult(connectionId, success, testTime, message);

            // 캐시된 DataSource가 있으면 갱신
            if ("Y".equals(success)) {
                refreshDataSource(connectionId);
            }
        }

        // 결과 DTO 반환
        DbConnectionDto result = DbConnectionDto.fromEntity(connection);
        result.setTestSuccessYn(success);
        result.setLastTestTime(testTime);
        result.setLastTestMessage(message);
        return result;
    }

    // ==================== 상태 조회 ====================

    /**
     * 캐시된 DataSource 목록 조회
     */
    public List<String> getCachedConnectionIds() {
        return List.copyOf(dataSourceCache.keySet());
    }

    /**
     * DataSource 상태 조회
     */
    public Map<String, Object> getDataSourceStatus(String connectionId) {
        Map<String, Object> status = new ConcurrentHashMap<>();
        status.put("connectionId", connectionId);
        status.put("cached", dataSourceCache.containsKey(connectionId));

        HikariDataSource ds = dataSourceCache.get(connectionId);
        if (ds != null && !ds.isClosed()) {
            status.put("active", true);
            status.put("poolName", ds.getPoolName());
            status.put("activeConnections", ds.getHikariPoolMXBean().getActiveConnections());
            status.put("idleConnections", ds.getHikariPoolMXBean().getIdleConnections());
            status.put("totalConnections", ds.getHikariPoolMXBean().getTotalConnections());
            status.put("threadsAwaitingConnection", ds.getHikariPoolMXBean().getThreadsAwaitingConnection());
        } else {
            status.put("active", false);
        }

        return status;
    }

    // ==================== 비밀번호 암호화/복호화 ====================

    /**
     * 비밀번호 복호화 (암호화된 경우에만)
     */
    private String decryptPassword(String password) {
        if (password == null || password.isEmpty()) {
            return password;
        }

        // 이미 암호화된 비밀번호인지 확인
        if (encryptionUtil.isEncrypted(password)) {
            try {
                return encryptionUtil.decrypt(password);
            } catch (Exception e) {
                log.warn("비밀번호 복호화 실패, 원본 사용: {}", e.getMessage());
                return password;
            }
        }
        return password;
    }

    /**
     * 기존 평문 비밀번호를 암호화로 마이그레이션
     */
    @Transactional
    public int migratePasswordsToEncrypted() {
        List<DbConnectionEntity> connections = connectionRepository.findAll();
        int migrated = 0;

        for (DbConnectionEntity conn : connections) {
            String password = conn.getPassword();
            if (password != null && !password.isEmpty() && !encryptionUtil.isEncrypted(password)) {
                String encrypted = encryptionUtil.encrypt(password);
                conn.setPassword(encrypted);
                connectionRepository.save(conn);
                log.info("비밀번호 암호화 마이그레이션: connectionId={}", conn.getConnectionId());
                migrated++;
            }
        }

        log.info("비밀번호 마이그레이션 완료: {} 건", migrated);
        return migrated;
    }

    // ==================== 기본 DataSource 관리 ====================

    /**
     * 기본 DataSource 연결정보 조회
     */
    @Transactional(readOnly = true)
    public Optional<DbConnectionDto> getDefaultConnection() {
        return connectionRepository.findDefaultConnection()
                .map(DbConnectionDto::fromEntity);
    }

    /**
     * 기본 DataSource 연결정보 저장
     */
    @Transactional
    public DbConnectionDto saveDefaultConnection(DbConnectionDto dto) {
        // 기존 기본 연결 해제
        connectionRepository.clearDefaultConnection();

        // 새 기본 연결 설정
        dto.setIsDefault("Y");
        return saveConnection(dto);
    }
}
