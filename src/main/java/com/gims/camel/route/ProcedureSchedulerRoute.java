package com.gims.camel.route;

import com.gims.camel.entity.DbProcedureEntity;
import com.gims.camel.service.DbProcedureService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * DB 프로시저 스케줄러 Camel Route
 *
 * 기능:
 * - DB에 저장된 프로시저 정의를 기반으로 동적 스케줄 생성
 * - Quartz Cron 표현식을 사용한 스케줄 실행
 * - 프로시저 추가/수정/삭제 시 동적 라우트 갱신
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcedureSchedulerRoute extends RouteBuilder {

    private final DbProcedureService procedureService;
    private final Map<String, String> activeRoutes = new ConcurrentHashMap<>();

    @Override
    public void configure() throws Exception {

        // 에러 핸들러 설정
        errorHandler(deadLetterChannel("direct:procedureError")
            .maximumRedeliveries(3)
            .redeliveryDelay(5000)
            .retryAttemptedLogLevel(org.apache.camel.LoggingLevel.WARN));

        // 프로시저 스케줄 로더 - 60초마다 DB에서 프로시저 설정 다시 로드
        from("timer:procedureScheduleLoader?period=60000")
            .routeId("procedure-schedule-loader")
            .log("프로시저 스케줄 재로드 시작")
            .process(exchange -> loadProcedureSchedules())
            .log("프로시저 스케줄 재로드 완료");

        // 프로시저 실행 라우트
        from("direct:executeProcedure")
            .routeId("procedure-executor")
            .log("프로시저 실행: ${header.procedureId}")
            .process(exchange -> {
                String procedureId = exchange.getIn().getHeader("procedureId", String.class);
                try {
                    procedureService.executeBySchedule(procedureId);
                    exchange.getIn().setHeader("executionSuccess", true);
                } catch (Exception e) {
                    log.error("프로시저 실행 실패: {}", procedureId, e);
                    exchange.getIn().setHeader("executionSuccess", false);
                    exchange.getIn().setHeader("errorMessage", e.getMessage());
                }
            });

        // 프로시저 실행 에러 핸들러
        from("direct:procedureError")
            .routeId("procedure-error-handler")
            .log(org.apache.camel.LoggingLevel.ERROR, "프로시저 실행 에러: ${exception.message}")
            .process(exchange -> {
                String procedureId = exchange.getIn().getHeader("procedureId", String.class);
                Exception exception = exchange.getProperty(org.apache.camel.Exchange.EXCEPTION_CAUGHT, Exception.class);
                log.error("프로시저 에러 처리: procedureId={}, error={}", procedureId, exception != null ? exception.getMessage() : "Unknown");
            });
    }

    @PostConstruct
    public void init() {
        // 초기 프로시저 스케줄 로드
        try {
            Thread.sleep(5000); // Spring 초기화 대기
            loadProcedureSchedules();
        } catch (Exception e) {
            log.error("초기 프로시저 스케줄 로드 실패", e);
        }
    }

    /**
     * DB에서 활성 프로시저 조회 후 동적 스케줄 생성
     */
    public void loadProcedureSchedules() {
        try {
            List<DbProcedureEntity> procedures = procedureService.getScheduledProcedures();
            log.info("활성 프로시저 조회 완료: {} 개", procedures.size());

            for (DbProcedureEntity procedure : procedures) {
                String procedureId = procedure.getProcedureId();
                String scheduleCron = procedure.getScheduleCron();

                // 기존 라우트와 동일하면 스킵
                if (scheduleCron.equals(activeRoutes.get(procedureId))) {
                    log.debug("프로시저 스케줄 변경 없음: {}", procedureId);
                    continue;
                }

                // 기존 라우트 제거
                if (activeRoutes.containsKey(procedureId)) {
                    removeRoute(procedureId);
                }

                // 새로운 라우트 생성
                createDynamicRoute(procedure);
                activeRoutes.put(procedureId, scheduleCron);
            }

            // 비활성화된 프로시저의 라우트 제거
            for (String procedureId : activeRoutes.keySet()) {
                if (procedures.stream().noneMatch(p -> p.getProcedureId().equals(procedureId))) {
                    removeRoute(procedureId);
                    activeRoutes.remove(procedureId);
                }
            }

        } catch (Exception e) {
            log.error("프로시저 스케줄 로드 중 에러 발생", e);
        }
    }

    /**
     * 동적으로 Quartz 스케줄 라우트 생성
     */
    private void createDynamicRoute(DbProcedureEntity procedure) throws Exception {
        String procedureId = procedure.getProcedureId();
        String scheduleCron = procedure.getScheduleCron();
        String routeId = "procedure-schedule-" + procedureId;

        // Quartz Cron 표현식으로 스케줄 생성
        String quartzEndpoint = String.format(
            "quartz://procedure-%s?cron=%s&trigger.timeZone=Asia/Seoul",
            procedureId,
            convertToQuartzCron(scheduleCron)
        );

        getContext().addRoutes(new RouteBuilder() {
            @Override
            public void configure() throws Exception {
                from(quartzEndpoint)
                    .routeId(routeId)
                    .log("프로시저 스케줄 실행: procedureId=" + procedureId + ", cron=" + scheduleCron)
                    .setHeader("procedureId", constant(procedureId))
                    .to("direct:executeProcedure");
            }
        });

        log.info("프로시저 동적 스케줄 생성: procedureId={}, cron={}, routeId={}", procedureId, scheduleCron, routeId);
    }

    /**
     * 라우트 제거
     */
    private void removeRoute(String procedureId) {
        String routeId = "procedure-schedule-" + procedureId;
        try {
            getContext().getRouteController().stopRoute(routeId);
            getContext().removeRoute(routeId);
            log.info("프로시저 스케줄 제거: procedureId={}", procedureId);
        } catch (Exception e) {
            log.error("프로시저 라우트 제거 실패: {}", procedureId, e);
        }
    }

    /**
     * 특정 프로시저 스케줄 갱신 (외부에서 호출용)
     */
    public void refreshProcedureSchedule(String procedureId) {
        log.info("프로시저 스케줄 갱신 요청: {}", procedureId);
        loadProcedureSchedules();
    }

    /**
     * 활성화된 프로시저 라우트 목록 조회
     */
    public Map<String, String> getActiveRoutes() {
        return Map.copyOf(activeRoutes);
    }

    /**
     * Spring Cron을 Quartz Cron으로 변환
     */
    private String convertToQuartzCron(String springCron) {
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
