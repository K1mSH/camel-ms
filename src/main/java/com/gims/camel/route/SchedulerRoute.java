package com.gims.camel.route;

import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.SyncModuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 동적 스케줄러 Camel Route
 *
 * Enterprise Integration Pattern:
 * - Polling Consumer: DB에서 모듈 설정 주기적 조회
 * - Dynamic Router: 동적 스케줄 생성
 * - Message Router: 모듈 타입에 따른 라우팅
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SchedulerRoute extends RouteBuilder {

    private final SyncModuleRepository moduleRepository;
    private final Map<String, String> activeRoutes = new ConcurrentHashMap<>();
    private final AtomicLong execIdGenerator = new AtomicLong(1);

    @Override
    public void configure() throws Exception {

        // 스케줄 로더 - 60초마다 DB에서 모듈 설정 다시 로드
        from("timer:scheduleLoader?period=60000")
            .routeId("schedule-loader")
            .log("모듈 스케줄 재로드 시작")
            .process(exchange -> loadSchedules())
            .log("모듈 스케줄 재로드 완료");

        // 모듈 스케줄 실행 템플릿
        // 개별 모듈마다 동적으로 생성됨
    }

    @PostConstruct
    public void init() {
        // 초기 스케줄 로드
        try {
            Thread.sleep(3000); // Spring 초기화 대기
            loadSchedules();
        } catch (Exception e) {
            log.error("초기 스케줄 로드 실패", e);
        }
    }

    /**
     * DB에서 활성 모듈 조회 후 동적 스케줄 생성
     */
    private void loadSchedules() {
        try {
            List<SyncModuleEntity> modules = moduleRepository.findActiveModulesWithSchedule();
            log.info("활성 모듈 조회 완료: {} 개", modules.size());

            for (SyncModuleEntity module : modules) {
                String moduleId = module.getModuleId();
                String scheduleCron = module.getScheduleCron();

                // 기존 라우트와 동일하면 스킵
                if (scheduleCron.equals(activeRoutes.get(moduleId))) {
                    log.debug("모듈 스케줄 변경 없음: {}", moduleId);
                    continue;
                }

                // 기존 라우트 제거
                if (activeRoutes.containsKey(moduleId)) {
                    String routeId = "schedule-" + moduleId;
                    try {
                        getContext().getRouteController().stopRoute(routeId);
                        getContext().removeRoute(routeId);
                        log.info("기존 스케줄 제거: {}", moduleId);
                    } catch (Exception e) {
                        log.error("라우트 제거 실패: {}", moduleId, e);
                    }
                }

                // 새로운 라우트 생성
                createDynamicRoute(module);
                activeRoutes.put(moduleId, scheduleCron);
            }

            // 비활성화된 모듈의 라우트 제거
            activeRoutes.keySet().removeIf(moduleId ->
                modules.stream().noneMatch(m -> m.getModuleId().equals(moduleId))
            );

        } catch (Exception e) {
            log.error("스케줄 로드 중 에러 발생", e);
        }
    }

    /**
     * 동적으로 Quartz 스케줄 라우트 생성
     */
    private void createDynamicRoute(SyncModuleEntity module) throws Exception {
        String moduleId = module.getModuleId();
        String scheduleCron = module.getScheduleCron();
        String routeId = "schedule-" + moduleId;

        // Quartz Cron 표현식으로 스케줄 생성
        String quartzEndpoint = String.format(
            "quartz://module-%s?cron=%s&trigger.timeZone=Asia/Seoul",
            moduleId,
            convertToQuartzCron(scheduleCron)
        );

        getContext().addRoutes(new RouteBuilder() {
            @Override
            public void configure() throws Exception {
                from(quartzEndpoint)
                    .routeId(routeId)
                    .log("스케줄 실행: moduleId=" + moduleId + ", cron=" + scheduleCron)
                    .process(exchange -> {
                        // 실행 정보 생성
                        Long execId = execIdGenerator.getAndIncrement();

                        Map<String, Object> moduleInfo = new HashMap<>();
                        moduleInfo.put("moduleId", moduleId);
                        moduleInfo.put("moduleUrl", module.getModuleUrl());
                        moduleInfo.put("execId", execId);

                        exchange.getIn().setBody(moduleInfo);
                    })
                    .to("direct:executeExternalModule");
            }
        });

        log.info("동적 스케줄 생성: moduleId={}, cron={}, routeId={}", moduleId, scheduleCron, routeId);
    }

    /**
     * Spring Cron을 Quartz Cron으로 변환
     * Spring: "0/30 * * * * *" (초 분 시 일 월 요일)
     * Quartz: "0/30 * * * * ?" (초 분 시 일 월 요일 [년])
     */
    private String convertToQuartzCron(String springCron) {
        // Spring cron은 6자리, Quartz는 7자리 (년도 추가 가능)
        // 일과 요일 중 하나는 ? 이어야 함
        String[] parts = springCron.trim().split("\\s+");

        if (parts.length == 6) {
            // 마지막이 요일이면 일을 ?로
            if (!parts[5].equals("*") && !parts[5].equals("?")) {
                parts[3] = "?";
            } else {
                parts[5] = "?";
            }
            return String.join(" ", parts);
        }

        return springCron;
    }
}
