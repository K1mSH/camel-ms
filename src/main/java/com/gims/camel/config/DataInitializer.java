package com.gims.camel.config;

import com.gims.camel.entity.ColumnMappingEntity;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.ColumnMappingRepository;
import com.gims.camel.repository.SyncModuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("초기 데이터 설정 시작");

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
}
