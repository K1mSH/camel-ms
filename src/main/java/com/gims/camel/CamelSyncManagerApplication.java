package com.gims.camel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Apache Camel 기반 DB Sync Manager
 *
 * Apache Camel의 EIP(Enterprise Integration Patterns)를 활용한
 * 동기화 관리 시스템
 */
@Slf4j
@SpringBootApplication
@EnableScheduling
public class CamelSyncManagerApplication {

    public static void main(String[] args) {
        try {
            SpringApplication.run(CamelSyncManagerApplication.class, args);
            log.info("\n");
            log.info("========================================");
            log.info("  DB Sync Manager (Apache Camel) 시작 완료");
            log.info("========================================");
            log.info("  Local:    http://localhost:8087/camel-manager");
            log.info("  H2 Console: http://localhost:8087/camel-manager/h2-console");
            log.info("  Actuator:   http://localhost:8087/camel-manager/actuator");
            log.info("  Camel Routes: http://localhost:8087/camel-manager/actuator/camelroutes");
            log.info("========================================\n");

        } catch (Exception e) {
            log.error("애플리케이션 시작 실패", e);
            System.exit(1);
        }
    }
}
