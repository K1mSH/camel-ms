package com.gims.camel.service;

import com.gims.camel.dto.ColumnMetadataDto;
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
import java.util.*;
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

    // ==================== SQL 실행 ====================

    /**
     * COUNT 쿼리 실행 (connectionId 기반)
     */
    public Long executeCount(String connectionId, String sql) {
        JdbcTemplate jdbcTemplate = getJdbcTemplate(connectionId);
        Long result = jdbcTemplate.queryForObject(sql, Long.class);
        return result != null ? result : 0L;
    }

    /**
     * 단일 컬럼 조회 쿼리 실행 (connectionId 기반)
     */
    public List<String> executeQuery(String connectionId, String sql, String columnName) {
        JdbcTemplate jdbcTemplate = getJdbcTemplate(connectionId);
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Object val = rs.getObject(columnName);
            return val != null ? val.toString() : null;
        });
    }

    /**
     * 테이블 레코드 건수 조회
     */
    public Long countTableRecords(String connectionId, String tableName) {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        return executeCount(connectionId, sql);
    }

    /**
     * 테이블에서 특정 컬럼의 ID 목록 조회
     */
    public List<String> getIdList(String connectionId, String tableName, String idColumn) {
        String sql = "SELECT " + idColumn + " FROM " + tableName;
        return executeQuery(connectionId, sql, idColumn);
    }

    /**
     * 테이블에서 기간 조건으로 ID 목록 조회 (REG_DT 또는 UPD_DT 기준)
     */
    public List<String> getIdListWithPeriod(String connectionId, String tableName, String idColumn,
                                             LocalDateTime startDt, LocalDateTime endDt, String dateColumn) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(idColumn).append(" FROM ").append(tableName);

        if (startDt != null || endDt != null) {
            sql.append(" WHERE 1=1");
            if (startDt != null) {
                sql.append(" AND ").append(dateColumn).append(" >= '").append(startDt).append("'");
            }
            if (endDt != null) {
                sql.append(" AND ").append(dateColumn).append(" <= '").append(endDt).append("'");
            }
        }

        return executeQuery(connectionId, sql.toString(), idColumn);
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

    // ==================== 테이블 컬럼 메타데이터 조회 ====================

    /**
     * 테이블의 컬럼 메타데이터 조회
     * @param connectionId DB 연결 ID
     * @param tableName 테이블명 (스키마.테이블명 또는 테이블명)
     * @return 컬럼 메타데이터 목록
     */
    public List<ColumnMetadataDto> getTableColumns(String connectionId, String tableName) {
        DbConnectionEntity connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new RuntimeException("DB 연결정보를 찾을 수 없습니다: " + connectionId));

        String dbType = connection.getDbType().toUpperCase();
        String schemaName = connection.getSchemaName();

        // 테이블명에 스키마가 포함되어 있으면 분리
        String actualSchema = schemaName;
        String actualTable = tableName;
        if (tableName.contains(".")) {
            String[] parts = tableName.split("\\.", 2);
            actualSchema = parts[0];
            actualTable = parts[1];
        }

        log.debug("컬럼 메타데이터 조회: connectionId={}, schema={}, table={}, dbType={}",
                connectionId, actualSchema, actualTable, dbType);

        JdbcTemplate jdbcTemplate = getJdbcTemplate(connectionId);
        List<ColumnMetadataDto> columns;

        switch (dbType) {
            case "ORACLE":
            case "ORACLE_SERVICE":
                columns = getOracleColumns(jdbcTemplate, actualSchema, actualTable);
                break;
            case "POSTGRESQL":
                columns = getPostgresColumns(jdbcTemplate, actualSchema, actualTable);
                break;
            case "MYSQL":
            case "MARIADB":
                columns = getMysqlColumns(jdbcTemplate, actualSchema, actualTable);
                break;
            case "MSSQL":
                columns = getMssqlColumns(jdbcTemplate, actualSchema, actualTable);
                break;
            default:
                columns = getGenericColumns(jdbcTemplate, actualSchema, actualTable);
        }

        // PK 정보 조회 및 설정
        Set<String> pkColumns = getPrimaryKeyColumns(jdbcTemplate, dbType, actualSchema, actualTable);
        for (ColumnMetadataDto col : columns) {
            col.setPrimaryKey(pkColumns.contains(col.getColumnName().toUpperCase()));
            col.normalizeType();
            col.detectAutoGenerated();
        }

        log.info("컬럼 메타데이터 조회 완료: table={}, columns={}", tableName, columns.size());
        return columns;
    }

    /**
     * Oracle 컬럼 메타데이터 조회
     */
    private List<ColumnMetadataDto> getOracleColumns(JdbcTemplate jdbcTemplate, String schema, String tableName) {
        String sql = "SELECT c.COLUMN_NAME, c.DATA_TYPE, c.DATA_LENGTH, c.DATA_SCALE, " +
                "c.NULLABLE, c.COLUMN_ID, c.DATA_DEFAULT, " +
                "cm.COMMENTS " +
                "FROM ALL_TAB_COLUMNS c " +
                "LEFT JOIN ALL_COL_COMMENTS cm ON c.OWNER = cm.OWNER " +
                "AND c.TABLE_NAME = cm.TABLE_NAME AND c.COLUMN_NAME = cm.COLUMN_NAME " +
                "WHERE c.TABLE_NAME = ? ";

        List<Object> params = new ArrayList<>();
        params.add(tableName.toUpperCase());

        if (schema != null && !schema.isEmpty()) {
            sql += "AND c.OWNER = ? ";
            params.add(schema.toUpperCase());
        }
        sql += "ORDER BY c.COLUMN_ID";

        return jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> ColumnMetadataDto.builder()
                .columnName(rs.getString("COLUMN_NAME"))
                .dataType(rs.getString("DATA_TYPE"))
                .columnLength(rs.getInt("DATA_LENGTH"))
                .columnScale(rs.getInt("DATA_SCALE"))
                .nullable("Y".equals(rs.getString("NULLABLE")))
                .ordinalPosition(rs.getInt("COLUMN_ID"))
                .defaultValue(rs.getString("DATA_DEFAULT"))
                .columnComment(rs.getString("COMMENTS"))
                .build());
    }

    /**
     * PostgreSQL 컬럼 메타데이터 조회
     */
    private List<ColumnMetadataDto> getPostgresColumns(JdbcTemplate jdbcTemplate, String schema, String tableName) {
        String actualSchema = (schema != null && !schema.isEmpty()) ? schema : "public";

        String sql = "SELECT c.column_name, c.data_type, c.character_maximum_length, c.numeric_scale, " +
                "c.is_nullable, c.ordinal_position, c.column_default, " +
                "pg_catalog.col_description(format('%s.%s', c.table_schema, c.table_name)::regclass::oid, c.ordinal_position) as column_comment " +
                "FROM information_schema.columns c " +
                "WHERE c.table_name = ? AND c.table_schema = ? " +
                "ORDER BY c.ordinal_position";

        return jdbcTemplate.query(sql, new Object[]{tableName.toLowerCase(), actualSchema.toLowerCase()}, (rs, rowNum) -> ColumnMetadataDto.builder()
                .columnName(rs.getString("column_name"))
                .dataType(rs.getString("data_type"))
                .columnLength(rs.getObject("character_maximum_length") != null ? rs.getInt("character_maximum_length") : null)
                .columnScale(rs.getObject("numeric_scale") != null ? rs.getInt("numeric_scale") : null)
                .nullable("YES".equals(rs.getString("is_nullable")))
                .ordinalPosition(rs.getInt("ordinal_position"))
                .defaultValue(rs.getString("column_default"))
                .columnComment(rs.getString("column_comment"))
                .build());
    }

    /**
     * MySQL/MariaDB 컬럼 메타데이터 조회
     */
    private List<ColumnMetadataDto> getMysqlColumns(JdbcTemplate jdbcTemplate, String schema, String tableName) {
        String sql = "SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, NUMERIC_SCALE, " +
                "IS_NULLABLE, ORDINAL_POSITION, COLUMN_DEFAULT, COLUMN_COMMENT " +
                "FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_NAME = ? ";

        List<Object> params = new ArrayList<>();
        params.add(tableName);

        if (schema != null && !schema.isEmpty()) {
            sql += "AND TABLE_SCHEMA = ? ";
            params.add(schema);
        }
        sql += "ORDER BY ORDINAL_POSITION";

        return jdbcTemplate.query(sql, params.toArray(), (rs, rowNum) -> ColumnMetadataDto.builder()
                .columnName(rs.getString("COLUMN_NAME"))
                .dataType(rs.getString("DATA_TYPE"))
                .columnLength(rs.getObject("CHARACTER_MAXIMUM_LENGTH") != null ? rs.getInt("CHARACTER_MAXIMUM_LENGTH") : null)
                .columnScale(rs.getObject("NUMERIC_SCALE") != null ? rs.getInt("NUMERIC_SCALE") : null)
                .nullable("YES".equals(rs.getString("IS_NULLABLE")))
                .ordinalPosition(rs.getInt("ORDINAL_POSITION"))
                .defaultValue(rs.getString("COLUMN_DEFAULT"))
                .columnComment(rs.getString("COLUMN_COMMENT"))
                .build());
    }

    /**
     * MSSQL 컬럼 메타데이터 조회
     */
    private List<ColumnMetadataDto> getMssqlColumns(JdbcTemplate jdbcTemplate, String schema, String tableName) {
        String actualSchema = (schema != null && !schema.isEmpty()) ? schema : "dbo";

        String sql = "SELECT c.COLUMN_NAME, c.DATA_TYPE, c.CHARACTER_MAXIMUM_LENGTH, c.NUMERIC_SCALE, " +
                "c.IS_NULLABLE, c.ORDINAL_POSITION, c.COLUMN_DEFAULT, " +
                "ep.value as COLUMN_COMMENT " +
                "FROM INFORMATION_SCHEMA.COLUMNS c " +
                "LEFT JOIN sys.extended_properties ep ON " +
                "ep.major_id = OBJECT_ID(c.TABLE_SCHEMA + '.' + c.TABLE_NAME) " +
                "AND ep.minor_id = c.ORDINAL_POSITION AND ep.name = 'MS_Description' " +
                "WHERE c.TABLE_NAME = ? AND c.TABLE_SCHEMA = ? " +
                "ORDER BY c.ORDINAL_POSITION";

        return jdbcTemplate.query(sql, new Object[]{tableName, actualSchema}, (rs, rowNum) -> ColumnMetadataDto.builder()
                .columnName(rs.getString("COLUMN_NAME"))
                .dataType(rs.getString("DATA_TYPE"))
                .columnLength(rs.getObject("CHARACTER_MAXIMUM_LENGTH") != null ? rs.getInt("CHARACTER_MAXIMUM_LENGTH") : null)
                .columnScale(rs.getObject("NUMERIC_SCALE") != null ? rs.getInt("NUMERIC_SCALE") : null)
                .nullable("YES".equals(rs.getString("IS_NULLABLE")))
                .ordinalPosition(rs.getInt("ORDINAL_POSITION"))
                .defaultValue(rs.getString("COLUMN_DEFAULT"))
                .columnComment(rs.getString("COLUMN_COMMENT") != null ? rs.getString("COLUMN_COMMENT").toString() : null)
                .build());
    }

    /**
     * 일반 JDBC 메타데이터로 컬럼 조회 (fallback)
     */
    private List<ColumnMetadataDto> getGenericColumns(JdbcTemplate jdbcTemplate, String schema, String tableName) {
        List<ColumnMetadataDto> columns = new ArrayList<>();

        try (Connection conn = jdbcTemplate.getDataSource().getConnection()) {
            var metaData = conn.getMetaData();
            var rs = metaData.getColumns(null, schema, tableName, null);

            int position = 0;
            while (rs.next()) {
                columns.add(ColumnMetadataDto.builder()
                        .columnName(rs.getString("COLUMN_NAME"))
                        .dataType(rs.getString("TYPE_NAME"))
                        .columnLength(rs.getInt("COLUMN_SIZE"))
                        .columnScale(rs.getInt("DECIMAL_DIGITS"))
                        .nullable(rs.getInt("NULLABLE") == 1)
                        .ordinalPosition(++position)
                        .defaultValue(rs.getString("COLUMN_DEF"))
                        .columnComment(rs.getString("REMARKS"))
                        .build());
            }
        } catch (SQLException e) {
            log.error("일반 컬럼 메타데이터 조회 실패: {}", e.getMessage());
            throw new RuntimeException("컬럼 메타데이터 조회 실패: " + e.getMessage(), e);
        }

        return columns;
    }

    /**
     * Primary Key 컬럼 조회
     */
    private Set<String> getPrimaryKeyColumns(JdbcTemplate jdbcTemplate, String dbType, String schema, String tableName) {
        Set<String> pkColumns = new HashSet<>();

        try {
            String sql;
            List<Object> params = new ArrayList<>();

            switch (dbType) {
                case "ORACLE":
                case "ORACLE_SERVICE":
                    sql = "SELECT cols.column_name FROM all_constraints cons, all_cons_columns cols " +
                            "WHERE cons.constraint_type = 'P' AND cons.constraint_name = cols.constraint_name " +
                            "AND cons.owner = cols.owner AND cols.table_name = ?";
                    params.add(tableName.toUpperCase());
                    if (schema != null && !schema.isEmpty()) {
                        sql += " AND cols.owner = ?";
                        params.add(schema.toUpperCase());
                    }
                    break;

                case "POSTGRESQL":
                    sql = "SELECT a.attname as column_name FROM pg_index i " +
                            "JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY(i.indkey) " +
                            "WHERE i.indrelid = ?::regclass AND i.indisprimary";
                    String fullName = (schema != null && !schema.isEmpty()) ?
                            schema + "." + tableName : tableName;
                    params.add(fullName);
                    break;

                case "MYSQL":
                case "MARIADB":
                    sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE " +
                            "WHERE TABLE_NAME = ? AND CONSTRAINT_NAME = 'PRIMARY'";
                    params.add(tableName);
                    if (schema != null && !schema.isEmpty()) {
                        sql += " AND TABLE_SCHEMA = ?";
                        params.add(schema);
                    }
                    break;

                case "MSSQL":
                    sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE " +
                            "WHERE TABLE_NAME = ? AND CONSTRAINT_NAME LIKE 'PK_%'";
                    params.add(tableName);
                    if (schema != null && !schema.isEmpty()) {
                        sql += " AND TABLE_SCHEMA = ?";
                        params.add(schema);
                    }
                    break;

                default:
                    return pkColumns;
            }

            List<String> result = jdbcTemplate.queryForList(sql, params.toArray(), String.class);
            result.forEach(col -> pkColumns.add(col.toUpperCase()));

        } catch (Exception e) {
            log.warn("PK 컬럼 조회 실패: {}", e.getMessage());
        }

        return pkColumns;
    }

    /**
     * 테이블 목록 조회
     */
    public List<String> getTableList(String connectionId) {
        DbConnectionEntity connection = connectionRepository.findById(connectionId)
                .orElseThrow(() -> new RuntimeException("DB 연결정보를 찾을 수 없습니다: " + connectionId));

        String dbType = connection.getDbType().toUpperCase();
        String schema = connection.getSchemaName();
        JdbcTemplate jdbcTemplate = getJdbcTemplate(connectionId);

        String sql;
        List<Object> params = new ArrayList<>();

        switch (dbType) {
            case "ORACLE":
            case "ORACLE_SERVICE":
                sql = "SELECT TABLE_NAME FROM ALL_TABLES WHERE 1=1";
                if (schema != null && !schema.isEmpty()) {
                    sql += " AND OWNER = ?";
                    params.add(schema.toUpperCase());
                }
                sql += " ORDER BY TABLE_NAME";
                break;

            case "POSTGRESQL":
                sql = "SELECT table_name FROM information_schema.tables " +
                        "WHERE table_type = 'BASE TABLE' AND table_schema = ?";
                params.add(schema != null && !schema.isEmpty() ? schema : "public");
                sql += " ORDER BY table_name";
                break;

            case "MYSQL":
            case "MARIADB":
                sql = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE'";
                if (schema != null && !schema.isEmpty()) {
                    sql += " AND TABLE_SCHEMA = ?";
                    params.add(schema);
                }
                sql += " ORDER BY TABLE_NAME";
                break;

            case "MSSQL":
                sql = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE'";
                if (schema != null && !schema.isEmpty()) {
                    sql += " AND TABLE_SCHEMA = ?";
                    params.add(schema);
                }
                sql += " ORDER BY TABLE_NAME";
                break;

            default:
                return new ArrayList<>();
        }

        return jdbcTemplate.queryForList(sql, params.toArray(), String.class);
    }
}
