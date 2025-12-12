package com.gims.camel.config;

import com.gims.camel.entity.ColumnMappingEntity;
import com.gims.camel.entity.DbConnectionEntity;
import com.gims.camel.entity.DbProcedureEntity;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.entity.TestCounterEntity;
import com.gims.camel.repository.ColumnMappingRepository;
import com.gims.camel.repository.DbConnectionRepository;
import com.gims.camel.repository.DbProcedureRepository;
import com.gims.camel.repository.SyncModuleRepository;
import com.gims.camel.repository.TestCounterRepository;
import com.gims.camel.service.DynamicDataSourceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 초기 데이터 설정
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final SyncModuleRepository moduleRepository;
    private final ColumnMappingRepository columnMappingRepository;
    private final DbProcedureRepository procedureRepository;
    private final TestCounterRepository testCounterRepository;
    private final DbConnectionRepository connectionRepository;
    private final DynamicDataSourceService dynamicDataSourceService;

    @Value("${spring.datasource.url:}")
    private String datasourceUrl;

    @Value("${spring.datasource.username:}")
    private String datasourceUsername;

    @Value("${spring.datasource.password:}")
    private String datasourcePassword;

    @Value("${spring.datasource.driverClassName:}")
    private String datasourceDriverClassName;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("초기 데이터 설정 시작");

        // 1. 기본 DB 연결정보 초기화 (application.properties의 정보를 DB에 저장)
        initializeDefaultConnection();

        // 2. 기존 평문 비밀번호 암호화 마이그레이션
        migrateExistingPasswords();

        // 기존 데이터가 없을 경우에만 샘플 데이터 추가
        if (moduleRepository.count() == 0) {
            SyncModuleEntity sampleModule = SyncModuleEntity.builder()
                .moduleId("sampleDbSync")
                .moduleName("샘플 DB 동기화 모듈")
                .moduleDesc("테스트용 샘플 모듈")
                .moduleType("EXTERNAL")
                .moduleUrl("http://localhost:8090")
                .scheduleCron("0/30 * * * * *")  // 30초마다 실행
                .useYn("Y")
                .managerName("시스템관리자")
                .managerEmail("admin@example.com")
                .timeoutMinutes(60)
                .build();

            moduleRepository.save(sampleModule);
            log.info("샘플 모듈 데이터 추가 완료: {}", sampleModule.getModuleId());

            // 초기 컬럼 매핑 데이터 추가
            initializeColumnMappings(sampleModule.getModuleId());
        } else {
            log.info("기존 모듈 데이터 존재: {} 개", moduleRepository.count());
        }

        // 테스트용 카운터 데이터 초기화
        initializeTestCounter();

        // 테스트용 프로시저 데이터 초기화
        initializeTestProcedures();

        log.info("초기 데이터 설정 완료");
    }

    /**
     * 초기 컬럼 매핑 데이터 생성
     */
    private void initializeColumnMappings(String moduleId) {
        // 기본 1:1 매핑 (value1 -> target_value1, value2 -> target_value2, value3 -> target_value3)
        ColumnMappingEntity mapping1 = ColumnMappingEntity.builder()
                .moduleId(moduleId)
                .sourceTable("source_data")
                .sourceColumn("value1")
                .targetTable("target_data")
                .targetColumn("target_value1")
                .build();

        ColumnMappingEntity mapping2 = ColumnMappingEntity.builder()
                .moduleId(moduleId)
                .sourceTable("source_data")
                .sourceColumn("value2")
                .targetTable("target_data")
                .targetColumn("target_value2")
                .build();

        ColumnMappingEntity mapping3 = ColumnMappingEntity.builder()
                .moduleId(moduleId)
                .sourceTable("source_data")
                .sourceColumn("value3")
                .targetTable("target_data")
                .targetColumn("target_value3")
                .build();

        columnMappingRepository.saveAll(Arrays.asList(mapping1, mapping2, mapping3));
        log.info("초기 컬럼 매핑 데이터 추가 완료: 3건");
    }

    /**
     * 테스트용 카운터 데이터 초기화
     */
    private void initializeTestCounter() {
        if (testCounterRepository.count() == 0) {
            TestCounterEntity counter = TestCounterEntity.builder()
                    .counterId("TEST_COUNTER_01")
                    .counterName("테스트 카운터")
                    .counterValue(0)
                    .lastUpdatedBy("SYSTEM")
                    .build();

            testCounterRepository.save(counter);
            log.info("테스트 카운터 데이터 추가 완료: {}", counter.getCounterId());
        } else {
            log.info("기존 테스트 카운터 데이터 존재: {} 개", testCounterRepository.count());
        }
    }

    /**
     * 테스트용 프로시저 데이터 초기화
     */
    private void initializeTestProcedures() {
        if (procedureRepository.count() == 0) {
            // 1. PL/pgSQL 블록을 사용한 카운터 증가 프로시저 (10초마다 실행)
            // DECLARE, BEGIN, END 등 실제 프로시저 문법 사용
            String counterIncrementSql = """
                DO $$
                DECLARE
                    v_counter_id VARCHAR(50) := 'TEST_COUNTER_01';
                    v_current_value INT;
                    v_new_value INT;
                    v_increment INT := 1;
                BEGIN
                    -- 현재 값 조회
                    SELECT counter_value INTO v_current_value
                    FROM test_counter_tb
                    WHERE counter_id = v_counter_id;

                    -- 새 값 계산
                    v_new_value := COALESCE(v_current_value, 0) + v_increment;

                    -- 업데이트 실행
                    UPDATE test_counter_tb
                    SET counter_value = v_new_value,
                        last_updated_by = 'PLPGSQL_BLOCK',
                        upd_dt = NOW()
                    WHERE counter_id = v_counter_id;

                    -- 로깅 (RAISE NOTICE)
                    RAISE NOTICE 'Counter % updated: % -> %', v_counter_id, v_current_value, v_new_value;
                END;
                $$;
                """;

            DbProcedureEntity counterIncrement = DbProcedureEntity.builder()
                    .procedureId("PROC_COUNTER_INCREMENT")
                    .procedureName("카운터 증가 (PL/pgSQL 블록)")
                    .procedureDesc("PL/pgSQL DECLARE-BEGIN-END 블록을 사용하여 카운터를 1씩 증가 (10초마다 실행)")
                    .sqlQuery(counterIncrementSql)
                    .queryType("BLOCK")  // PL/pgSQL 익명 블록 타입
                    .scheduleCron("0/10 * * * * ?")  // 10초마다 실행
                    .useYn("Y")
                    .managerName("테스트관리자")
                    .managerEmail("test@example.com")
                    .timeoutSeconds(60)
                    .execPriority(1)
                    .build();

            // 2. 조건부 로직이 포함된 PL/pgSQL 프로시저 (수동 실행)
            // IF-ELSE, LOOP 등 복잡한 로직 포함
            String conditionalProcSql = """
                DO $$
                DECLARE
                    v_counter_id VARCHAR(50) := 'TEST_COUNTER_01';
                    v_current_value INT;
                    v_threshold INT := 100;
                    v_reset_value INT := 0;
                    v_action VARCHAR(20);
                BEGIN
                    -- 현재 값 조회
                    SELECT counter_value INTO v_current_value
                    FROM test_counter_tb
                    WHERE counter_id = v_counter_id;

                    -- 조건부 처리
                    IF v_current_value >= v_threshold THEN
                        -- 임계값 초과시 리셋
                        UPDATE test_counter_tb
                        SET counter_value = v_reset_value,
                            last_updated_by = 'AUTO_RESET',
                            upd_dt = NOW()
                        WHERE counter_id = v_counter_id;
                        v_action := 'RESET';

                        RAISE NOTICE 'Counter reset: % (threshold: %)', v_current_value, v_threshold;
                    ELSIF v_current_value >= 50 THEN
                        -- 50 이상이면 경고 로그
                        v_action := 'WARNING';
                        RAISE WARNING 'Counter approaching threshold: % / %', v_current_value, v_threshold;
                    ELSE
                        v_action := 'NORMAL';
                        RAISE NOTICE 'Counter is normal: %', v_current_value;
                    END IF;
                END;
                $$;
                """;

            DbProcedureEntity conditionalProc = DbProcedureEntity.builder()
                    .procedureId("PROC_CONDITIONAL_CHECK")
                    .procedureName("조건부 카운터 체크 (PL/pgSQL)")
                    .procedureDesc("IF-ELSE 조건문을 사용하여 카운터 값 체크 및 임계값 초과시 자동 리셋 (수동 실행)")
                    .sqlQuery(conditionalProcSql)
                    .queryType("BLOCK")
                    .scheduleCron(null)  // 수동 실행만
                    .useYn("Y")
                    .managerName("테스트관리자")
                    .managerEmail("test@example.com")
                    .timeoutSeconds(30)
                    .execPriority(2)
                    .build();

            // 3. 반복문(LOOP)이 포함된 PL/pgSQL 프로시저 (수동 실행)
            String loopProcSql = """
                DO $$
                DECLARE
                    v_counter_id VARCHAR(50) := 'TEST_COUNTER_01';
                    v_loop_count INT := 5;
                    v_current_value INT;
                    i INT;
                BEGIN
                    -- 현재 값 조회
                    SELECT counter_value INTO v_current_value
                    FROM test_counter_tb
                    WHERE counter_id = v_counter_id;

                    RAISE NOTICE 'Starting loop increment. Current value: %', v_current_value;

                    -- FOR 루프로 5회 증가
                    FOR i IN 1..v_loop_count LOOP
                        v_current_value := v_current_value + 1;

                        UPDATE test_counter_tb
                        SET counter_value = v_current_value,
                            last_updated_by = 'LOOP_INCREMENT',
                            upd_dt = NOW()
                        WHERE counter_id = v_counter_id;

                        RAISE NOTICE 'Loop iteration %: counter = %', i, v_current_value;
                    END LOOP;

                    RAISE NOTICE 'Loop completed. Final value: %', v_current_value;
                END;
                $$;
                """;

            DbProcedureEntity loopProc = DbProcedureEntity.builder()
                    .procedureId("PROC_LOOP_INCREMENT")
                    .procedureName("반복 카운터 증가 (FOR LOOP)")
                    .procedureDesc("FOR LOOP를 사용하여 카운터를 5회 연속 증가시키는 프로시저 (수동 실행)")
                    .sqlQuery(loopProcSql)
                    .queryType("BLOCK")
                    .scheduleCron(null)  // 수동 실행만
                    .useYn("Y")
                    .managerName("테스트관리자")
                    .managerEmail("test@example.com")
                    .timeoutSeconds(30)
                    .execPriority(3)
                    .build();

            // 4. 카운터 초기화 프로시저 (단순 UPDATE - 수동 실행)
            DbProcedureEntity counterReset = DbProcedureEntity.builder()
                    .procedureId("PROC_COUNTER_RESET")
                    .procedureName("카운터 초기화")
                    .procedureDesc("카운터 값을 0으로 초기화하는 프로시저 (수동 실행)")
                    .sqlQuery("UPDATE test_counter_tb SET counter_value = 0, last_updated_by = 'MANUAL_RESET', upd_dt = NOW() WHERE counter_id = 'TEST_COUNTER_01'")
                    .queryType("UPDATE")
                    .scheduleCron(null)  // 수동 실행만
                    .useYn("Y")
                    .managerName("테스트관리자")
                    .managerEmail("test@example.com")
                    .timeoutSeconds(30)
                    .execPriority(4)
                    .build();

            // 5. 여러 SQL을 순차 실행하는 스크립트 타입 (수동 실행)
            String scriptSql = """
                UPDATE test_counter_tb SET last_updated_by = 'SCRIPT_STEP_1', upd_dt = NOW() WHERE counter_id = 'TEST_COUNTER_01';
                UPDATE test_counter_tb SET counter_value = counter_value + 10 WHERE counter_id = 'TEST_COUNTER_01';
                UPDATE test_counter_tb SET last_updated_by = 'SCRIPT_COMPLETE', upd_dt = NOW() WHERE counter_id = 'TEST_COUNTER_01'
                """;

            DbProcedureEntity scriptProc = DbProcedureEntity.builder()
                    .procedureId("PROC_MULTI_SCRIPT")
                    .procedureName("멀티 스크립트 실행")
                    .procedureDesc("여러 SQL문을 순차적으로 실행하는 스크립트 (수동 실행)")
                    .sqlQuery(scriptSql)
                    .queryType("SCRIPT")
                    .scheduleCron(null)  // 수동 실행만
                    .useYn("Y")
                    .managerName("테스트관리자")
                    .managerEmail("test@example.com")
                    .timeoutSeconds(60)
                    .execPriority(5)
                    .build();

            procedureRepository.saveAll(Arrays.asList(
                    counterIncrement, conditionalProc, loopProc, counterReset, scriptProc));
            log.info("테스트 프로시저 데이터 추가 완료: 5건 (PL/pgSQL 블록 포함)");
        } else {
            log.info("기존 프로시저 데이터 존재: {} 개", procedureRepository.count());
        }
    }

    /**
     * 기본 DB 연결정보 초기화 (application.properties 기반)
     */
    private void initializeDefaultConnection() {
        // 이미 기본 연결이 있는지 확인
        if (connectionRepository.findDefaultConnection().isPresent()) {
            log.info("기본 DB 연결정보가 이미 존재합니다.");
            return;
        }

        // application.properties에서 DB 정보 파싱
        if (datasourceUrl == null || datasourceUrl.isEmpty()) {
            log.warn("application.properties에 데이터소스 URL이 설정되지 않았습니다.");
            return;
        }

        try {
            DbConnectionEntity defaultConnection = parseJdbcUrlToEntity(
                    datasourceUrl, datasourceUsername, datasourcePassword, datasourceDriverClassName);

            if (defaultConnection != null) {
                defaultConnection.setConnectionId("DEFAULT");
                defaultConnection.setConnectionName("기본 DataSource (System)");
                defaultConnection.setConnectionDesc("application.properties에서 자동 생성된 기본 연결");
                defaultConnection.setIsDefault("Y");
                defaultConnection.setUseYn("Y");
                defaultConnection.setTestSuccessYn("Y");  // 이미 시스템이 사용 중이므로 성공으로 표시

                connectionRepository.save(defaultConnection);
                log.info("기본 DB 연결정보 초기화 완료: {}", defaultConnection.getConnectionId());
            }
        } catch (Exception e) {
            log.error("기본 DB 연결정보 초기화 실패: {}", e.getMessage(), e);
        }
    }

    /**
     * JDBC URL을 파싱하여 DbConnectionEntity 생성
     */
    private DbConnectionEntity parseJdbcUrlToEntity(String jdbcUrl, String username, String password, String driverClassName) {
        DbConnectionEntity.DbConnectionEntityBuilder builder = DbConnectionEntity.builder()
                .username(username)
                .password(password)  // 저장 시 암호화됨
                .jdbcUrl(jdbcUrl)
                .driverClassName(driverClassName);

        // PostgreSQL: jdbc:postgresql://host:port/database
        if (jdbcUrl.contains("postgresql")) {
            builder.dbType("POSTGRESQL");
            String[] parts = jdbcUrl.replace("jdbc:postgresql://", "").split("/");
            if (parts.length >= 1) {
                String[] hostPort = parts[0].split(":");
                builder.host(hostPort[0]);
                builder.port(hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 5432);
            }
            if (parts.length >= 2) {
                builder.databaseName(parts[1].split("\\?")[0]);
            }
        }
        // Oracle SID: jdbc:oracle:thin:@host:port:sid
        else if (jdbcUrl.contains("oracle:thin:@") && !jdbcUrl.contains("//")) {
            builder.dbType("ORACLE");
            String connPart = jdbcUrl.replace("jdbc:oracle:thin:@", "");
            String[] parts = connPart.split(":");
            if (parts.length >= 3) {
                builder.host(parts[0]);
                builder.port(Integer.parseInt(parts[1]));
                builder.databaseName(parts[2]);
            }
        }
        // Oracle Service: jdbc:oracle:thin:@//host:port/service
        else if (jdbcUrl.contains("oracle:thin:@//")) {
            builder.dbType("ORACLE_SERVICE");
            String connPart = jdbcUrl.replace("jdbc:oracle:thin:@//", "");
            String[] parts = connPart.split("/");
            if (parts.length >= 1) {
                String[] hostPort = parts[0].split(":");
                builder.host(hostPort[0]);
                builder.port(hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 1521);
            }
            if (parts.length >= 2) {
                builder.databaseName(parts[1]);
            }
        }
        // MySQL: jdbc:mysql://host:port/database
        else if (jdbcUrl.contains("mysql")) {
            builder.dbType("MYSQL");
            String connPart = jdbcUrl.replace("jdbc:mysql://", "").split("\\?")[0];
            String[] parts = connPart.split("/");
            if (parts.length >= 1) {
                String[] hostPort = parts[0].split(":");
                builder.host(hostPort[0]);
                builder.port(hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 3306);
            }
            if (parts.length >= 2) {
                builder.databaseName(parts[1]);
            }
        }
        // MSSQL: jdbc:sqlserver://host:port;databaseName=database
        else if (jdbcUrl.contains("sqlserver")) {
            builder.dbType("MSSQL");
            String connPart = jdbcUrl.replace("jdbc:sqlserver://", "");
            String[] mainParts = connPart.split(";");
            if (mainParts.length >= 1) {
                String[] hostPort = mainParts[0].split(":");
                builder.host(hostPort[0]);
                builder.port(hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 1433);
            }
            for (String part : mainParts) {
                if (part.toLowerCase().startsWith("databasename=")) {
                    builder.databaseName(part.split("=")[1]);
                }
            }
        }
        // H2: jdbc:h2:tcp://host:port/database 또는 jdbc:h2:mem:database
        else if (jdbcUrl.contains("h2:mem:")) {
            builder.dbType("H2_MEM");
            builder.host("localhost");
            builder.port(0);
            String dbName = jdbcUrl.replace("jdbc:h2:mem:", "").split(";")[0];
            builder.databaseName(dbName);
        }
        else if (jdbcUrl.contains("h2:tcp://")) {
            builder.dbType("H2");
            String connPart = jdbcUrl.replace("jdbc:h2:tcp://", "");
            String[] parts = connPart.split("/");
            if (parts.length >= 1) {
                String[] hostPort = parts[0].split(":");
                builder.host(hostPort[0]);
                builder.port(hostPort.length > 1 ? Integer.parseInt(hostPort[1]) : 9092);
            }
            if (parts.length >= 2) {
                builder.databaseName(parts[1]);
            }
        }
        else {
            log.warn("지원하지 않는 JDBC URL 형식: {}", jdbcUrl);
            return null;
        }

        return builder.build();
    }

    /**
     * 기존 평문 비밀번호 암호화 마이그레이션
     */
    private void migrateExistingPasswords() {
        try {
            int migrated = dynamicDataSourceService.migratePasswordsToEncrypted();
            if (migrated > 0) {
                log.info("평문 비밀번호 암호화 마이그레이션 완료: {} 건", migrated);
            }
        } catch (Exception e) {
            log.error("비밀번호 마이그레이션 실패: {}", e.getMessage(), e);
        }
    }
}
